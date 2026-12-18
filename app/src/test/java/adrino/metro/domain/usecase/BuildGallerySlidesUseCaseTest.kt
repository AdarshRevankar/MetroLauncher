package adrino.metro.domain.usecase

import adrino.metro.domain.model.GalleryPreset
import org.junit.Assert.assertEquals
import org.junit.Test

class BuildGallerySlidesUseCaseTest {

  private val useCase = BuildGallerySlidesUseCase()
  private val presets = listOf(
    GalleryPreset("alpine", "Alpine", "Ridge", drawableRes = 10),
    GalleryPreset("aurora", "Aurora", "Fjord", drawableRes = 20),
  )

  @Test
  fun `prepends existing custom photos and skips missing files`() {
    val result = useCase(
      customPaths = listOf("/valid/a.jpg", "/missing/b.jpg", "/valid/c.jpg"),
      presetSlides = presets,
      pinnedSlideId = null,
      manualIndex = null,
      tickerTick = 0,
      fileExists = { it.startsWith("/valid/") },
    )

    assertEquals(4, result.slides.size)
    assertEquals("custom_a.jpg", result.slides[0].id)
    assertEquals("custom_c.jpg", result.slides[1].id)
    assertEquals("alpine", result.slides[2].id)
    assertEquals("aurora", result.slides[3].id)
  }

  @Test
  fun `manual index overrides pinned slide and wraps negative indices`() {
    val result = useCase(
      customPaths = emptyList(),
      presetSlides = presets,
      pinnedSlideId = "alpine",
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
      presetSlides = presets,
      pinnedSlideId = "aurora",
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
      presetSlides = presets,
      pinnedSlideId = null,
      manualIndex = null,
      tickerTick = 5,
      fileExists = { false },
    )
    assertEquals(1, result.activeIndex)
  }

  @Test
  fun `returns index 0 when no slides exist`() {
    val result = useCase(
      customPaths = emptyList(),
      presetSlides = emptyList(),
      pinnedSlideId = null,
      manualIndex = 3,
      tickerTick = 7,
      fileExists = { false },
    )
    assertEquals(0, result.activeIndex)
  }
}
