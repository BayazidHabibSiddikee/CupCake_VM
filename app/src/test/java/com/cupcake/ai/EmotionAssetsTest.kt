package com.cupcake.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EmotionAssetsTest {

    private val base = "file:///android_asset/cupcake/emotions"

    @Test
    fun `bracket tag takes priority over lexical detection`() {
        val asset = EmotionAssets.assetForText("[happy] *bounces* you're so cute!")
        assertEquals("$base/happy.png", asset)
    }

    @Test
    fun `sleepy tag maps to sleepy art`() {
        val asset = EmotionAssets.assetForText("[sleepy] *yawns* good morning")
        assertEquals("$base/sleepy.png", asset)
    }

    @Test
    fun `lexical affection maps to happy art`() {
        val asset = EmotionAssets.assetForText("*blushes and looks away* i love you so much")
        assertEquals("$base/happy.png", asset)
    }

    @Test
    fun `neutral text maps to happy art`() {
        assertEquals("$base/happy.png", EmotionAssets.assetForText("the weather is okay today"))
    }

    @Test
    fun `emotion enum maps to expected stems`() {
        assertEquals("$base/angry.png", EmotionAssets.assetFor(EmotionClassifier.Emotion.ANGER))
        assertEquals("$base/sad.png", EmotionAssets.assetFor(EmotionClassifier.Emotion.SADNESS))
        assertEquals("$base/annoyed.png", EmotionAssets.assetFor(EmotionClassifier.Emotion.JEALOUSY))
        assertEquals("$base/surprised.png", EmotionAssets.assetFor(EmotionClassifier.Emotion.SURPRISE))
    }

    @Test
    fun `recommended thread count stays within sane bounds`() {
        val threads = recommendedThreadCount()
        assertTrue("threads=$threads", threads in 2..6)
    }

    @Test
    fun `stem is the shared vocabulary for app and esp`() {
        assertEquals("happy", EmotionAssets.stemForText("[happy] *bounces* hi"))
        assertEquals("/assets/cupcake/emotions/happy.png", EmotionAssets.httpPathForStem("happy"))
    }

    @Test
    fun `every stem has an http path`() {
        for (stem in EmotionAssets.ALL_STEMS) {
            assertTrue(EmotionAssets.httpPathForStem(stem).endsWith("/$stem.png"))
        }
    }
        assertEquals("neutral", EmotionAssets.stemForText("normal"))
    }

    @Test
    fun `tagOf extracts first word tag case-insensitively`() {
        assertEquals("happy", EmotionAssets.tagOf("[HAPPY] hello"))
        assertEquals("sleepy", EmotionAssets.tagOf("junk [sLeEpY] more"))
        assertNull(EmotionAssets.tagOf("no tags here"))
        assertNull(EmotionAssets.tagOf("[no-space]"))
    }

    // -- regression tests for the verify-fix pass (H5/M4/F6/F8/P2-1/P2-3) ----

    @Test
    fun `speech strip removes tags and stage directions for TTS`() {
        // Game ESP path used to speak "[happy] *waves* ..." aloud (F6/M4).
        assertEquals("hello cutie", EmotionAssets.speechText("[happy] *waves* hello cutie"))
        assertEquals("hi there", EmotionAssets.speechText("[heart_eyes] hi there"))
        assertEquals("", EmotionAssets.speechText("[sad] *sighs*"))
    }

    @Test
    fun `sticker parity - tag wins over lexical content`() {
        // P2-1: ChatScreen must agree with ChatViewModel.stemForText.
        assertEquals("sad", EmotionAssets.stemForText("[sad] *bounces* yay!"))
        assertEquals("happy", EmotionAssets.stemForText("[happy] *bounces* boo hiss"))
    }

    @Test
    fun `neutral stem never 404s on disk`() {
        // P2-3: neutral.png does not ship; only normal.png does.
        assertEquals("$base/normal.png", EmotionAssets.assetForStem("neutral"))
        assertEquals("$base/normal.png", EmotionAssets.assetForStem("normal"))
    }

}
