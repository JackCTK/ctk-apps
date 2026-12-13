package cc.ctkplayground.steamtracker.data

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import cc.ctkplayground.steamtracker.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.IllegalFormatException
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

@Serializable
private data class CopyResponse(val messages: Map<String, String> = emptyMap())

@Serializable
private data class CopyCacheEntry(
    val etag: String = "",
    val messages: Map<String, String> = emptyMap(),
)

/**
 * Admin-edited copy for this app, served by the API (`GET /copy/android/{locale}`).
 *
 * Only edited keys are stored; everything else falls back to strings.xml. Cached text is loaded
 * synchronously at startup, and a background refresh updates the cache for the next launch so
 * the UI never waits on the network.
 */
object CopyOverrides {
    private val LOCALES = listOf("en", "th")
    private const val CACHE_FILE = "copy_overrides.json"
    private val json = Json { ignoreUnknownKeys = true }
    private val cacheSerializer = MapSerializer(String.serializer(), CopyCacheEntry.serializer())

    @Volatile
    private var entries: Map<String, CopyCacheEntry> = emptyMap()

    fun lookup(locale: String, name: String): String? = entries[locale]?.messages?.get(name)

    /** Read the cached overrides (small JSON file). Safe to call on the main thread at startup. */
    fun load(context: Context) {
        entries = runCatching {
            val file = File(context.filesDir, CACHE_FILE)
            if (file.exists()) {
                json.decodeFromString(cacheSerializer, file.readText())
            } else {
                emptyMap()
            }
        }.getOrDefault(emptyMap())
    }

    /** Fetch fresh overrides (ETag-aware) and persist them for the next launch. */
    suspend fun refresh(context: Context, client: OkHttpClient) = withContext(Dispatchers.IO) {
        val next = entries.toMutableMap()
        var changed = false
        for (locale in LOCALES) {
            runCatching {
                val builder = Request.Builder().url("${BuildConfig.API_BASE_URL}copy/android/$locale")
                next[locale]?.etag?.takeIf { it.isNotEmpty() }?.let { builder.header("If-None-Match", it) }
                client.newCall(builder.build()).execute().use { response ->
                    if (response.code == 304 || !response.isSuccessful) return@use
                    val body = response.body?.string() ?: return@use
                    val parsed = json.decodeFromString(CopyResponse.serializer(), body)
                    next[locale] = CopyCacheEntry(response.header("ETag").orEmpty(), parsed.messages)
                    changed = true
                }
            }
        }
        if (changed) {
            runCatching {
                File(context.filesDir, CACHE_FILE).writeText(json.encodeToString(cacheSerializer, next))
            }
        }
    }
}

/**
 * Resources whose string lookups prefer admin overrides. Everything else delegates to the
 * real Resources, so a missing override or a bad format string always falls back to strings.xml.
 */
@Suppress("DEPRECATION")
class CopyResources private constructor(
    private val base: Resources,
) : Resources(base.assets, base.displayMetrics, base.configuration) {
    private val names = ConcurrentHashMap<Int, String>()

    private fun locale(): Locale = base.configuration.locales[0] ?: Locale.ENGLISH

    private fun overrideFor(id: Int): String? {
        val name = names.getOrPut(id) {
            try {
                if (base.getResourceTypeName(id) == "string") base.getResourceEntryName(id) else ""
            } catch (_: NotFoundException) {
                ""
            }
        }
        if (name.isEmpty()) return null
        return CopyOverrides.lookup(if (locale().language == "th") "th" else "en", name)
    }

    override fun getConfiguration(): Configuration = base.configuration
    override fun getDisplayMetrics() = base.displayMetrics

    override fun getString(id: Int): String = overrideFor(id) ?: base.getString(id)

    override fun getString(id: Int, vararg formatArgs: Any?): String {
        overrideFor(id)?.let { template ->
            try {
                return String.format(locale(), template, *formatArgs)
            } catch (_: IllegalFormatException) {
                // A bad edit must never crash the app: use the bundled string instead.
            }
        }
        return base.getString(id, *formatArgs)
    }

    override fun getText(id: Int): CharSequence = overrideFor(id) ?: base.getText(id)

    override fun getText(id: Int, def: CharSequence?): CharSequence =
        overrideFor(id) ?: base.getText(id, def)

    /** One per owner (Application, Activity) so each keeps its own cached wrapper. */
    class Holder {
        private var cachedBase: Resources? = null
        private var cachedConfig: Configuration? = null
        private var cached: CopyResources? = null

        /** Wrap [base]; reuses the wrapper until the base Resources or its configuration changes. */
        @Synchronized
        fun wrap(base: Resources): Resources {
            if (base is CopyResources) return base
            val config = base.configuration
            val current = cached
            if (current != null && cachedBase === base && cachedConfig == config) return current
            return CopyResources(base).also {
                cachedBase = base
                cachedConfig = Configuration(config)
                cached = it
            }
        }
    }
}
