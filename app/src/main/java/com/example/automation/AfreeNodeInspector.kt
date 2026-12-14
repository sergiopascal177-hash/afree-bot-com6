package com.example.automation

import android.graphics.Rect
import android.os.Build
import android.view.accessibility.AccessibilityNodeInfo

enum class ExplicitLikeState {
  LIKED,
  NOT_LIKED,
  UNKNOWN
}

data class LikeNodeCandidate(
  val bounds: Rect,
  val score: Int,
  val explicitState: ExplicitLikeState,
  val clickableNode: AccessibilityNodeInfo?,
  val debugInfo: String
)

data class WindowInspectionResult(
  val packageName: String,
  val videoSignature: String,
  val displayLabel: String,
  val likeCandidate: LikeNodeCandidate?,
  val hasScrollableFeed: Boolean
)

object AfreeNodeInspector {

  private val likeKeywords =
    listOf("like", "j'aime", "jaime", "aimer", "liker", "heart", "coeur", "cœur", "love", "favori")
  private val negativeKeywords =
    listOf(
      "dislike",
      "comment",
      "share",
      "partager",
      "follow",
      "suivre",
      "bookmark",
      "save",
      "enregistrer",
      "profile",
      "profil",
      "music",
      "son",
      "search",
      "recherch"
    )
  private val alreadyLikedHints =
    listOf("unlike", "ne plus aimer", "retirer j'aime", "déjà aimé", "aimé", "liked", "selected")
  private val unlikedHints = listOf("j'aime", "aimer", "liker", "like")

  fun inspectWindow(
    root: AccessibilityNodeInfo,
    packageName: String,
    screenWidth: Int,
    screenHeight: Int
  ): WindowInspectionResult {
    val rawTexts = mutableListOf<String>()
    var bestCandidate: LikeNodeCandidate? = null
    var hasScrollable = false
    var visitedNodes = 0

    fun traverse(node: AccessibilityNodeInfo?, depth: Int) {
      if (node == null || depth > 24 || visitedNodes > 420) return
      visitedNodes++

      if (node.isScrollable) {
        hasScrollable = true
      }

      val text = node.text?.toString()?.trim().orEmpty()
      val desc = node.contentDescription?.toString()?.trim().orEmpty()
      val viewId = node.viewIdResourceName?.trim().orEmpty()
      val stateDesc =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
          node.stateDescription?.toString()?.trim().orEmpty()
        } else {
          ""
        }

      if (text.isNotEmpty() && !node.isEditable) {
        rawTexts.add(text)
      }
      if (desc.isNotEmpty() && desc.length in 3..80 && !looksLikeButtonOnly(desc)) {
        rawTexts.add(desc)
      }

      val bounds = Rect()
      node.getBoundsInScreen(bounds)
      val isVisibleOnScreen =
        !bounds.isEmpty &&
          bounds.width() > 16 &&
          bounds.height() > 16 &&
          bounds.left >= 0 &&
          bounds.top >= 0 &&
          bounds.right <= screenWidth + 24 &&
          bounds.bottom <= screenHeight + 24

      if (isVisibleOnScreen) {
        val candidate =
          scoreLikeCandidate(
            node = node,
            text = text,
            desc = desc,
            stateDesc = stateDesc,
            viewId = viewId,
            bounds = bounds,
            screenWidth = screenWidth,
            screenHeight = screenHeight
          )
        if (candidate != null && (bestCandidate == null || candidate.score > bestCandidate!!.score)) {
          bestCandidate = candidate
        }
      }

      val childCount = node.childCount
      for (i in 0 until childCount) {
        traverse(node.getChild(i), depth + 1)
      }
    }

    traverse(root, 0)

    val stableFragments = VideoSignatureHasher.filterStableFragments(rawTexts)
    val displayLabel = VideoSignatureHasher.buildDisplayLabel(stableFragments)
    val fallbackToken =
      buildString {
        append(visitedNodes)
        append(':')
        append(bestCandidate?.bounds?.toShortString() ?: "none")
      }
    val signature = VideoSignatureHasher.computeSignature(packageName, stableFragments, fallbackToken)

    return WindowInspectionResult(
      packageName = packageName,
      videoSignature = signature,
      displayLabel = displayLabel,
      likeCandidate = bestCandidate,
      hasScrollableFeed = hasScrollable
    )
  }

  private fun looksLikeButtonOnly(value: String): Boolean {
    val lower = value.lowercase()
    return likeKeywords.any { lower == it } || negativeKeywords.any { lower == it }
  }

  private fun scoreLikeCandidate(
    node: AccessibilityNodeInfo,
    text: String,
    desc: String,
    stateDesc: String,
    viewId: String,
    bounds: Rect,
    screenWidth: Int,
    screenHeight: Int
  ): LikeNodeCandidate? {
    val combinedLower = "$viewId $desc $text $stateDesc".lowercase()
    if (negativeKeywords.any { combinedLower.contains(it) }) return null

    var score = 0
    val viewIdLower = viewId.lowercase()
    val labelLower = "$desc $text".lowercase()

    if (likeKeywords.any { viewIdLower.contains(it) }) score += 60
    if (likeKeywords.any { labelLower.contains(it) }) score += 50

    if (score == 0) return null

    val clickableTarget = findClickableSelfOrParent(node)
    if (clickableTarget != null) {
      score += 20
    }

    val inRightRail =
      bounds.centerX() >= (screenWidth * 0.68f) &&
        bounds.centerY() in (screenHeight * 0.25f).toInt()..(screenHeight * 0.90f).toInt()
    if (inRightRail) score += 25

    if (bounds.width() <= (screenWidth * 0.35f) && bounds.height() <= (screenHeight * 0.22f)) {
      score += 10
    } else {
      score -= 30
    }

    if (score < 45) return null

    val explicitState = evaluateExplicitLikeState(node, labelLower, stateDesc.lowercase())

    return LikeNodeCandidate(
      bounds = bounds,
      score = score,
      explicitState = explicitState,
      clickableNode = clickableTarget,
      debugInfo = "id=$viewId desc=$desc selected=${node.isSelected} checked=${node.isChecked}"
    )
  }

  private fun evaluateExplicitLikeState(
    node: AccessibilityNodeInfo,
    labelLower: String,
    stateDescLower: String
  ): ExplicitLikeState {
    if (node.isSelected || node.isChecked) {
      return ExplicitLikeState.LIKED
    }
    if (alreadyLikedHints.any { labelLower.contains(it) || stateDescLower.contains(it) }) {
      return ExplicitLikeState.LIKED
    }
    if (unlikedHints.any { labelLower.contains(it) } && !node.isSelected && !node.isChecked) {
      // Be cautious: visual check on API 30+ can double-check custom icons that don't expose isSelected
      return ExplicitLikeState.UNKNOWN
    }
    return ExplicitLikeState.UNKNOWN
  }

  private fun findClickableSelfOrParent(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
    if (node.isClickable) return node
    var parent = node.parent
    var hops = 0
    while (parent != null && hops < 3) {
      if (parent.isClickable) return parent
      parent = parent.parent
      hops++
    }
    return null
  }
}
