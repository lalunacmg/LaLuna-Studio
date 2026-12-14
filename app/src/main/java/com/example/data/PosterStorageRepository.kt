package com.example.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.FileProvider
import com.example.model.BrandAssetType
import com.example.model.PosterArchetype
import com.example.model.PosterAspectRatio
import com.example.model.SavedPoster
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "PosterStorageRepo"
private const val POSTERS_DIR = "posters"
private const val POSTERS_INDEX_FILE = "posters_index.json"
private const val BRAND_ASSETS_DIR = "brand_assets"

class PosterStorageRepository(private val context: Context) {

    private val postersDir: File
        get() = File(context.filesDir, POSTERS_DIR).apply { if (!exists()) mkdirs() }

    private val brandAssetsDir: File
        get() = File(context.filesDir, BRAND_ASSETS_DIR).apply { if (!exists()) mkdirs() }

    private val indexFile: File
        get() = File(postersDir, POSTERS_INDEX_FILE)

    suspend fun loadSavedPosters(): List<SavedPoster> = withContext(Dispatchers.IO) {
        if (!indexFile.exists()) return@withContext emptyList()
        try {
            val raw = indexFile.readText()
            val array = JSONArray(raw)
            val result = mutableListOf<SavedPoster>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val imagePath = obj.optString("imagePath")
                if (imagePath.isNotBlank() && File(imagePath).exists()) {
                    val highlightsArray = obj.optJSONArray("featureHighlights") ?: JSONArray()
                    val highlights = (0 until highlightsArray.length()).map { highlightsArray.getString(it) }
                    result.add(
                        SavedPoster(
                            id = obj.getString("id"),
                            imagePath = imagePath,
                            createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                            prompt = obj.optString("prompt"),
                            archetype = PosterArchetype.fromId(obj.optString("archetype")),
                            aspectRatio = PosterAspectRatio.fromId(obj.optString("aspectRatio")),
                            scriptHeadline = obj.optString("scriptHeadline"),
                            serifCategory = obj.optString("serifCategory"),
                            handwrittenNote = obj.optString("handwrittenNote"),
                            featureHighlights = highlights,
                            socialCaption = obj.optString("socialCaption"),
                            hasCupMarking = obj.optBoolean("hasCupMarking", false),
                            usedCustomPhoto = obj.optBoolean("usedCustomPhoto", false)
                        )
                    )
                }
            }
            result.sortedByDescending { it.createdAtMillis }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read posters index", e)
            emptyList()
        }
    }

    suspend fun saveGeneratedPoster(
        bitmap: Bitmap,
        posterId: String,
        prompt: String,
        archetype: PosterArchetype,
        aspectRatio: PosterAspectRatio,
        scriptHeadline: String,
        serifCategory: String,
        handwrittenNote: String,
        featureHighlights: List<String>,
        socialCaption: String,
        hasCupMarking: Boolean,
        usedCustomPhoto: Boolean
    ): SavedPoster = withContext(Dispatchers.IO) {
        val outFile = File(postersDir, "poster_$posterId.png")
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        val entry = SavedPoster(
            id = posterId,
            imagePath = outFile.absolutePath,
            createdAtMillis = System.currentTimeMillis(),
            prompt = prompt,
            archetype = archetype,
            aspectRatio = aspectRatio,
            scriptHeadline = scriptHeadline,
            serifCategory = serifCategory,
            handwrittenNote = handwrittenNote,
            featureHighlights = featureHighlights,
            socialCaption = socialCaption,
            hasCupMarking = hasCupMarking,
            usedCustomPhoto = usedCustomPhoto
        )
        val existing = loadSavedPosters().filterNot { it.id == posterId }
        persistIndex(listOf(entry) + existing)
        entry
    }

    suspend fun deletePoster(posterId: String): List<SavedPoster> = withContext(Dispatchers.IO) {
        val current = loadSavedPosters()
        val target = current.firstOrNull { it.id == posterId }
        if (target != null) {
            runCatching { File(target.imagePath).delete() }
        }
        val updated = current.filterNot { it.id == posterId }
        persistIndex(updated)
        updated
    }

    private fun persistIndex(posters: List<SavedPoster>) {
        val array = JSONArray()
        posters.forEach { poster ->
            val obj = JSONObject().apply {
                put("id", poster.id)
                put("imagePath", poster.imagePath)
                put("createdAtMillis", poster.createdAtMillis)
                put("prompt", poster.prompt)
                put("archetype", poster.archetype.id)
                put("aspectRatio", poster.aspectRatio.id)
                put("scriptHeadline", poster.scriptHeadline)
                put("serifCategory", poster.serifCategory)
                put("handwrittenNote", poster.handwrittenNote)
                put("featureHighlights", JSONArray(poster.featureHighlights))
                put("socialCaption", poster.socialCaption)
                put("hasCupMarking", poster.hasCupMarking)
                put("usedCustomPhoto", poster.usedCustomPhoto)
            }
            array.put(obj)
        }
        indexFile.writeText(array.toString())
    }

    fun getCustomBrandAssetFile(type: BrandAssetType): File? {
        val file = File(brandAssetsDir, type.fileName)
        return if (file.exists() && file.length() > 0L) file else null
    }

    suspend fun saveCustomBrandAsset(type: BrandAssetType, uri: Uri): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val bitmap = decodeScaledBitmapFromUri(uri, maxDimension = 1024) ?: return@withContext false
                val targetFile = File(brandAssetsDir, type.fileName)
                FileOutputStream(targetFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                }
                true
            } catch (e: Exception) {
                Log.e(TAG, "Failed to save custom brand asset ${type.name}", e)
                false
            }
        }

    suspend fun resetBrandAsset(type: BrandAssetType) = withContext(Dispatchers.IO) {
        val targetFile = File(brandAssetsDir, type.fileName)
        if (targetFile.exists()) {
            targetFile.delete()
        }
    }

    suspend fun loadBrandAssetBitmap(type: BrandAssetType, maxDimension: Int = 896): Bitmap =
        withContext(Dispatchers.IO) {
            val customFile = getCustomBrandAssetFile(type)
            val rawBitmap = if (customFile != null) {
                BitmapFactory.decodeFile(customFile.absolutePath)
            } else {
                BitmapFactory.decodeResource(context.resources, type.defaultDrawableRes)
            }
            scaleBitmapIfNeeded(rawBitmap, maxDimension)
        }

    suspend fun decodeScaledBitmapFromUri(uri: Uri, maxDimension: Int = 1280): Bitmap? =
        withContext(Dispatchers.IO) {
            try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { input ->
                    BitmapFactory.decodeStream(input, null, bounds)
                }
                val srcWidth = bounds.outWidth
                val srcHeight = bounds.outHeight
                if (srcWidth <= 0 || srcHeight <= 0) return@withContext null

                var sampleSize = 1
                while (max(srcWidth / sampleSize, srcHeight / sampleSize) > maxDimension * 2) {
                    sampleSize *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val decoded = context.contentResolver.openInputStream(uri)?.use { input ->
                    BitmapFactory.decodeStream(input, null, decodeOpts)
                } ?: return@withContext null

                scaleBitmapIfNeeded(decoded, maxDimension)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to decode user image URI", e)
                null
            }
        }

    suspend fun exportPosterToGallery(poster: SavedPoster): Boolean = withContext(Dispatchers.IO) {
        try {
            val sourceFile = File(poster.imagePath)
            if (!sourceFile.exists()) return@withContext false
            val bytes = sourceFile.readBytes()
            val fileName = "LaLuna_${poster.serifCategory.replace(Regex("[^A-Za-z0-9]"), "_")}_${poster.createdAtMillis}.png"

            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/LaLunaPosters"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext false

            resolver.openOutputStream(uri)?.use { out ->
                out.write(bytes)
                out.flush()
            } ?: return@withContext false

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val complete = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                resolver.update(uri, complete, null, null)
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to export poster to Photos", e)
            false
        }
    }

    fun buildSharePosterIntent(poster: SavedPoster): Intent? {
        val file = File(poster.imagePath)
        if (!file.exists()) return null
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, poster.socialCaption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create share intent", e)
            null
        }
    }

    private fun scaleBitmapIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val longest = max(width, height)
        if (longest <= maxDimension) return bitmap
        val ratio = maxDimension.toFloat() / longest.toFloat()
        val newWidth = (width * ratio).roundToInt().coerceAtLeast(1)
        val newHeight = (height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }
}
