package com.example.data.local

enum class ActionType(val labelFr: String) {
  STARTED("Automatisation démarrée"),
  STOPPED("Automatisation arrêtée"),
  NEW_VIDEO("Nouvelle vidéo détectée"),
  LIKED("Like effectué"),
  ALREADY_LIKED("Déjà likée (ignorée)"),
  DUPLICATE_SKIPPED("Doublon évité"),
  SCROLLED("Défilement vers suivante"),
  ERROR("Avertissement / Pause")
}

enum class DetectionMethod(val labelFr: String) {
  ACCESSIBILITY("Accessibilité"),
  VISUAL_RECOGNITION("Reconnaissance visuelle"),
  DEDUP_CACHE("Anti-doublon"),
  GESTURE("Geste"),
  SYSTEM("Système")
}
