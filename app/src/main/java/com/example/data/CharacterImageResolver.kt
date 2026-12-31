package com.example.data

import android.content.Context
import android.util.Log
import coil.ImageLoader
import coil.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Resolves and caches character portrait URLs using Wikipedia's REST Summary & PageImages APIs
 * (plus the public Disney Character API as an extra source for Disney characters), and provides
 * a Wikimedia-compliant Coil [ImageLoader].
 */
object CharacterImageResolver {

    private const val TAG = "CharacterImageResolver"
    private const val USER_AGENT =
        "GuessTheCharactersAndroid/1.0 (https://example.org/guess-the-characters; educational trivia)"

    private val urlCache = ConcurrentHashMap<String, String>()
    private val failedCache = ConcurrentHashMap.newKeySet<String>()

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "application/json, image/*")
                    .build()
                chain.proceed(request)
            }
            .build()
    }

    @Volatile
    private var sharedImageLoader: ImageLoader? = null

    fun getImageLoader(context: Context): ImageLoader {
        return sharedImageLoader ?: synchronized(this) {
            sharedImageLoader ?: ImageLoader.Builder(context.applicationContext)
                .okHttpClient(okHttpClient)
                .crossfade(true)
                .build()
                .also { sharedImageLoader = it }
        }
    }

    fun getCachedUrl(characterId: String): String? = urlCache[characterId]

    suspend fun resolveImageUrl(entry: CharacterEntry): String? {
        urlCache[entry.id]?.let { return it }
        if (failedCache.contains(entry.id)) return null

        val resolved = withContext(Dispatchers.IO) {
            // 1. Direct Wikipedia character page summary
            fetchWikipediaSummaryImage(entry.wikiPageTitle)
                // 2. For Disney characters, try the public Disney Character API for crisp portraits
                ?: if (entry.id.startsWith("disney_")) {
                    fetchDisneyApiImage(entry.name)
                } else {
                    null
                }
                // 3. Wikipedia summary for the character's show or movie title
                ?: fetchWikipediaSummaryImage(entry.sourceTitle)
                // 4. MediaWiki search with pageimages thumbnail fallback
                ?: fetchWikipediaSearchImage("${entry.name} ${entry.sourceTitle}")
        }

        if (!resolved.isNullOrBlank()) {
            urlCache[entry.id] = resolved
            return resolved
        } else {
            failedCache.add(entry.id)
            return null
        }
    }

    suspend fun prefetch(context: Context, entry: CharacterEntry): String? {
        val url = resolveImageUrl(entry) ?: return null
        val loader = getImageLoader(context)
        val request = ImageRequest.Builder(context.applicationContext)
            .data(url)
            .build()
        loader.enqueue(request)
        return url
    }

    private fun fetchWikipediaSummaryImage(rawTitle: String): String? {
        if (rawTitle.isBlank()) return null
        val slug = URLEncoder.encode(rawTitle.trim().replace(' ', '_'), "UTF-8")
            .replace("+", "%20")
            .replace("%2F", "/")
        val url = "https://en.wikipedia.org/api/rest_v1/page/summary/$slug"
        return try {
            val request = Request.Builder().url(url).get().build()
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return null
                val json = JSONObject(body)
                val thumb = json.optJSONObject("thumbnail")?.optString("source").orEmpty()
                val original = json.optJSONObject("originalimage")?.optString("source").orEmpty()
                when {
                    thumb.isNotBlank() -> thumb
                    original.isNotBlank() -> original
                    else -> null
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Wikipedia summary lookup failed for '$rawTitle': ${e.message}")
            null
        }
    }

    private fun fetchDisneyApiImage(characterName: String): String? {
        val query = URLEncoder.encode(characterName.trim(), "UTF-8")
        val url = "https://api.disneyapi.dev/character?name=$query"
        return try {
            val request = Request.Builder().url(url).get().build()
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return null
                val json = JSONObject(body)
                val dataNode = json.opt("data") ?: return null
                when (dataNode) {
                    is JSONObject -> dataNode.optString("imageUrl").takeIf { it.isNotBlank() }
                    is org.json.JSONArray -> {
                        for (i in 0 until dataNode.length()) {
                            val item = dataNode.optJSONObject(i) ?: continue
                            val img = item.optString("imageUrl")
                            if (img.isNotBlank()) return img
                        }
                        null
                    }
                    else -> null
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Disney API lookup failed for '$characterName': ${e.message}")
            null
        }
    }

    private fun fetchWikipediaSearchImage(searchQuery: String): String? {
        val encoded = URLEncoder.encode(searchQuery.trim(), "UTF-8")
        val url =
            "https://en.wikipedia.org/w/api.php?action=query&generator=search&gsrsearch=$encoded" +
                "&gsrlimit=3&prop=pageimages&piprop=thumbnail&pithumbsize=600&format=json"
        return try {
            val request = Request.Builder().url(url).get().build()
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return null
                val pages = JSONObject(body).optJSONObject("query")?.optJSONObject("pages")
                    ?: return null
                val keys = pages.keys()
                while (keys.hasNext()) {
                    val page = pages.optJSONObject(keys.next()) ?: continue
                    val thumb = page.optJSONObject("thumbnail")?.optString("source").orEmpty()
                    if (thumb.isNotBlank()) return thumb
                }
                null
            }
        } catch (e: Exception) {
            Log.w(TAG, "Wikipedia search lookup failed for '$searchQuery': ${e.message}")
            null
        }
    }
}
