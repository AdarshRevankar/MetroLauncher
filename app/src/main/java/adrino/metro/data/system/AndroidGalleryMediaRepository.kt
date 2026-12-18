package adrino.metro.data.system

import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.DocumentsContract
import adrino.metro.domain.model.GalleryPreset
import adrino.metro.domain.repository.GalleryMediaRepository
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Play Policy–compliant gallery repository using zero-permission Photo Picker imports
 * and user-selected persistable Storage Access Framework folders (OpenDocumentTree).
 */
class AndroidGalleryMediaRepository(
  private val context: Context,
) : GalleryMediaRepository {

  override fun exists(path: String): Boolean = File(path).exists()

  override suspend fun importPhotos(uriStrings: List<String>): List<String> = withContext(Dispatchers.IO) {
    if (uriStrings.isEmpty()) return@withContext emptyList()
    val galleryDir = File(context.filesDir, "gallery").apply { mkdirs() }
    val savedPaths = mutableListOf<String>()

    uriStrings.take(12).forEachIndexed { index, rawUri ->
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

  override fun persistTreePermission(treeUriString: String): Boolean {
    return runCatching {
      val uri = Uri.parse(treeUriString)
      context.contentResolver.takePersistableUriPermission(
        uri,
        Intent.FLAG_GRANT_READ_URI_PERMISSION,
      )
      true
    }.getOrDefault(false)
  }

  override fun releaseTreePermission(treeUriString: String) {
    runCatching {
      val uri = Uri.parse(treeUriString)
      context.contentResolver.releasePersistableUriPermission(
        uri,
        Intent.FLAG_GRANT_READ_URI_PERMISSION,
      )
    }
  }

  override fun observeLiveFolderImages(treeUriString: String?): Flow<List<GalleryPreset>> {
    if (treeUriString.isNullOrBlank()) return flowOf(emptyList())

    return callbackFlow {
      val treeUri = runCatching { Uri.parse(treeUriString) }.getOrNull()
      if (treeUri == null) {
        trySend(emptyList())
        awaitClose { }
        return@callbackFlow
      }

      val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
      if (rootDocId == null) {
        trySend(emptyList())
        awaitClose { }
        return@callbackFlow
      }

      val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, rootDocId)

      suspend fun refresh() {
        val slides = queryTreeImages(treeUri, rootDocId)
        trySend(slides)
      }

      val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
          launch { refresh() }
        }
      }

      runCatching {
        context.contentResolver.registerContentObserver(childrenUri, true, observer)
      }

      refresh()

      awaitClose {
        runCatching { context.contentResolver.unregisterContentObserver(observer) }
      }
    }
  }

  private suspend fun queryTreeImages(
    treeUri: Uri,
    rootDocId: String,
  ): List<GalleryPreset> = withContext(Dispatchers.IO) {
    val results = mutableListOf<GalleryPreset>()
    val subDirs = mutableListOf<Pair<String, String>>()
    val folderLabel = rootDocId.substringAfterLast(':').substringAfterLast('/').ifBlank { "Gallery" }

    scanDirectory(
      treeUri = treeUri,
      parentDocId = rootDocId,
      locationLabel = folderLabel,
      outImages = results,
      outSubDirs = subDirs,
    )

    // Check up to 4 immediate subdirectories (e.g. when user picks DCIM/ containing Camera, Screenshots)
    subDirs.take(4).forEach { (subDocId, subName) ->
      scanDirectory(
        treeUri = treeUri,
        parentDocId = subDocId,
        locationLabel = subName,
        outImages = results,
        outSubDirs = null,
      )
    }

    results
      .distinctBy { it.contentUriString }
      .sortedByDescending { it.timestampMs }
      .take(24)
  }

  private fun scanDirectory(
    treeUri: Uri,
    parentDocId: String,
    locationLabel: String,
    outImages: MutableList<GalleryPreset>,
    outSubDirs: MutableList<Pair<String, String>>?,
  ) {
    val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
    val projection = arrayOf(
      DocumentsContract.Document.COLUMN_DOCUMENT_ID,
      DocumentsContract.Document.COLUMN_DISPLAY_NAME,
      DocumentsContract.Document.COLUMN_MIME_TYPE,
      DocumentsContract.Document.COLUMN_LAST_MODIFIED,
    )

    runCatching {
      context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
        val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
        val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
        val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

        while (cursor.moveToNext()) {
          if (idIdx < 0 || mimeIdx < 0) continue
          val docId = cursor.getString(idIdx) ?: continue
          val mime = cursor.getString(mimeIdx) ?: continue
          val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
          val lastModified = if (modIdx >= 0) cursor.getLong(modIdx) else 0L

          when {
            mime == DocumentsContract.Document.MIME_TYPE_DIR && outSubDirs != null -> {
              if (!name.startsWith(".")) {
                outSubDirs += docId to name.ifBlank { locationLabel }
              }
            }
            mime.startsWith("image/") && !name.startsWith(".") -> {
              val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
              val cleanTitle = name.substringBeforeLast('.').ifBlank { "Photo" }
              outImages += GalleryPreset(
                id = "live_${docUri.toString().hashCode()}",
                title = cleanTitle,
                location = locationLabel,
                contentUriString = docUri.toString(),
                timestampMs = lastModified,
              )
            }
          }
        }
      }
    }
  }
}
