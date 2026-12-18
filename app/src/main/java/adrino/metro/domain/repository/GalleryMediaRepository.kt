package adrino.metro.domain.repository

interface GalleryMediaRepository {
  fun exists(path: String): Boolean
  suspend fun importPhotos(uriStrings: List<String>): List<String>
  suspend fun deletePhoto(path: String): Boolean
}
