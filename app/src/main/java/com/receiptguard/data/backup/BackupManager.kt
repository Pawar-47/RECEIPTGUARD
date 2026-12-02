package com.receiptguard.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.receiptguard.data.db.ReceiptGuardDatabase
import com.receiptguard.data.db.dao.CategoryDao
import com.receiptguard.data.db.dao.DeadlineDao
import com.receiptguard.data.db.dao.ProtectionDao
import com.receiptguard.data.db.dao.PurchaseDao
import com.receiptguard.data.db.entity.ActivityEventEntity
import com.receiptguard.data.db.entity.AttachmentEntity
import com.receiptguard.data.db.entity.CategoryEntity
import com.receiptguard.data.db.entity.ClaimEntity
import com.receiptguard.data.db.entity.DeadlineEntity
import com.receiptguard.data.db.entity.PurchaseEntity
import com.receiptguard.data.db.entity.PurchaseItemEntity
import com.receiptguard.data.db.entity.ReceiptDocumentEntity
import com.receiptguard.data.db.entity.RepairRecordEntity
import com.receiptguard.data.db.entity.WarrantyEntity
import com.receiptguard.data.repository.SettingsRepository
import com.receiptguard.domain.reminder.ReminderEngine
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.time.Clock
import java.time.Instant
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class BackupSettings(
    val userName: String = "",
    val defaultCurrency: String = "USD",
    val reminderOffsets: List<Int> = listOf(7, 3, 1, 0),
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val themeMode: String = "SYSTEM",
)

/**
 * The portable backup document. Intentional omissions: reminder rows (rebuilt after
 * restore so no stale alarm survives) and the Pro entitlement (it belongs to the Play
 * account, not the file).
 */
@Serializable
data class BackupArchive(
    val format: String = BackupManager.FORMAT,
    val version: Int = BackupManager.VERSION,
    val createdAt: String = "",
    val settings: BackupSettings = BackupSettings(),
    val purchases: List<PurchaseEntity> = emptyList(),
    val items: List<PurchaseItemEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val documents: List<ReceiptDocumentEntity> = emptyList(),
    val attachments: List<AttachmentEntity> = emptyList(),
    val deadlines: List<DeadlineEntity> = emptyList(),
    val warranties: List<WarrantyEntity> = emptyList(),
    val claims: List<ClaimEntity> = emptyList(),
    val repairs: List<RepairRecordEntity> = emptyList(),
    val activity: List<ActivityEventEntity> = emptyList(),
)

sealed interface BackupResult {
    data class Success(val purchases: Int, val files: Int) : BackupResult
    data class Failure(val message: String) : BackupResult
}

