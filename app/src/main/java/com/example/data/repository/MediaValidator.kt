package com.example.data.repository

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.domain.model.MediaKind
import com.example.domain.model.SocialPlatform

data class ExtractedMediaMetadata(
    val uriString: String,
    val displayName: String,
    val mimeType: String,
    val mediaType: MediaKind,
    val sizeBytes: Long,
    val durationMs: Long,
    val width: Long,
    val height: Long
)

data class MediaValidationResult(
    val valid: Boolean,
    val errors: List<String>,
    val warnings: List<String>
)

object MediaValidator {
    private const val MAX_TIKTOK_VIDEO_BYTES = 500L * 1024L * 1024L
    private const val MAX_TIKTOK_DURATION_MS = 10L * 60L * 1000L
    private const val MAX_INSTAGRAM_IMAGE_BYTES = 8L * 1024L * 1024L
    private const val MAX_INSTAGRAM_REEL_BYTES = 300L * 1024L * 1024L
    private const val MAX_CAPTION_CHARS = 2200

    fun extractMetadata(context: Context, uri: Uri): ExtractedMediaMetadata {
        val resolver = context.contentResolver
        val mimeType = resolver.getType(uri) ?: "application/octet-stream"
        var displayName = "media_${System.currentTimeMillis()}"
        var sizeBytes = 0L

        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) {
                        displayName = cursor.getString(nameIdx) ?: displayName
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        sizeBytes = cursor.getLong(sizeIdx).coerceAtLeast(0L)
                    }
                }
            }

        val isVideo = mimeType.startsWith("video/")
        var durationMs = 0L
        var width = 0L
        var height = 0L

        if (isVideo) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
                width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                    ?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
                height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                    ?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
            } catch (_: Exception) {
                // Leave defaults if provider cannot inspect metadata
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                }
            }
        }

        return ExtractedMediaMetadata(
            uriString = uri.toString(),
            displayName = displayName.take(150),
            mimeType = mimeType.take(100),
            mediaType = if (isVideo) MediaKind.VIDEO else MediaKind.IMAGE,
            sizeBytes = sizeBytes,
            durationMs = durationMs,
            width = width,
            height = height
        )
    }

    fun validateForPlatforms(
        platforms: Set<SocialPlatform>,
        captionTikTok: String,
        captionInstagram: String,
        hashtags: String,
        mediaType: MediaKind,
        mimeType: String?,
        sizeBytes: Long,
        durationMs: Long
    ): MediaValidationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        if (platforms.isEmpty()) {
            errors.add("Select at least one target platform (TikTok or Instagram).")
        }
        if (mediaType == MediaKind.NONE) {
            errors.add("Select a photo or video from the Android Photo Picker before publishing.")
        }

        if (SocialPlatform.TIKTOK in platforms) {
            val fullTtCaption = "$captionTikTok $hashtags".trim()
            if (fullTtCaption.length > MAX_CAPTION_CHARS) {
                errors.add("TikTok caption + hashtags exceeds 2,200 characters.")
            }
            if (mediaType == MediaKind.VIDEO) {
                if (sizeBytes > MAX_TIKTOK_VIDEO_BYTES) {
                    errors.add("TikTok video exceeds 500 MB limit.")
                }
                if (durationMs > MAX_TIKTOK_DURATION_MS) {
                    errors.add("TikTok video exceeds 10 minute limit.")
                }
                if (mimeType != null && !mimeType.contains("mp4") && !mimeType.contains("webm") && !mimeType.contains("quicktime")) {
                    warnings.add("TikTok recommends MP4 (H.264) or WebM video format.")
                }
            }
        }

        if (SocialPlatform.INSTAGRAM in platforms) {
            val fullIgCaption = "$captionInstagram $hashtags".trim()
            if (fullIgCaption.length > MAX_CAPTION_CHARS) {
                errors.add("Instagram caption + hashtags exceeds 2,200 characters.")
            }
            val hashtagCount = hashtags.split(Regex("\\s+")).count { it.startsWith("#") && it.length > 1 }
            if (hashtagCount > 30) {
                errors.add("Instagram allows up to 30 hashtags per post.")
            }
            if (mediaType == MediaKind.IMAGE && sizeBytes > MAX_INSTAGRAM_IMAGE_BYTES) {
                errors.add("Instagram photo exceeds 8 MB API limit.")
            }
            if (mediaType == MediaKind.VIDEO && sizeBytes > MAX_INSTAGRAM_REEL_BYTES) {
                errors.add("Instagram Reel/Video exceeds 300 MB limit.")
            }
            if (mediaType == MediaKind.IMAGE && mimeType != null && !mimeType.contains("jpeg") && !mimeType.contains("jpg")) {
                warnings.add("Instagram Content Publishing API requires JPEG images (PNG/WebP will require conversion).")
            }
        }

        return MediaValidationResult(
            valid = errors.isEmpty(),
            errors = errors,
            warnings = warnings
        )
    }
}
