package adrino.metro.domain.repository

import adrino.metro.domain.model.GalleryPreset
import kotlinx.coroutines.flow.Flow

interface GalleryMediaRepository {
  fun exists(path: String): Boolean
  suspend fun importPhotos(uriStrings: List<String>): List<String>
  suspend fun deletePhoto(path: String): Boolean
  fun observeLiveFolderImages(treeUriString: String?): Flow<List<GalleryPreset>>
  fun persistTreePermission(treeUriString: String): Boolean
  fun releaseTreePermission(treeUriString: String)
}
