package adrino.metro.data.system

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import adrino.metro.domain.repository.GalleryMediaRepository
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AndroidGalleryMediaRepository(
  private val context: Context,
) : GalleryMediaRepository {

  override fun exists(path: String): Boolean = File(path).exists()

  override suspend fun importPhotos(uriStrings: List<String>): List<String> = withContext(Dispatchers.IO) {
    if (uriStrings.isEmpty()) return@withContext emptyList()
    val galleryDir = File(context.filesDir, "gallery").apply { mkdirs() }
    val savedPaths = mutableListOf<String>()

    uriStrings.take(8).forEachIndexed { index, rawUri ->
      runCatching {
        val uri = Uri.parse(rawUri)
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight).coerceAtLeast(1)
        var sampleSize = 1
        while (maxDim / sampleSize > 1080) {
          sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream, null, decodeOpts)
        }
        if (decoded != null) {
          val outFile = File(galleryDir, "metro_${System.currentTimeMillis()}_$index.jpg")
          FileOutputStream(outFile).use { fos ->
            decoded.compress(Bitmap.CompressFormat.JPEG, 88, fos)
          }
          decoded.recycle()
          savedPaths += outFile.absolutePath
        }
      }
    }
    savedPaths
  }

  override suspend fun deletePhoto(path: String): Boolean = withContext(Dispatchers.IO) {
    runCatching { File(path).delete() }.getOrDefault(false)
  }
}
