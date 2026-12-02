package com.receiptguard.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.receiptguard.data.db.entity.ActivityEventEntity
import com.receiptguard.data.db.entity.AttachmentEntity
import com.receiptguard.data.db.entity.CategoryEntity
import com.receiptguard.data.db.entity.ClaimEntity
import com.receiptguard.data.db.entity.DeadlineEntity
import com.receiptguard.data.db.entity.MerchantEntity
import com.receiptguard.data.db.entity.PurchaseEntity
import com.receiptguard.data.db.entity.PurchaseFtsEntity
import com.receiptguard.data.db.entity.PurchaseItemEntity
import com.receiptguard.data.db.entity.ReceiptDocumentEntity
import com.receiptguard.data.db.entity.ReminderEntity
import com.receiptguard.data.db.entity.RepairRecordEntity
import com.receiptguard.data.db.entity.WarrantyEntity

@Database(
    entities = [
        PurchaseEntity::class,
        PurchaseItemEntity::class,
        MerchantEntity::class,
        CategoryEntity::class,
        ReceiptDocumentEntity::class,
        AttachmentEntity::class,
        DeadlineEntity::class,
        ReminderEntity::class,
        WarrantyEntity::class,
        ClaimEntity::class,
        RepairRecordEntity::class,
        ActivityEventEntity::class,
        PurchaseFtsEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class ReceiptGuardDatabase : RoomDatabase() {
    abstract fun purchaseDao(): com.receiptguard.data.db.dao.PurchaseDao
    abstract fun deadlineDao(): com.receiptguard.data.db.dao.DeadlineDao
    abstract fun protectionDao(): com.receiptguard.data.db.dao.ProtectionDao
    abstract fun searchDao(): com.receiptguard.data.db.dao.SearchDao
    abstract fun categoryDao(): com.receiptguard.data.db.dao.CategoryDao
}
