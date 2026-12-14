package com.example

import com.example.automation.VideoSignatureHasher
import com.example.automation.VisualLikeAnalyzer
import com.example.service.AccessibilityHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun signatureHasher_ignoresVolatileCountersAndTimecodes() {
    val fragmentsBeforeLike = listOf("@creator_afree", "Danse du week-end", "1.2K", "00:14", "J'aime")
    val fragmentsAfterLike = listOf("@creator_afree", "Danse du week-end", "1.3K", "00:19", "J'aime")

    val stableA = VideoSignatureHasher.filterStableFragments(fragmentsBeforeLike)
    val stableB = VideoSignatureHasher.filterStableFragments(fragmentsAfterLike)

    val sigA = VideoSignatureHasher.computeSignature("com.afree.app", stableA)
    val sigB = VideoSignatureHasher.computeSignature("com.afree.app", stableB)

    assertEquals(sigA, sigB)
    assertEquals("@creator_afree — Danse du week-end", VideoSignatureHasher.buildDisplayLabel(stableA))
  }

  @Test
  fun signatureHasher_distinguishesDifferentVideos() {
    val sigA =
      VideoSignatureHasher.computeSignature(
        "com.afree.app",
        VideoSignatureHasher.filterStableFragments(listOf("@user1", "Première vidéo"))
      )
    val sigB =
      VideoSignatureHasher.computeSignature(
        "com.afree.app",
        VideoSignatureHasher.filterStableFragments(listOf("@user2", "Deuxième vidéo"))
      )
    assertNotEquals(sigA, sigB)
  }

  @Test
  fun visualLikeAnalyzer_detectsWarmRedHeartAsAlreadyLiked() {
    val width = 20
    val height = 20
    val pixels = IntArray(width * height) { index ->
      // 25% of pixels are crimson red (#FF3B5C), rest dark background (#141414)
      if (index < 100) 0xFFFF3B5C.toInt() else 0xFF141414.toInt()
    }
    val result = VisualLikeAnalyzer.analyzeLikeRegionPixels(pixels, width, height)
    assertTrue(result.isAlreadyLiked)
    assertTrue(result.warmPixelRatio >= 0.2f)
  }

  @Test
  fun visualLikeAnalyzer_detectsWhiteOutlineAsNotLiked() {
    val width = 20
    val height = 20
    val pixels = IntArray(width * height) { index ->
      // White outline icon on dark background: no saturated warm red pixels
      if (index < 100) 0xFFFFFFFF.toInt() else 0xFF141414.toInt()
    }
    val result = VisualLikeAnalyzer.analyzeLikeRegionPixels(pixels, width, height)
    assertFalse(result.isAlreadyLiked)
  }

  @Test
  fun packageMatcher_targetsAfreeAndIgnoresSelfAndSystemUi() {
    assertTrue(AccessibilityHelper.matchesTargetPackage("com.afree.app", "afree"))
    assertTrue(AccessibilityHelper.matchesTargetPackage("com.afree.video", "com.afree.video"))
    assertFalse(AccessibilityHelper.matchesTargetPackage("com.android.systemui", "afree"))
    assertFalse(AccessibilityHelper.matchesTargetPackage("com.aistudio.afreeautolike.kxmpzq", "afree"))
  }
}