@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: ReceiptGuardDatabase,
    private val purchaseDao: PurchaseDao,
    private val deadlineDao: DeadlineDao,
    private val protectionDao: ProtectionDao,
    private val categoryDao: CategoryDao,
    private val settingsRepository: SettingsRepository,
    private val reminderEngine: ReminderEngine,
    private val clock: Clock,
) {

    companion object {
        const val FORMAT = "receiptguard-backup"
        const val VERSION = 1
        private const val MANIFEST = "backup.json"
        private const val FILES_PREFIX = "files/"
        private const val MAX_ENTRY_BYTES = 512L * 1024 * 1024
    }

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    suspend fun export(uri: Uri): BackupResult = withContext(Dispatchers.IO) {
        try {
            val settings = settingsRepository.current()
            val archive = BackupArchive(
                createdAt = Instant.now(clock).toString(),
                settings = BackupSettings(
                    userName = settings.userName,
                    defaultCurrency = settings.defaultCurrency,
                    reminderOffsets = settings.reminderOffsets,
                    reminderHour = settings.reminderHour,
                    reminderMinute = settings.reminderMinute,
                    themeMode = settings.themeMode.name,
                ),
                purchases = purchaseDao.getAll(),
                items = purchaseDao.getAllItems(),
                categories = categoryDao.getAll(),
                documents = purchaseDao.getAllDocuments(),
                attachments = purchaseDao.getAllAttachments(),
                deadlines = deadlineDao.getAll(),
                warranties = protectionDao.getAllWarranties(),
                claims = protectionDao.getAllClaims(),
                repairs = protectionDao.getAllRepairs(),
                activity = protectionDao.getAllActivity(),
            )

            val stream = context.contentResolver.openOutputStream(uri)
                ?: return@withContext BackupResult.Failure("That location could not be written to.")
            var files = 0
            ZipOutputStream(BufferedOutputStream(stream)).use { zip ->
                zip.putNextEntry(ZipEntry(MANIFEST))
                zip.write(json.encodeToString(BackupArchive.serializer(), archive).toByteArray())
                zip.closeEntry()

                val storagePaths = (archive.documents.map { it.storagePath } +
                    archive.attachments.map { it.storagePath }).distinct()
                storagePaths.forEach { relative ->
                    val file = File(context.filesDir, relative)
                    if (file.exists() && file.isFile) {
                        zip.putNextEntry(ZipEntry(FILES_PREFIX + relative))
                        file.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                        files += 1
                    }
                }
            }
            settingsRepository.markBackup(Instant.now(clock).toEpochMilli())
            BackupResult.Success(archive.purchases.size, files)
        } catch (error: Exception) {
            BackupResult.Failure(error.message ?: "The backup could not be written.")
        }
    }

    suspend fun restore(uri: Uri): BackupResult = withContext(Dispatchers.IO) {
        try {
            var archiveJson: String? = null
            val extracted = mutableMapOf<String, ByteArray>()
            context.contentResolver.openInputStream(uri)?.use { input ->
                ZipInputStream(BufferedInputStream(input)).use { zip ->
                    var entry: ZipEntry? = zip.nextEntry
                    var total = 0L
                    while (entry != null) {
                        val name = entry.name
                        val bytes = zip.readBytes()
                        total += bytes.size
                        if (total > MAX_ENTRY_BYTES) {
                            return@withContext BackupResult.Failure(
                                "That backup is larger than this app can safely restore.",
                            )
                        }
                        if (name == MANIFEST) {
                            archiveJson = String(bytes)
                        } else if (name.startsWith(FILES_PREFIX)) {
                            extracted[name.removePrefix(FILES_PREFIX)] = bytes
                        }
                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                }
            } ?: return@withContext BackupResult.Failure("That file could not be opened.")

            val payload = archiveJson
                ?: return@withContext BackupResult.Failure(
                    "This is not a ReceiptGuard backup: the manifest is missing.",
                )

            val archive = try {
                json.decodeFromString(BackupArchive.serializer(), payload)
            } catch (error: Exception) {
                return@withContext BackupResult.Failure(
                    "The backup file is damaged and could not be read.",
                )
            }

            if (archive.format != FORMAT) {
                return@withContext BackupResult.Failure("This file was not created by ReceiptGuard.")
            }
            if (archive.version > VERSION) {
                return@withContext BackupResult.Failure(
                    "This backup comes from a newer version of ReceiptGuard. Update the app first.",
                )
            }

            // Files first, so no restored record ever points at a missing document.
            val root = context.filesDir.canonicalFile
            var files = 0
            extracted.forEach { (relative, bytes) ->
                val target = File(root, relative).canonicalFile
                if (target.path.startsWith(root.path + File.separator)) {
                    target.parentFile?.mkdirs()
                    target.writeBytes(bytes)
                    files += 1
                }
            }

            database.withTransaction {
                categoryDao.insertAll(archive.categories.filterNot { it.isDefault })
                purchaseDao.upsertAll(archive.purchases)
                purchaseDao.upsertAllItems(archive.items)
                purchaseDao.upsertAllDocuments(archive.documents)
                purchaseDao.upsertAllAttachments(archive.attachments)
                deadlineDao.upsertAll(archive.deadlines)
                protectionDao.upsertAllWarranties(archive.warranties)
                protectionDao.upsertAllClaims(archive.claims)
                protectionDao.upsertAllRepairs(archive.repairs)
                protectionDao.upsertAllActivity(archive.activity)
            }

            val settings = archive.settings
            settingsRepository.update {
                it.copy(
                    userName = settings.userName,
                    defaultCurrency = settings.defaultCurrency,
                    reminderOffsets = settings.reminderOffsets,
                    reminderHour = settings.reminderHour,
                    reminderMinute = settings.reminderMinute,
                )
            }

            // Alarms are device state, never file state: rebuild them from the restored rows.
            reminderEngine.syncAll()

            BackupResult.Success(archive.purchases.size, files)
        } catch (error: Exception) {
            BackupResult.Failure(error.message ?: "The backup could not be restored.")
        }
    }
}
