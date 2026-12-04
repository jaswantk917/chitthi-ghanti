package io.github.jaswantk917.ghanti.incall

import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.os.VibratorManager
import android.telecom.Call
import androidx.test.platform.app.InstrumentationRegistry
import io.github.jaswantk917.ghanti.incall.BuzzPattern.Companion.forRinging
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/** On the phone, as Tring: its ring settings can be read, its buzz patterns played, and a ring Tring plays follows them. */
class PhoneRingTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val vibrator = context.getSystemService(VibratorManager::class.java).defaultVibrator

    private fun blankCall(): Call {
        val unsafeClass = Class.forName("sun.misc.Unsafe")
        val unsafe = unsafeClass.getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null)
        return unsafeClass.getMethod("allocateInstance", Class::class.java).invoke(unsafe, Call::class.java) as Call
    }

    private fun shell(command: String): String =
        ParcelFileDescriptor.AutoCloseInputStream(instrumentation.uiAutomation.executeShellCommand(command)).bufferedReader().readText()

    @Test
    fun ringGraduallyAndThePatternCanBeRead() {
        val ring = PhoneRing.read(context)
        assertNotNull("Ring gradually is hidden from apps", ring.gradual)
        assertFalse("the ringtone Tring plays carries no pattern of its own", ring.tone.toString().contains("vibration_uri"))
        val pattern = ring.pattern
        assumeTrue("this phone saves no pattern with its ringtone", pattern != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA)
        val read = PhoneRing.openPattern(context, pattern!!)?.use { BuzzPattern.read(it) }
        assertNotNull("couldn't read $pattern", read)
        assertNotNull("can't play $pattern", read!!.forRinging(vibrator))
    }

    @Test
    fun everyPatternThePhoneOffersCanBePlayed() {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA)
        val files = File("/product/media/vibration/ringtone").listFiles { f -> f.name.endsWith(".xml") }.orEmpty()
        assumeTrue("this phone has no patterns", files.isNotEmpty())
        for (file in files) {
            val read = file.inputStream().use { BuzzPattern.read(it) }
            assertNotNull("couldn't read ${file.name}", read)
            assertNotNull("can't play ${file.name}", read!!.forRinging(vibrator))
        }
    }

    /** rings the phone for about 7 seconds */
    @Test
    fun aRingFromTringBuzzesThePatternAndRisesLikeThePhone() {
        val ring = PhoneRing.read(context)
        val call = blankCall()
        instrumentation.runOnMainSync { RingThrough.ringNow(context, call) }
        try {
            if (ring.gradual == true) {
                SystemClock.sleep(2_000)
                instrumentation.runOnMainSync { assertNull("the sound waits while it buzzes", RingThrough.soundNow()) }
                SystemClock.sleep(4_500)
                instrumentation.runOnMainSync {
                    val volume = RingThrough.soundNow()
                    assertNotNull("the sound starts after 5 seconds", volume)
                    assertTrue("1.5 s into a 10 s rise: $volume", volume!! in 0.05f..0.3f)
                }
            } else {
                SystemClock.sleep(1_000)
                instrumentation.runOnMainSync { assertEquals(1f, RingThrough.soundNow()) }
            }
        } finally {
            instrumentation.runOnMainSync { RingThrough.stop(context, call) }
        }
        // a ring through Do Not Disturb buzzes as an alarm; the history isn't in time order, its lines start with the time
        val mine = shell("dumpsys vibrator_manager").lines().filter { ("usage: RINGTONE" in it || "usage: ALARM" in it) && context.packageName + " " in it }
        val last = mine.maxByOrNull { it.trim().take(18) }
        assertNotNull("Tring's ring didn't buzz", last)
        assertFalse("another buzz cut in over the ring: $last", "cancelled_superseded" in last!!)
        if (ring.pattern != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            assertFalse("the classic buzz played instead of the phone's pattern", "Step=800ms" in last)
        }
    }
}
