package io.github.jaswantk917.ghanti.incall

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class IvrCatalogTest {
    private fun loadRealAsset(): String {
        val candidates = listOf(
            File("src/main/assets/ivr_catalog.json"),
            File("app/src/main/assets/ivr_catalog.json"),
        )
        return candidates.first { it.exists() }.readText()
    }

    private fun newCatalog(assetText: String = loadRealAsset()): Pair<IvrCatalog, File> {
        val dir = File.createTempFile("ivr-cat-", "").apply { delete(); mkdirs(); deleteOnExit() }
        val prefs = HashMap<String, String>()
        val catalog = IvrCatalog(
            loadBundled = { assetText },
            remoteFile = File(dir, "remote.json"),
            localFile = File(dir, "local.json"),
            readPref = { prefs[it] },
            writePref = { k, v -> prefs[k] = v },
            syncUrl = "",
            collectorUrl = "",
        )
        return catalog to dir
    }

    @Test
    fun bundledAssetParsesAndMatchesPrimaryAndAliases() {
        val (catalog, _) = newCatalog()

        val hdfcPrimary = catalog.lookup("1800 1600")
        assertNotNull(hdfcPrimary)
        assertEquals("HDFC Bank", hdfcPrimary!!.name)

        val hdfcAlias = catalog.lookup("+91 1800 202 6161")
        assertNotNull(hdfcAlias)
        assertEquals("HDFC Bank", hdfcAlias!!.name)

        assertEquals("ICICI Bank", catalog.nameFor("+91 1800 1080"))
        assertEquals("IRCTC RailMadad", catalog.nameFor("139"))
        assertEquals("UIDAI Aadhaar Helpline", catalog.nameFor("1947"))
        assertEquals("IndiGo Airlines", catalog.nameFor("0124-6173838"))
        assertNull(catalog.nameFor("+91 98765 43210"))
    }

    @Test
    fun shortestPathToAgentFindsDirectAndNestedRoutes() {
        val (catalog, _) = newCatalog()
        val icici = catalog.lookup("18001080")!!
        assertEquals("19", icici.shortestPathToAgent(""))
        assertEquals("9", icici.shortestPathToAgent("1"))
        assertEquals("9", icici.shortestPathToAgent("11"))

        val cyber = catalog.lookup("1930")!!
        assertEquals("1", cyber.shortestPathToAgent(""))
    }

    @Test
    fun rejectsPersonalMobileNumbersAndStripsPiiDigitsFromDonations() {
        val (catalog, _) = newCatalog()
        assertFalse(catalog.isPublicHelpline("+91 98765 43210"))
        assertTrue(catalog.isPublicHelpline("1800 999 0000"))
        assertTrue(catalog.isPublicHelpline("139"))

        val rejected = catalog.donateMenu(
            number = "+91 98765 43210",
            brand = "Friend",
            paths = mapOf("" to listOf(IvrMenuOption('1', "Hello"))),
        )
        assertEquals(DonationOutcome.RejectedPrivateNumber, rejected)

        val outcome = catalog.donateMenu(
            number = "1800-555-0199",
            brand = "Acme Support",
            paths = mapOf(
                "" to listOf(
                    IvrMenuOption('1', "Account 45891234 balance", IvrAction.Sub),
                    IvrMenuOption('9', "Talk to agent", IvrAction.Agent),
                ),
            ),
        )
        assertEquals(DonationOutcome.SavedLocally, outcome)

        val saved = catalog.lookup("18005550199")
        assertNotNull(saved)
        assertEquals("Acme Support", saved!!.name)
        assertEquals("Account balance", saved.optionsAt("")[0].label)
        assertEquals("9", saved.shortestPathToAgent(""))
    }

    @Test
    fun recordVoteUpdatesConfidenceAndPersistsLocally() {
        val (catalog, dir) = newCatalog()
        val before = catalog.lookup("18001080")!!.confidence
        assertTrue(catalog.recordVote("18001080", worked = false))
        val afterDown = catalog.lookup("18001080")!!.confidence
        assertTrue("confidence should drop after Changed vote", afterDown < before)

        // Reload fresh catalog instance pointing at same localFile
        val reloaded = IvrCatalog(
            loadBundled = { loadRealAsset() },
            remoteFile = File(dir, "remote.json"),
            localFile = File(dir, "local.json"),
            readPref = { null },
            writePref = { _, _ -> },
            syncUrl = "",
            collectorUrl = "",
        )
        assertEquals(afterDown, reloaded.lookup("18001080")!!.confidence, 0.001f)
    }
}
