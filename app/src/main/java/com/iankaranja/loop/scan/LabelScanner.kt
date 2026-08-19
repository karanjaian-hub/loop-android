package com.iankaranja.loop.scan

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LabelScanner @Inject constructor() {

    // DEFAULT_OPTIONS is the Latin-script recognizer -- entirely on-device,
    // no network call, no image or extracted text ever leaves the phone.
    // This matters specifically for prescription photos, which can contain
    // a person's name alongside medication details.
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    suspend fun scan(bitmap: Bitmap): ScannedLabel {
        val image = InputImage.fromBitmap(bitmap, 0)
        val visionText = recognizer.process(image).await()
        val rawText = visionText.text

        val suggestedDosage = DOSAGE_PATTERN.find(rawText)?.value
        val suggestedFrequency = FREQUENCY_PATTERN.find(rawText)?.value
        val suggestedName = guessName(rawText, suggestedDosage)

        // Confidence is about extraction quality, not medical accuracy --
        // it's a signal that "we found enough text to reasonably suggest
        // something," never a claim that the suggestion is correct. The
        // pre-fill-then-confirm pattern in Phase 4.2 is what actually
        // guards against a wrong-but-confident-looking suggestion.
        val isConfident = rawText.trim().length >= MIN_CONFIDENT_TEXT_LENGTH &&
            (suggestedDosage != null || suggestedName != null)

        return ScannedLabel(
            rawText = rawText,
            suggestedName = suggestedName,
            suggestedDosage = suggestedDosage,
            suggestedFrequency = suggestedFrequency,
            isConfident = isConfident
        )
    }

    // First line that's a plausible medication name: has a letter, falls
    // within a sane length range, and isn't itself the dosage match (a
    // line that's just "500mg" is not a usable name).
    private fun guessName(rawText: String, suggestedDosage: String?): String? {
        return rawText.lineSequence()
            .map { it.trim() }
            .firstOrNull { line ->
                line.length in NAME_MIN_LENGTH..NAME_MAX_LENGTH &&
                    line.any { it.isLetter() } &&
                    line != suggestedDosage
            }
    }

    companion object {
        private const val MIN_CONFIDENT_TEXT_LENGTH = 8
        private const val NAME_MIN_LENGTH = 3
        private const val NAME_MAX_LENGTH = 40

        // Matches things like "500mg", "10 ml", "2 IU" -- number, optional
        // space, then a known dosage unit. Deliberately narrow rather than
        // trying to catch every possible phrasing; a missed match just
        // means the field stays blank for manual entry, which is the safe
        // failure mode here.
        private val DOSAGE_PATTERN = Regex(
            """\d+(\.\d+)?\s?(mg|ml|mcg|g|iu|IU)\b""", RegexOption.IGNORE_CASE
        )

        // Matches "once daily", "twice daily", "every 6 hours", "2x", "3
        // times a day", etc.
        private val FREQUENCY_PATTERN = Regex(
            """(once|twice|\d+\s?x|\d+\s?times?)\s?(a\s?day|daily|per\s?day)?|every\s\d+\s?hours?""",
            RegexOption.IGNORE_CASE
        )
    }
}
