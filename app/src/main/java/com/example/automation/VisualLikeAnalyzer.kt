package com.example.automation

import android.graphics.Bitmap
import android.graphics.Rect
import kotlin.math.max
import kotlin.math.min

data class VisualLikeResult(
  val isAlreadyLiked: Boolean,
  val warmPixelRatio: Float,
  val sampledPixelCount: Int
)

object VisualLikeAnalyzer {

  private const val LIKED_RATIO_THRESHOLD = 0.055f

  fun analyzeBitmapRegion(bitmap: Bitmap, targetBounds: Rect): VisualLikeResult {
    val clampedLeft = targetBounds.left.coerceIn(0, (bitmap.width - 1).coerceAtLeast(0))
    val clampedTop = targetBounds.top.coerceIn(0, (bitmap.height - 1).coerceAtLeast(0))
    val clampedRight = targetBounds.right.coerceIn(clampedLeft, bitmap.width)
    val clampedBottom = targetBounds.bottom.coerceIn(clampedTop, bitmap.height)

    val regionWidth = clampedRight - clampedLeft
    val regionHeight = clampedBottom - clampedTop
    if (regionWidth <= 2 || regionHeight <= 2) {
      return VisualLikeResult(isAlreadyLiked = false, warmPixelRatio = 0f, sampledPixelCount = 0)
    }

    val pixels = IntArray(regionWidth * regionHeight)
    bitmap.getPixels(pixels, 0, regionWidth, clampedLeft, clampedTop, regionWidth, regionHeight)
    return analyzeLikeRegionPixels(pixels, regionWidth, regionHeight)
  }

  fun analyzeLikeRegionPixels(pixels: IntArray, width: Int, height: Int): VisualLikeResult {
    if (pixels.isEmpty() || width <= 0 || height <= 0) {
      return VisualLikeResult(isAlreadyLiked = false, warmPixelRatio = 0f, sampledPixelCount = 0)
    }

    val step = if (pixels.size > 4000) 2 else 1
    var warmCount = 0
    var sampled = 0

    var index = 0
    while (index < pixels.size) {
      val color = pixels[index]
      if (isWarmLikedColor(color)) {
        warmCount++
      }
      sampled++
      index += step
    }

    val ratio = if (sampled > 0) warmCount.toFloat() / sampled.toFloat() else 0f
    return VisualLikeResult(
      isAlreadyLiked = ratio >= LIKED_RATIO_THRESHOLD,
      warmPixelRatio = ratio,
      sampledPixelCount = sampled
    )
  }

  internal fun isWarmLikedColor(argb: Int): Boolean {
    val alpha = (argb ushr 24) and 0xFF
    if (alpha < 128) return false

    val r = ((argb ushr 16) and 0xFF) / 255f
    val g = ((argb ushr 8) and 0xFF) / 255f
    val b = (argb and 0xFF) / 255f

    val maxC = max(r, max(g, b))
    val minC = min(r, min(g, b))
    val delta = maxC - minC

    if (maxC < 0.35f || delta < 0.08f) return false

    val saturation = if (maxC == 0f) 0f else delta / maxC
    if (saturation < 0.42f) return false

    var hue =
      when {
        delta == 0f -> 0f
        maxC == r -> 60f * (((g - b) / delta) % 6f)
        maxC == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
      }
    if (hue < 0f) hue += 360f

    val isRedCrimsonPink = hue <= 24f || hue >= 322f
    val isCoralOrange = hue in 24f..34f && saturation >= 0.65f && maxC >= 0.50f
    return isRedCrimsonPink || isCoralOrange
  }
}
