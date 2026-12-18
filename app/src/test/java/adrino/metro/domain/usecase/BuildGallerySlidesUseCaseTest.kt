package adrino.metro.domain.usecase

import adrino.metro.domain.model.GalleryPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BuildGallerySlidesUseCaseTest {

  private val useCase = BuildGallerySlidesUseCase()
  private val liveSlides = listOf(
    GalleryPreset("live_1", "IMG_001", "Camera", contentUriString = "content://tree/1", timestampMs = 200L),
    GalleryPreset("live_2", "IMG_002", "Camera", contentUriString = "content://tree/2", timestampMs = 100L),
  )

  @Test
  fun `prepends existing custom photos, appends live folder items, and skips missing files`() {
    val result = useCase(
      customPaths = listOf("/valid/a.jpg", "/missing/b.jpg", "/valid/c.jpg"),
      liveFolderSlides = liveSlides,
      pinnedSlideId = null,
      manualIndex = null,
      tickerTick = 0,
      fileExists = { it.startsWith("/valid/") },
    )

    assertEquals(4, result.slides.size)
    assertEquals("custom_a.jpg", result.slides[0].id)
    assertEquals("custom_c.jpg", result.slides[1].id)
    assertEquals("live_1", result.slides[2].id)
    assertEquals("live_2", result.slides[3].id)
  }

  @Test
  fun `returns empty list with zero dummy slides when nothing is linked`() {
    val result = useCase(
      customPaths = emptyList(),
      liveFolderSlides = emptyList(),
      pinnedSlideId = null,
      manualIndex = 3,
      tickerTick = 7,
      fileExists = { false },
    )
    assertTrue(result.slides.isEmpty())
    assertEquals(0, result.activeIndex)
  }

  @Test
  fun `manual index overrides pinned slide and wraps negative indices`() {
    val result = useCase(
      customPaths = emptyList(),
      liveFolderSlides = liveSlides,
      pinnedSlideId = "live_1",
      manualIndex = -1,
      tickerTick = 0,
      fileExists = { false },
    )
    assertEquals(1, result.activeIndex)
  }

  @Test
  fun `pinned slide wins over ticker tick when manual index is null`() {
    val result = useCase(
      customPaths = emptyList(),
      liveFolderSlides = liveSlides,
      pinnedSlideId = "live_2",
      manualIndex = null,
      tickerTick = 0,
      fileExists = { false },
    )
    assertEquals(1, result.activeIndex)
  }

  @Test
  fun `cycles by ticker when nothing is pinned or manually selected`() {
    val result = useCase(
      customPaths = emptyList(),
      liveFolderSlides = liveSlides,
      pinnedSlideId = null,
      manualIndex = null,
      tickerTick = 5,
      fileExists = { false },
    )
    assertEquals(1, result.activeIndex)
  }
}
