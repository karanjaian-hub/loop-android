package com.iankaranja.loop.scan

data class ScannedLabel(
    val rawText: String,
    val suggestedName: String?,
    val suggestedDosage: String?,
    val suggestedFrequency: String?,
    // False whenever extraction yielded too little to trust -- the UI
    // (Phase 4.2) uses this to show "couldn't read this clearly -- fill in
    // manually" instead of silently leaving fields blank with no
    // explanation. Handwritten prescriptions hitting this case is the
    // expected common outcome, not a bug to chase.
    val isConfident: Boolean
)
