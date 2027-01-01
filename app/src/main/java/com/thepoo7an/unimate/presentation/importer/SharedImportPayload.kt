package com.thepoo7an.unimate.presentation.importer

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.core.content.IntentCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

private const val SHARED_IMPORT_CACHE_DIR = "shared_imports"
private const val MAX_SHARED_BYTES = 25L * 1024L * 1024L // 25 MB safety limit
private const val MAX_SHARED_FILES = 3
private const val STALE_CACHE_MS = 24L * 60L * 60L * 1000L

/** Incoming schedule data received from Android's Share sheet (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`). */
data class SharedImportPayload(
    val uris: List<Uri> = emptyList(),
    val sharedText: String? = null,
    val nonce: Long = System.nanoTime()
) {
    val isEmpty: Boolean get() = uris.isEmpty() && sharedText.isNullOrBlank()
}

/**
 * Safely parses `ACTION_SEND` / `ACTION_SEND_MULTIPLE` intents and copies transient `content://`
 * streams into `cacheDir/shared_imports/` so they remain readable across onboarding and rotation.
 */
object SharedImportIntentParser {

    fun hasShareAction(intent: Intent?): Boolean =
        intent?.action == Intent.ACTION_SEND || intent?.action == Intent.ACTION_SEND_MULTIPLE

    suspend fun extract(context: Context, intent: Intent?): SharedImportPayload? =
        withContext(Dispatchers.IO) {
            if (intent == null || !hasShareAction(intent)) return@withContext null
            cleanupStaleCache(context)

            val rawUris = mutableListOf<Uri>()
            when (intent.action) {
                Intent.ACTION_SEND -> {
                    IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                        ?.let(rawUris::add)
                }
                Intent.ACTION_SEND_MULTIPLE -> {
                    IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                        ?.let(rawUris::addAll)
                }
            }
            if (rawUris.isEmpty()) {
                val clip = intent.clipData
                if (clip != null) {
                    for (i in 0 until clip.itemCount) {
                        clip.getItemAt(i).uri?.let(rawUris::add)
                    }
                }
            }

            val copiedUris = rawUris
                .distinct()
                .take(MAX_SHARED_FILES)
                .mapNotNull { uri -> copyToCache(context, uri, intent.type) }

            val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                ?.trim()
                ?.takeIf { it.isNotEmpty() }

            val payload = SharedImportPayload(
                uris = copiedUris,
                sharedText = if (copiedUris.isEmpty()) text else null
            )
            payload.takeUnless { it.isEmpty }
        }

    private fun copyToCache(context: Context, sourceUri: Uri, intentMime: String?): Uri? =
        runCatching {
            val mime = context.contentResolver.getType(sourceUri) ?: intentMime.orEmpty()
            val isPdf = mime.equals("application/pdf", ignoreCase = true) ||
                sourceUri.lastPathSegment.orEmpty().endsWith(".pdf", ignoreCase = true)
            val ext = when {
                isPdf -> "pdf"
                mime.contains("png", ignoreCase = true) -> "png"
                mime.contains("webp", ignoreCase = true) -> "webp"
                else -> "jpg"
            }
            val dir = File(context.cacheDir, SHARED_IMPORT_CACHE_DIR).apply { mkdirs() }
            val outFile = File(dir, "share_${UUID.randomUUID()}.$ext")
            var total = 0L
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_SHARED_BYTES) {
                            throw IllegalStateException("Shared file exceeds 25 MB limit.")
                        }
                        output.write(buffer, 0, read)
                    }
                }
            } ?: return null
            if (total == 0L) {
                outFile.delete()
                return null
            }
            Uri.fromFile(outFile)
        }.onFailure {
            Log.w("SharedImportParser", "Failed copying shared URI $sourceUri", it)
        }.getOrNull()

    private fun cleanupStaleCache(context: Context) {
        runCatching {
            val dir = File(context.cacheDir, SHARED_IMPORT_CACHE_DIR)
            if (!dir.exists()) return
            val cutoff = System.currentTimeMillis() - STALE_CACHE_MS
            dir.listFiles()?.forEach { file ->
                if (file.isFile && file.lastModified() < cutoff) {
                    file.delete()
                }
            }
        }
    }
}
