package adrino.metro.domain.usecase

import adrino.metro.domain.model.GalleryPreset

data class GallerySlidesState(
  val slides: List<GalleryPreset>,
  val activeIndex: Int,
)

/**
 * Pure Kotlin helper that merges custom imported photos with curated scenic presets
 * and resolves the active slide index based on manual override, pin, or live ticker.
 */
class BuildGallerySlidesUseCase {
  operator fun invoke(
    customPaths: List<String>,
    presetSlides: List<GalleryPreset>,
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
          title = "personal photo ${idx + 1}",
          location = "Device Gallery",
          drawableRes = null,
          customFilePath = path,
        )
      } else {
        null
      }
    }
    val allSlides = customSlides + presetSlides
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
