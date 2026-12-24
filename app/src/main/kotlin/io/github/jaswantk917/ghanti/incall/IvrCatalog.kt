package io.github.jaswantk917.ghanti.incall

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.ArrayDeque
import java.util.UUID
import kotlin.concurrent.thread

enum class IvrAction(val wire: String) {
    Sub("sub"),
    Back("back"),
    Main("main"),
    Repeat("repeat"),
    Agent("agent"),
    ;

    companion object {
        fun fromWire(raw: String?): IvrAction = entries.firstOrNull { it.wire == raw } ?: Sub

        fun classify(label: String): IvrAction {
            val s = label.trim()
            val lower = s.lowercase()
            return when {
                "talk to agent" in lower || "customer care" in lower || "representative" in lower ||
                    "advisor" in lower || "executive" in lower || "agent" in lower || "operator" in lower ||
                    "specialist" in lower || "human" in lower ||
                    "कस्टमर केयर" in s || "प्रतिनिधि" in s || "अधिकारी" in s -> Agent
                "previous menu" in lower || "go back" in lower || "last menu" in lower || lower == "back" ||
                    "पिछले मेन्यू" in s || "पिछले मेनू" in s || "वापस" in s -> Back
                "main menu" in lower || "start over" in lower || "home menu" in lower ||
                    "मेन मेन्यू" in s || "मेन मेनू" in s || "मुख्य मेन्यू" in s || "मुख्य मेनू" in s -> Main
                "repeat" in lower || "hear again" in lower || "again" in lower || "replay" in lower ||
                    "दोबारा" in s || "दोहराने" in s || "दोहरानी" in s || "dobara" in lower -> Repeat
                else -> Sub
            }
        }
    }
}

data class IvrMenuOption(
    val digit: Char,
    val label: String,
    val action: IvrAction = IvrAction.Sub,
)

data class HelplineEntry(
    val number: String,
    val name: String,
    val category: String = "Helpline",
    val aliases: List<String> = emptyList(),
    val confidence: Float = 0.75f,
    val votes: Int = 0,
    val updatedAt: String = "",
    val paths: Map<String, List<IvrMenuOption>> = emptyMap(),
) {
    fun optionsAt(path: String): List<IvrMenuOption> = paths[path].orEmpty()

    /**
     * Breadth-first search from [fromPath] for the shortest DTMF digit sequence that reaches an
     * [IvrAction.Agent] option (e.g. `"19"` -> displayed as `1 › 9`).
     */
    fun shortestPathToAgent(fromPath: String = ""): String? {
        if (paths.isEmpty()) return null
        val queue = ArrayDeque<Pair<String, String>>() // (currentPath, pressedDigits)
        val visited = HashSet<String>()
        queue.add(fromPath to "")
        visited.add(fromPath)

        while (queue.isNotEmpty()) {
            val (curPath, steps) = queue.removeFirst()
            if (steps.length >= MAX_AGENT_BFS_DEPTH) continue
            val opts = paths[curPath].orEmpty()
            opts.firstOrNull { it.action == IvrAction.Agent }?.let { agentOpt ->
                return steps + agentOpt.digit
            }
            for (opt in opts) {
                if (opt.action != IvrAction.Sub) continue
                val nextPath = curPath + opt.digit
                if (nextPath in paths && visited.add(nextPath)) {
                    queue.add(nextPath to (steps + opt.digit))
                }
            }
        }
        return null
    }

    fun backOptionAt(path: String): IvrMenuOption? =
        paths[path].orEmpty().firstOrNull { it.action == IvrAction.Back }

    fun mainOptionAt(path: String): IvrMenuOption? =
        paths[path].orEmpty().firstOrNull { it.action == IvrAction.Main }

    companion object {
        private const val MAX_AGENT_BFS_DEPTH = 6
    }
}

enum class DonationOutcome {
    Shared,
    SavedLocally,
    RejectedPrivateNumber,
    Empty,
}

/**
 * Offline-first public helpline & IVR menu catalog for Tring.
 *
 * Works completely standalone without Tring++:
 * 1. Ships with bundled Indian public helplines (`assets/ivr_catalog.json`)
 * 2. Refreshes weekly in the background via ETag from the public catalog repo / worker
 * 3. Stores local votes and user-learned public helpline menus on-device, and optionally shares
 *    sanitized menu JSON (never audio, never personal numbers) when a collector endpoint is configured.
 */
