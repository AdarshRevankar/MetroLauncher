package adrino.metro.domain.usecase

import adrino.metro.domain.model.GalleryPreset

data class GallerySlidesState(
  val slides: List<GalleryPreset>,
  val activeIndex: Int,
)

/**
 * Merges live device gallery folder items and user-picked photos (with zero dummy preset images)
 * and resolves the active slide index based on manual override, pin, or live ticker.
 */
class BuildGallerySlidesUseCase {
  operator fun invoke(
    customPaths: List<String>,
    liveFolderSlides: List<GalleryPreset>,
    pinnedSlideId: String?,
    manualIndex: Int?,
    tickerTick: Int,
    fileExists: (String) -> Boolean,
    fileNameExtractor: (String) -> String = { path -> path.substringAfterLast('/').substringAfterLast('\\') },
  ): GallerySlidesState {
    val customSlides = customPaths.mapIndexedNotNull { idx, path ->
      if (fileExists(path)) {
        val fileName = fileNameExtractor(path)
        GalleryPreset(
          id = "custom_$fileName",
          title = "gallery photo ${idx + 1}",
          location = "Picked Photo",
          drawableRes = null,
          customFilePath = path,
        )
      } else {
        null
      }
    }
    val allSlides = (customSlides + liveFolderSlides).distinctBy { it.id }
    val pinnedSlideIndex = pinnedSlideId?.let { pinnedId ->
      allSlides.indexOfFirst { it.id == pinnedId }.takeIf { it >= 0 }
    }
    val resolvedIndex = when {
      allSlides.isEmpty() -> 0
      manualIndex != null -> ((manualIndex % allSlides.size) + allSlides.size) % allSlides.size
      pinnedSlideIndex != null -> pinnedSlideIndex
      else -> ((tickerTick % allSlides.size) + allSlides.size) % allSlides.size
    }
    return GallerySlidesState(slides = allSlides, activeIndex = resolvedIndex)
  }
}
