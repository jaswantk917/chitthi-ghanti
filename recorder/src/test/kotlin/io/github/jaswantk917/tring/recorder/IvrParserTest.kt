package io.github.jaswantk917.tring.recorder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class IvrParserTest {
    @Test
    fun parsesEnglishForwardAndReversePrompts() {
        val text = "For Hindi, press 1. For English, press 2. Press 3 for billing, press 9 to speak to our customer care advisor, and press star to repeat this menu."
        val opts = IvrParser.parse(text)
        assertEquals(listOf('1', '2', '3', '9', '*'), opts.map { it.digit })
        assertEquals("Hindi", opts[0].label)
        assertEquals("English", opts[1].label)
        assertEquals("Billing", opts[2].label)
        assertEquals("Talk to agent", opts[3].label)
        assertEquals("Repeat menu", opts[4].label)
    }

    @Test
    fun parsesHindiAndHinglishMenus() {
        val hi = "हिंदी के लिए 1 दबाएं। प्रीपेड के लिए दो दबाएं। कस्टमर केयर प्रतिनिधि से बात करने के लिए 9 दबाएं। मेन मेन्यू के लिए हैश दबाएं।"
        val hiOpts = IvrParser.parse(hi)
        assertEquals(listOf('1', '2', '9', '#'), hiOpts.map { it.digit })
        assertEquals("Talk to agent", hiOpts[2].label)
        assertEquals("Main menu", hiOpts[3].label)

        val hinglish = "Balance jaanne ke liye 1 dabayein. Dobara sunne ke liye star dabayein."
        val hOpts = IvrParser.parse(hinglish)
        assertEquals(listOf('1', '*'), hOpts.map { it.digit })
        assertEquals("Repeat menu", hOpts[1].label)
    }

    @Test
    fun parsesUnpunctuatedRealIciciBankHindiStream() {
        // Mirrors real SpeechRecognizer output (zero punctuation, long clauses, mixed spoken digits)
        val icici = "आपके कार्ड खाते यूपीआई आईडी को ब्लॉक करने या अपने कार्ड को सक्रिय करने या किसी अनऑथराइज्ड ट्रांजैक्शन की रिपोर्ट दर्ज करने के लिए शून्य दबाएं " +
            "नए प्रोडक्ट के निवेदन या फिर एप्लीकेशन स्टेटस जानने के लिए कृपया स्टार दबाएं " +
            "बैंक खाते के लिए एक दबाएं क्रेडिट कार्ड या प्रीपेड कार्ड के लिए दो दबाएं " +
            "यह संदेश दोहराने के लिए स्टार दबाएं पिछले मेन्यू में जाने के लिए हैश दबाएं"
        val opts = IvrParser.parse(icici)
        assertEquals(listOf('0', '*', '1', '2', '#'), opts.map { it.digit })
        assertTrue("expected concise 0 label, got ${opts[0].label}", opts[0].label.length <= 40)
        assertEquals("बैंक खाते", opts[2].label)
        assertEquals("Previous menu", opts[4].label)
    }

    @Test
    fun cachesMenusPerNumberAndPath() {
        val tmp = File.createTempFile("ivr-cache", ".json").apply { delete(); deleteOnExit() }
        val cache = IvrCache(tmp)
        cache.save("1800-123-456", "", listOf(IvrParser.Option('1', "Prepaid"), IvrParser.Option('2', "Postpaid")))
        cache.save("1800-123-456", "1", listOf(IvrParser.Option('1', "Balance"), IvrParser.Option('9', "Talk to agent")))

        val root = cache.lookup("+91 1800 123 456", "")
        assertEquals(listOf('1', '2'), root.map { it.digit })
        assertTrue(root.all { it.cached })

        val sub = cache.lookup("1800123456", "1")
        assertEquals(listOf('1', '9'), sub.map { it.digit })
        assertEquals("Talk to agent", sub[1].label)
    }
}
