package com.cupcake.ai

/**
 * Single source of truth for the companion's 2D emotion art.
 *
 * The asset stem (e.g. `laugh`) is the shared vocabulary used by:
 *  - the in-app live face + chat bubbles (via [assetForStem]),
 *  - the floating overlay pet.
 *
 * The bracket tags accepted here are a tolerant superset: the canonical set lives in
 * [EmotionTags] and is what the prompt, grammar and scorer enforce, while the extra
 * aliases below keep older/off-script model output mapping to *some* art instead of
 * falling through to neutral.
 */
object EmotionAssets {

    private const val DIR = "cupcake/emotions"
    const val URL_PREFIX = "file:///android_asset/$DIR"
    const val HTTP_PREFIX = "/assets/$DIR"

    /** Canonical PNG stems present in `assets/cupcake/emotions/` (from the sprite sheet). */
    val ALL_STEMS: List<String> = listOf(
        "happy", "sleepy", "surprised", "sad", "angry", "thinking", "confused", "annoyed"
    )

    private val emotionToStem = mapOf(
        EmotionClassifier.Emotion.JOY to "happy",
        EmotionClassifier.Emotion.SURPRISE to "surprised",
        EmotionClassifier.Emotion.AFFECTION to "happy",
        EmotionClassifier.Emotion.JEALOUSY to "annoyed",
        EmotionClassifier.Emotion.THINKING to "thinking",
        EmotionClassifier.Emotion.SADNESS to "sad",
        EmotionClassifier.Emotion.ANGER to "angry",
        EmotionClassifier.Emotion.NEUTRAL to "happy"
    )

    /** Bracket tags emitted by the local model -> asset stem. */
    private val tagToStem = mapOf(
        "sleepy" to "sleepy",
        "confused" to "confused",
        "surprised" to "surprised",
        "shock" to "surprised",
        "happy" to "happy",
        "laugh" to "happy",
        "sad" to "sad",
        "angry" to "angry",
        "annoyed" to "annoyed",
        "thinking" to "thinking",
        "excited" to "surprised",
        "confident" to "annoyed",
        "flirty" to "annoyed",
        "lovely" to "happy",
        "love" to "happy",
        "hungry" to "happy",
        "eating" to "happy",
        "pout" to "annoyed",
        "normal" to "happy",
        // A bare "neutral" used to fall through to itself and 404 on neutral.png.
        "neutral" to "normal",
        "rage" to "angry"
    )



    private val tagRegex = Regex("\\[([a-zA-Z_]+)\\]")

    /** First bracketed emotion tag in [text], lowercased, if any. */
    fun tagOf(text: String): String? =
        tagRegex.find(text)?.groupValues?.getOrNull(1)?.lowercase()

    /** Text suitable for speaking: drops [emotion] tags and *stage directions*. */
    fun speechText(text: String): String =
        text.replace(Regex("\\s*\\[[a-zA-Z_]+]"), "")
            .replace(Regex("\\s*\\*[^*]{0,120}\\*"), "")
            .replace(Regex("\\s+"), " ")
            .trim()

    fun stemForEmotion(emotion: EmotionClassifier.Emotion): String =
        emotionToStem[emotion] ?: "normal"

    /** Resolves the best face stem for a message: explicit tag wins, else lexical detection. */
    fun stemForText(text: String): String {
        tagToStem[tagOf(text)]?.let { return it }
        return stemForEmotion(EmotionClassifier.detectEmotion(text))
    }

    fun assetForStem(stem: String): String {
        // P2-3: a bare "neutral" has no neutral.png on disk (only normal.png).
        // Canonicalize so direct callers never 404.
        val disk = if (stem.lowercase() == "neutral") "normal" else stem
        return "$URL_PREFIX/$disk.png"
    }

    fun assetForText(text: String): String = assetForStem(stemForText(text))

    fun assetFor(emotion: EmotionClassifier.Emotion): String = assetForStem(stemForEmotion(emotion))

    fun httpPathForStem(stem: String): String = "$HTTP_PREFIX/$stem.png"

    /** Maps any legacy tag/stem (e.g. "shock") onto the 9 canonical art stems. */
    fun canonicalStem(tagOrStem: String): String =
        tagToStem[tagOrStem.lowercase().trim()] ?: tagOrStem

    /** Extracts the stem ("happy") from an asset URL like "file:///android_asset/cupcake/emotions/angry.png". */
    fun stemFromAsset(assetUrl: String?): String? {
        val url = assetUrl ?: return null
        return Regex("emotions/([a-z_]+)\\.png").find(url)?.groupValues?.get(1)
    }
}
