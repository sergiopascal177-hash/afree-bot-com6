package com.example.automation

import java.security.MessageDigest

object VideoSignatureHasher {

  private val timecodeRegex = Regex("""^\d{1,2}:\d{2}(?:\s*/\s*\d{1,2}:\d{2})?$""")
  private val numericCounterRegex = Regex("""^\d+(?:[.,]\d+)?\s*[kKmMbB]?$""")
  private val genericUiLabels =
    setOf(
      "like",
      "j'aime",
      "aimer",
      "liker",
      "unlike",
      "comment",
      "commenter",
      "commentaires",
      "share",
      "partager",
      "follow",
      "suivre",
      "suivi",
      "abonné",
      "s'abonner",
      "home",
      "accueil",
      "profil",
      "profile",
      "rechercher",
      "search",
      "plus",
      "more",
      "enregistrer",
      "save"
    )

  fun filterStableFragments(rawFragments: List<String>): List<String> {
    return rawFragments
      .asSequence()
      .map { it.trim().replace(Regex("""\s+"""), " ") }
      .filter { it.length >= 2 }
      .filterNot { timecodeRegex.matches(it) }
      .filterNot { numericCounterRegex.matches(it) }
      .filterNot { it.lowercase() in genericUiLabels }
      .distinct()
      .take(8)
      .toList()
  }

  fun buildDisplayLabel(stableFragments: List<String>): String {
    if (stableFragments.isEmpty()) return "Vidéo Afree (sans légende)"
    val joined = stableFragments.take(2).joinToString(" — ")
    return if (joined.length > 64) joined.take(61) + "…" else joined
  }

  fun computeSignature(packageName: String, stableFragments: List<String>, fallbackToken: String = ""): String {
    val payload =
      if (stableFragments.isNotEmpty()) {
        "$packageName|${stableFragments.joinToString("|") { it.lowercase() }}"
      } else {
        "$packageName|fallback|$fallbackToken"
      }
    val digest = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }.take(24)
  }
}
