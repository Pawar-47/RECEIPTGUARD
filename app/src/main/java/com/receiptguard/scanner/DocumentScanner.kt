package com.receiptguard.scanner

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult

/**
 * Lazily-bound launcher for ML Kit's document scanner. If Google Play services is missing
 * or cannot start the scanner, [onUnavailable] lets the caller fall back to a plain photo.
 */
@Composable
fun rememberDocumentScanner(
    onPages: (List<Uri>) -> Unit,
    onUnavailable: (String) -> Unit,
): () -> Unit {
    val context = LocalContext.current

    val resultLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK || result.data == null) return@rememberLauncherForActivityResult
        val scanResult = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
        val pages = scanResult?.pages?.mapNotNull { it.imageUri } ?: emptyList()
        if (pages.isEmpty()) {
            onUnavailable("The scan came back empty. Try again or import from the gallery.")
        } else {
            onPages(pages)
        }
    }

    return remember(context) {
        {
            val options = GmsDocumentScannerOptions.Builder()
                .setGalleryImportAllowed(true)
                .setPageLimit(10)
                .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
                .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
                .build()
            val scanner = GmsDocumentScanning.getClient(options)
            scanner.getStartIntents()
                .addOnSuccessListener { intents ->
                    val startIntent = intents.firstOrNull()
                    if (startIntent == null) {
                        onUnavailable("The document scanner is not available on this device.")
                    } else {
                        resultLauncher.launch(
                            IntentSenderRequest.Builder(startIntent.intentSender).build(),
                        )
                    }
                }
                .addOnFailureListener {
                    onUnavailable("The document scanner could not start. Import from the gallery instead.")
                }
        }
    }
}