class IvrCatalog internal constructor(
    private val loadBundled: () -> String?,
    private val remoteFile: File,
    private val localFile: File,
    private val readPref: (String) -> String?,
    private val writePref: (String, String) -> Unit,
    private val syncUrl: String = DEFAULT_SYNC_URL,
    private val collectorUrl: String = DEFAULT_COLLECTOR_URL,
) {
    constructor(context: Context) : this(
        loadBundled = {
            try {
                context.applicationContext.assets.open("ivr_catalog.json").bufferedReader().use { it.readText() }
            } catch (_: Exception) {
                null
            }
        },
        remoteFile = File(context.applicationContext.filesDir, "ivr_catalog_remote.json"),
        localFile = File(context.applicationContext.filesDir, "ivr_catalog_local.json"),
        readPref = { key -> context.applicationContext.getSharedPreferences("ivr_catalog_prefs", Context.MODE_PRIVATE).getString(key, null) },
        writePref = { key, value ->
            context.applicationContext.getSharedPreferences("ivr_catalog_prefs", Context.MODE_PRIVATE).edit().putString(key, value).apply()
        },
    )

    @Volatile private var index: Map<String, HelplineEntry> = emptyMap()
    @Volatile private var loaded = false

    @Synchronized
    private fun ensureLoaded() {
        if (loaded) return
        rebuildIndex()
        loaded = true
    }

    @Synchronized
    internal fun rebuildIndex() {
        val merged = LinkedHashMap<String, HelplineEntry>()
        loadBundled()?.let { parseCatalog(it) }?.forEach { (k, v) -> merged[k] = v }
        if (remoteFile.exists()) {
            runCatching { remoteFile.readText() }.getOrNull()?.let { parseCatalog(it) }?.forEach { (k, v) ->
                merged[k] = mergeEntry(merged[k], v)
            }
        }
        if (localFile.exists()) {
            runCatching { localFile.readText() }.getOrNull()?.let { parseCatalog(it) }?.forEach { (k, v) ->
                merged[k] = mergeEntry(merged[k], v)
            }
        }

        val lookupMap = HashMap<String, HelplineEntry>(merged.size * 2)
        for ((primary, entry) in merged) {
            lookupMap[primary] = entry
            for (alias in entry.aliases) {
                normalizeNumber(alias)?.let { normAlias ->
                    lookupMap.putIfAbsent(normAlias, entry)
                }
            }
        }
        index = lookupMap
    }

    private fun mergeEntry(base: HelplineEntry?, overlay: HelplineEntry): HelplineEntry {
        if (base == null) return overlay
        val mergedPaths = LinkedHashMap<String, List<IvrMenuOption>>(base.paths)
        overlay.paths.forEach { (p, opts) ->
            if (opts.isNotEmpty()) mergedPaths[p] = opts
        }
        return base.copy(
            name = overlay.name.ifBlank { base.name },
            category = overlay.category.ifBlank { base.category },
            aliases = (base.aliases + overlay.aliases).distinct(),
            confidence = overlay.confidence,
            votes = maxOf(base.votes, overlay.votes),
            updatedAt = overlay.updatedAt.ifBlank { base.updatedAt },
            paths = mergedPaths,
        )
    }

    fun lookup(number: String): HelplineEntry? {
        val norm = normalizeNumber(number) ?: return null
        ensureLoaded()
        return index[norm]
    }

    fun nameFor(number: String): String? = lookup(number)?.name

    fun hasMenu(number: String): Boolean = lookup(number)?.paths?.isNotEmpty() == true

    fun isPublicHelpline(number: String): Boolean {
        val norm = normalizeNumber(number) ?: return false
        ensureLoaded()
        if (norm in index) return true
        return isPublicHelplinePattern(norm)
    }

    /**
     * Records a "Worked" or "Changed" vote locally right away (adjusting on-device confidence),
     * and posts anonymously to the collector if configured.
     */
    fun recordVote(number: String, worked: Boolean): Boolean {
        val norm = normalizeNumber(number) ?: return false
        ensureLoaded()
        val existing = index[norm] ?: return false
        val primary = existing.number
        val delta = if (worked) 0.04f else -0.14f
        val nextConf = (existing.confidence + delta).coerceIn(0.20f, 0.99f)
        val updated = existing.copy(
            confidence = nextConf,
            votes = existing.votes + 1,
            updatedAt = todayIso(),
        )
        saveLocalEntry(primary, updated)
        rebuildIndex()

        if (collectorUrl.isNotBlank()) {
            val hash = installHash()
            thread(name = "ivr-vote", isDaemon = true) {
                postJson(
                    "$collectorUrl/vote",
                    JSONObject()
                        .put("number", primary)
                        .put("worked", worked)
                        .put("installHash", hash),
                )
            }
        }
        return true
    }

    /**
     * Saves a sanitized menu locally (strictly public helplines, zero 4+ digit PII) and optionally
     * uploads it to the collector endpoint for community consensus.
     */
    fun donateMenu(
        number: String,
        brand: String?,
        paths: Map<String, List<IvrMenuOption>>,
        uploadIfConfigured: Boolean = true,
    ): DonationOutcome {
        val norm = normalizeNumber(number) ?: return DonationOutcome.RejectedPrivateNumber
        ensureLoaded()
        if (!isPublicHelpline(norm)) return DonationOutcome.RejectedPrivateNumber

        val sanitizedPaths = LinkedHashMap<String, List<IvrMenuOption>>()
        for ((p, opts) in paths) {
            if (p.length > MAX_PATH_DEPTH || !p.all { it in VALID_DIGITS }) continue
            val cleanOpts = opts.mapNotNull { opt ->
                if (opt.digit !in VALID_DIGITS) return@mapNotNull null
                val cleanLabel = sanitizeLabel(opt.label)
                if (cleanLabel.length < 2) return@mapNotNull null
                IvrMenuOption(opt.digit, cleanLabel.take(40), opt.action)
            }.distinctBy { it.digit }
            if (cleanOpts.isNotEmpty()) sanitizedPaths[p] = cleanOpts
        }
        if (sanitizedPaths.isEmpty()) return DonationOutcome.Empty

        val existing = index[norm]
        val primary = existing?.number ?: norm
        val cleanBrand = brand?.let { sanitizeLabel(it).take(36) }?.takeIf { it.length >= 2 }
            ?: existing?.name
            ?: "Helpline $primary"

        val updated = HelplineEntry(
            number = primary,
            name = cleanBrand,
            category = existing?.category ?: "Helpline",
            aliases = existing?.aliases.orEmpty(),
            confidence = maxOf(existing?.confidence ?: 0.72f, 0.78f),
            votes = (existing?.votes ?: 0) + 1,
            updatedAt = todayIso(),
            paths = (existing?.paths.orEmpty() + sanitizedPaths),
        )
        saveLocalEntry(primary, updated)
        rebuildIndex()

        if (uploadIfConfigured && collectorUrl.isNotBlank()) {
            val payload = buildDonationPayload(primary, cleanBrand, sanitizedPaths, installHash())
            val ok = postJson("$collectorUrl/donate", payload)
            return if (ok) DonationOutcome.Shared else DonationOutcome.SavedLocally
        }
        return DonationOutcome.SavedLocally
    }

    /** Formats a sanitized JSON snippet the user can inspect before donating. */
    fun buildDonationPayload(
        number: String,
        brand: String?,
        paths: Map<String, List<IvrMenuOption>>,
        installHash: String = installHash(),
    ): JSONObject {
        val pathsObj = JSONObject()
        paths.forEach { (p, opts) ->
            val arr = JSONArray()
            opts.forEach { opt ->
                arr.put(
                    JSONObject()
                        .put("d", opt.digit.toString())
                        .put("l", sanitizeLabel(opt.label).take(40))
                        .put("a", opt.action.wire),
                )
            }
            pathsObj.put(p, arr)
        }
        return JSONObject()
            .put("number", normalizeNumber(number) ?: number)
            .put("brand", brand?.let { sanitizeLabel(it).take(36) }.orEmpty())
            .put("installHash", installHash)
            .put("paths", pathsObj)
    }

    /** Weekly ETag-gated background refresh from the public catalog repo or collector. */
    fun syncIfStale(nowMs: Long = System.currentTimeMillis()) {
        val last = readPref(KEY_LAST_SYNC)?.toLongOrNull() ?: 0L
        if (nowMs - last < SYNC_INTERVAL_MS) return
        val targetUrl = if (collectorUrl.isNotBlank()) "$collectorUrl/catalog.json" else syncUrl
        if (targetUrl.isBlank()) return

        thread(name = "ivr-catalog-sync", isDaemon = true) {
            runCatching {
                val conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 6_000
                    readTimeout = 8_000
                    requestMethod = "GET"
                    setRequestProperty("Accept", "application/json")
                    readPref(KEY_ETAG)?.takeIf { it.isNotBlank() }?.let { setRequestProperty("If-None-Match", it) }
                }
                try {
                    when (conn.responseCode) {
                        HttpURLConnection.HTTP_NOT_MODIFIED -> {
                            writePref(KEY_LAST_SYNC, nowMs.toString())
                        }
                        HttpURLConnection.HTTP_OK -> {
                            val body = conn.inputStream.bufferedReader().use { it.readText() }
                            // Validate JSON parses cleanly before committing to disk
                            val parsed = parseCatalog(body)
                            if (parsed.isNotEmpty()) {
                                writeAtomic(remoteFile, body)
                                conn.getHeaderField("ETag")?.let { writePref(KEY_ETAG, it) }
                                writePref(KEY_LAST_SYNC, nowMs.toString())
                                rebuildIndex()
                                Log.i(TAG, "synced IVR catalog (${parsed.size} helplines)")
                            }
                        }
                        else -> Log.d(TAG, "IVR catalog sync skipped HTTP ${conn.responseCode}")
                    }
                } finally {
                    conn.disconnect()
                }
            }.onFailure {
                Log.d(TAG, "IVR catalog sync offline/unavailable: ${it.message}")
            }
        }
    }

    private fun postJson(endpoint: String, payload: JSONObject): Boolean = runCatching {
        val bytes = payload.toString().toByteArray(Charsets.UTF_8)
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            connectTimeout = 6_000
            readTimeout = 8_000
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setFixedLengthStreamingMode(bytes.size)
        }
        try {
            conn.outputStream.use { it.write(bytes) }
            conn.responseCode in 200..299
        } finally {
            conn.disconnect()
        }
    }.getOrDefault(false)

    private fun saveLocalEntry(primary: String, entry: HelplineEntry) {
        val root = if (localFile.exists()) {
            runCatching { JSONObject(localFile.readText()) }.getOrElse { JSONObject() }
        } else {
            JSONObject()
        }
        val helplines = root.optJSONObject("helplines") ?: JSONObject().also { root.put("helplines", it) }
        val pathsObj = JSONObject()
        entry.paths.forEach { (p, opts) ->
            val arr = JSONArray()
            opts.forEach { opt ->
                arr.put(
                    JSONObject()
                        .put("d", opt.digit.toString())
                        .put("l", opt.label)
                        .put("a", opt.action.wire),
                )
            }
            pathsObj.put(p, arr)
        }
        val aliasesArr = JSONArray().apply { entry.aliases.forEach(::put) }
        helplines.put(
            primary,
            JSONObject()
                .put("name", entry.name)
                .put("category", entry.category)
                .put("aliases", aliasesArr)
                .put("confidence", entry.confidence.toDouble())
                .put("votes", entry.votes)
                .put("updatedAt", entry.updatedAt)
                .put("paths", pathsObj),
        )
        root.put("version", 1).put("updatedAt", todayIso())
        writeAtomic(localFile, root.toString())
    }

    private fun writeAtomic(target: File, content: String) {
        runCatching {
            target.parentFile?.mkdirs()
            val tmp = File(target.parentFile, target.name + ".tmp")
            tmp.writeText(content)
            tmp.renameTo(target)
        }
    }

    private fun installHash(): String {
        val raw = readPref(KEY_INSTALL_ID)?.takeIf { it.isNotBlank() }
            ?: UUID.randomUUID().toString().also { writePref(KEY_INSTALL_ID, it) }
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }

    private fun todayIso(): String = LocalDate.now(ZoneOffset.UTC).toString()

    companion object {
        private const val TAG = "IvrCatalog"
        private const val ASSET_NAME = "ivr_catalog.json"
        private const val PREFS = "ivr_catalog_prefs"
        private const val KEY_ETAG = "etag"
        private const val KEY_LAST_SYNC = "last_sync_ms"
        private const val KEY_INSTALL_ID = "install_id"
        private const val SYNC_INTERVAL_MS = 7L * 24 * 60 * 60 * 1_000L
        private const val MAX_PATH_DEPTH = 8
        private val VALID_DIGITS = setOf('0', '1', '2', '3', '4', '5', '6', '7', '8', '9', '*', '#')

        const val DEFAULT_SYNC_URL = "https://raw.githubusercontent.com/jaswantk917/tring-ivr-catalog/main/catalog.json"
        const val DEFAULT_COLLECTOR_URL = "https://tring-ivr-catalog.jaswantk917.workers.dev"

        /**
         * Canonical helpline-preserving normalizer (mirrors Tring++ and Cloudflare Worker):
         * - Preserves full toll-free numbers (`18002026161`, `18001080`, `18602662666`)
         * - Preserves 3–6 digit shortcodes (`139`, `198`, `1947`, `1930`, `1906`)
         * - Strips `+91` prefix and leading `0` on STD landlines / `01800`
         */
        fun normalizeNumber(raw: String): String? {
            var digits = raw.filter { it.isDigit() }
            if (digits.isEmpty()) return null
            if (digits.startsWith("911800") || digits.startsWith("911860") || (digits.length > 10 && digits.startsWith("91"))) {
                digits = digits.drop(2)
            }
            if (digits.startsWith("01800") || digits.startsWith("01860")) digits = digits.drop(1)
            if (digits.length == 11 && digits.startsWith("0")) digits = digits.drop(1)
            return digits.takeIf { it.length in 3..12 }
        }

        /** True only for toll-free numbers (`1800`/`1860`) or 3–6 digit public shortcodes; rejects personal mobile numbers. */
        fun isPublicHelplinePattern(normalized: String): Boolean {
            if (normalized.startsWith("1800") || normalized.startsWith("1860")) return normalized.length in 7..12
            if (normalized.length in 3..6) return true
            return false
        }

        fun sanitizeLabel(label: String): String =
            label.replace(Regex("""[0-9०-९]{4,}"""), "")
                .replace(Regex("""\s+"""), " ")
                .trim(' ', '-', ',', ';', ':')

        internal fun parseCatalog(raw: String): Map<String, HelplineEntry> = runCatching {
            val root = JSONObject(raw)
            val helplines = root.optJSONObject("helplines") ?: return emptyMap()
            val out = LinkedHashMap<String, HelplineEntry>()
            helplines.keys().forEach { key ->
                val normKey = normalizeNumber(key) ?: return@forEach
                val obj = helplines.optJSONObject(key) ?: return@forEach
                val name = obj.optString("name").trim().ifBlank { return@forEach }
                val category = obj.optString("category").trim().ifBlank { "Helpline" }
                val confidence = obj.optDouble("confidence", 0.75).toFloat().coerceIn(0.1f, 1.0f)
                val votes = obj.optInt("votes", 0)
                val updatedAt = obj.optString("updatedAt").trim()
                val aliases = buildList {
                    val arr = obj.optJSONArray("aliases")
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            arr.optString(i)?.let { normalizeNumber(it) }?.let(::add)
                        }
                    }
                }
                val paths = LinkedHashMap<String, List<IvrMenuOption>>()
                val pathsObj = obj.optJSONObject("paths")
                if (pathsObj != null) {
                    pathsObj.keys().forEach { pathKey ->
                        val arr = pathsObj.optJSONArray(pathKey) ?: return@forEach
                        val opts = buildList {
                            for (i in 0 until arr.length()) {
                                val o = arr.optJSONObject(i) ?: continue
                                val d = o.optString("d").firstOrNull() ?: continue
                                val l = sanitizeLabel(o.optString("l")).takeIf { it.length >= 2 } ?: continue
                                val a = if (o.has("a")) IvrAction.fromWire(o.optString("a")) else IvrAction.classify(l)
                                add(IvrMenuOption(d, l, a))
                            }
                        }
                        if (opts.isNotEmpty()) paths[pathKey] = opts
                    }
                }
                out[normKey] = HelplineEntry(
                    number = normKey,
                    name = name,
                    category = category,
                    aliases = aliases,
                    confidence = confidence,
                    votes = votes,
                    updatedAt = updatedAt,
                    paths = paths,
                )
            }
            out
        }.getOrDefault(emptyMap())
    }
}
