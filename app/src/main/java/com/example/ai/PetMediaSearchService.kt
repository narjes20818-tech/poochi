package com.example.ai

import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

private const val MEDIA_TAG = "PetMediaSearchService"
private const val USER_AGENT = "PouchiPetApp/1.0 (Android; VirtualPet)"
private const val MAX_URL_LENGTH = 980

data class WebImageResult(
    val imageUrl: String,
    val title: String?,
)

data class WebAudioResult(
    val audioUrl: String,
    val title: String,
    val artist: String,
    val artworkUrl: String?,
)

class PetMediaSearchService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    suspend fun searchImage(query: String): WebImageResult? = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) return@withContext null

        val searchQueries = buildList {
            val mapped = translateTopicToEnglish(cleanQuery, isAudio = false)
            if (mapped.isNotBlank()) add(mapped)
            if (!mapped.equals(cleanQuery, ignoreCase = true)) add(cleanQuery)
        }

        for (q in searchQueries) {
            searchWikipediaImage(lang = "en", query = q)?.let { return@withContext it }
            searchWikimediaImage(q)?.let { return@withContext it }
            searchOpenverseImage(q)?.let { return@withContext it }
            if (containsPersianLetters(q)) {
                searchWikipediaImage(lang = "fa", query = q)?.let { return@withContext it }
            }
        }

        // Broad safe fallback so valid requests rarely come back empty
        searchOpenverseImage("cute fantasy dragon nature")
            ?: searchWikimediaImage("cute cat")
    }

    suspend fun searchAudioOrMusic(query: String): WebAudioResult? = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) return@withContext null

        val mapped = translateTopicToEnglish(cleanQuery, isAudio = true).ifBlank { cleanQuery }
        val lower = "$mapped $cleanQuery".lowercase()
        val prefersSoundEffect = listOf(
            "rain", "ocean", "sea", "bird", "cat", "dog", "meow", "bark", "thunder",
            "wind", "nature", "sound effect", "waterfall", "forest", "ambient",
            "باران", "بارون", "دریا", "پرنده", "گربه", "سگ", "طبیعت", "رعد", "آبشار", "جنگل", "صدا"
        ).any { it in lower }

        val queries = listOf(mapped, cleanQuery).distinct()
        for (q in queries) {
            if (prefersSoundEffect) {
                searchWikimediaAudio(q)?.let { return@withContext it }
                searchDeezerMusic(q)?.let { return@withContext it }
                searchItunesMusic(q)?.let { return@withContext it }
            } else {
                searchDeezerMusic(q)?.let { return@withContext it }
                searchItunesMusic(q)?.let { return@withContext it }
                searchWikimediaAudio(q)?.let { return@withContext it }
            }
        }

        val fallbackQuery = if (prefersSoundEffect) "rain nature" else "happy upbeat pop"
        searchDeezerMusic(fallbackQuery)
            ?: searchItunesMusic(fallbackQuery)
            ?: searchWikimediaAudio("piano")
    }

    private fun normalizeHttpsUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val https = when {
            trimmed.startsWith("https://", ignoreCase = true) -> "https://" + trimmed.substring(8)
            trimmed.startsWith("http://", ignoreCase = true) -> "https://" + trimmed.substring(7)
            trimmed.startsWith("//") -> "https:$trimmed"
            else -> return null
        }
        return https.takeIf { it.length in 10..MAX_URL_LENGTH }
    }

    private fun executeGet(url: String): String? {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json")
            .build()
        return try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.w(MEDIA_TAG, "HTTP ${response.code} for $url")
                    null
                } else {
                    response.body?.string()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(MEDIA_TAG, "Request failed for $url", e)
            null
        }
    }

    private fun searchDeezerMusic(query: String): WebAudioResult? {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://api.deezer.com/search?q=$encoded&limit=8"
        val body = executeGet(url) ?: return null
        return try {
            val root = JSONObject(body)
            val data = root.optJSONArray("data") ?: return null
            for (i in 0 until data.length()) {
                val item = data.optJSONObject(i) ?: continue
                val preview = normalizeHttpsUrl(item.optString("preview")) ?: continue
                val title = item.optString("title").trim().ifEmpty { query }
                val artist = item.optJSONObject("artist")?.optString("name")?.trim().orEmpty()
                    .ifEmpty { "Unknown Artist" }
                val rawArt = item.optJSONObject("album")?.optString("cover_medium").orEmpty()
                val art = normalizeHttpsUrl(rawArt)
                return WebAudioResult(
                    audioUrl = preview,
                    title = title,
                    artist = artist,
                    artworkUrl = art,
                )
            }
            null
        } catch (e: Exception) {
            Log.w(MEDIA_TAG, "Failed parsing Deezer JSON", e)
            null
        }
    }

    private fun searchItunesMusic(query: String): WebAudioResult? {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://itunes.apple.com/search?term=$encoded&media=music&entity=song&limit=8"
        val body = executeGet(url) ?: return null
        return try {
            val root = JSONObject(body)
            val results = root.optJSONArray("results") ?: return null
            for (i in 0 until results.length()) {
                val item = results.optJSONObject(i) ?: continue
                val preview = normalizeHttpsUrl(item.optString("previewUrl")) ?: continue
                val track = item.optString("trackName").trim().ifEmpty { query }
                val artist = item.optString("artistName").trim().ifEmpty { "Unknown Artist" }
                val rawArt = item.optString("artworkUrl100").trim().replace("100x100bb", "400x400bb")
                val art = normalizeHttpsUrl(rawArt)
                return WebAudioResult(
                    audioUrl = preview,
                    title = track,
                    artist = artist,
                    artworkUrl = art,
                )
            }
            null
        } catch (e: Exception) {
            Log.w(MEDIA_TAG, "Failed parsing iTunes JSON", e)
            null
        }
    }

    private fun searchWikimediaAudio(query: String): WebAudioResult? {
        val encoded = URLEncoder.encode("$query filetype:audio", "UTF-8")
        val url =
            "https://commons.wikimedia.org/w/api.php?action=query&generator=search&gsrnamespace=6" +
                "&gsrsearch=$encoded&gsrlimit=8&prop=imageinfo&iiprop=url|mime&format=json"
        val body = executeGet(url) ?: return null
        return try {
            val root = JSONObject(body)
            val pages = root.optJSONObject("query")?.optJSONObject("pages") ?: return null
            val keys = pages.keys()
            var oggFallback: WebAudioResult? = null
            while (keys.hasNext()) {
                val page = pages.optJSONObject(keys.next()) ?: continue
                val titleRaw = page.optString("title")
                    .removePrefix("File:")
                    .substringBeforeLast('.')
                    .replace('_', ' ')
                    .trim()
                val infoArr = page.optJSONArray("imageinfo") ?: continue
                val info = infoArr.optJSONObject(0) ?: continue
                val audioUrl = normalizeHttpsUrl(info.optString("url")) ?: continue
                val lowerUrl = audioUrl.lowercase()
                if (lowerUrl.endsWith(".mp3") || lowerUrl.endsWith(".wav") || lowerUrl.endsWith(".m4a")) {
                    return WebAudioResult(
                        audioUrl = audioUrl,
                        title = titleRaw.ifEmpty { query },
                        artist = "Wikimedia Commons Audio",
                        artworkUrl = null,
                    )
                } else if (oggFallback == null && lowerUrl.endsWith(".ogg")) {
                    oggFallback = WebAudioResult(
                        audioUrl = audioUrl,
                        title = titleRaw.ifEmpty { query },
                        artist = "Wikimedia Commons Audio",
                        artworkUrl = null,
                    )
                }
            }
            oggFallback
        } catch (e: Exception) {
            Log.w(MEDIA_TAG, "Failed parsing Wikimedia audio JSON", e)
            null
        }
    }

    private fun searchOpenverseImage(query: String): WebImageResult? {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://api.openverse.org/v1/images/?q=$encoded&page_size=6"
        val body = executeGet(url) ?: return null
        return try {
            val root = JSONObject(body)
            val results = root.optJSONArray("results") ?: return null
            for (i in 0 until results.length()) {
                val item = results.optJSONObject(i) ?: continue
                val thumb = normalizeHttpsUrl(item.optString("thumbnail"))
                val full = normalizeHttpsUrl(item.optString("url"))
                val chosen = thumb ?: full ?: continue
                val title = item.optString("title").trim().takeIf { it.isNotEmpty() }
                return WebImageResult(
                    imageUrl = chosen,
                    title = title,
                )
            }
            null
        } catch (e: Exception) {
            Log.w(MEDIA_TAG, "Failed parsing Openverse image JSON", e)
            null
        }
    }

    private fun searchWikimediaImage(query: String): WebImageResult? {
        val encoded = URLEncoder.encode("$query filetype:bitmap", "UTF-8")
        val url =
            "https://commons.wikimedia.org/w/api.php?action=query&generator=search&gsrnamespace=6" +
                "&gsrsearch=$encoded&gsrlimit=8&prop=imageinfo&iiprop=url|mime&iiurlwidth=720&format=json"
        val body = executeGet(url) ?: return null
        return try {
            val root = JSONObject(body)
            val pages = root.optJSONObject("query")?.optJSONObject("pages") ?: return null
            val keys = pages.keys()
            while (keys.hasNext()) {
                val page = pages.optJSONObject(keys.next()) ?: continue
                val title = page.optString("title")
                    .removePrefix("File:")
                    .substringBeforeLast('.')
                    .replace('_', ' ')
                    .trim()
                val infoArr = page.optJSONArray("imageinfo") ?: continue
                val info = infoArr.optJSONObject(0) ?: continue
                val mime = info.optString("mime").lowercase()
                if (!mime.startsWith("image/") || mime == "image/svg+xml" || mime == "image/tiff") {
                    continue
                }
                val thumbUrl = normalizeHttpsUrl(info.optString("thumburl"))
                val fullUrl = normalizeHttpsUrl(info.optString("url"))
                val chosen = thumbUrl ?: fullUrl ?: continue
                return WebImageResult(
                    imageUrl = chosen,
                    title = title.ifEmpty { null },
                )
            }
            null
        } catch (e: Exception) {
            Log.w(MEDIA_TAG, "Failed parsing Wikimedia image JSON", e)
            null
        }
    }

    private fun searchWikipediaImage(lang: String, query: String): WebImageResult? {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url =
            "https://$lang.wikipedia.org/w/api.php?action=query&generator=search&gsrsearch=$encoded" +
                "&gsrlimit=6&prop=pageimages&piprop=thumbnail&pithumbsize=720&format=json"
        val body = executeGet(url) ?: return null
        return try {
            val root = JSONObject(body)
            val pages = root.optJSONObject("query")?.optJSONObject("pages") ?: return null
            val keys = pages.keys()
            while (keys.hasNext()) {
                val page = pages.optJSONObject(keys.next()) ?: continue
                val thumb = page.optJSONObject("thumbnail") ?: continue
                val source = normalizeHttpsUrl(thumb.optString("source")) ?: continue
                return WebImageResult(
                    imageUrl = source,
                    title = page.optString("title").takeIf { it.isNotBlank() },
                )
            }
            null
        } catch (e: Exception) {
            Log.w(MEDIA_TAG, "Failed parsing Wikipedia image JSON", e)
            null
        }
    }

    private fun containsPersianLetters(text: String): Boolean =
        text.any { it in '\u0600'..'\u06FF' }

    private fun translateTopicToEnglish(raw: String, isAudio: Boolean): String {
        val norm = raw.lowercase()
            .replace('ي', 'ی')
            .replace('ك', 'ک')
        if (!containsPersianLetters(norm)) return raw.trim()

        val matches = mutableListOf<String>()
        val dictionary = listOf(
            "گربه" to "cute cat",
            "پیشی" to "kitten",
            "سگ" to "cute puppy",
            "هاپو" to "puppy",
            "اژدها" to "cute dragon",
            "دایناسور" to "cute dinosaur",
            "پرنده" to "colorful bird",
            "طوطی" to "parrot",
            "پروانه" to "butterfly",
            "ماهی" to "tropical fish",
            "گل" to "beautiful flowers",
            "رز" to "red rose",
            "درخت" to "green tree",
            "جنگل" to "green forest",
            "کوه" to "mountain landscape",
            "دریا" to "ocean beach",
            "ساحل" to "sunny beach",
            "آبشار" to "waterfall",
            "آسمان" to "blue sky",
            "ستاره" to "starry night sky",
            "ماه" to "full moon",
            "خورشید" to "sunrise",
            "غروب" to "sunset",
            "کهکشان" to "galaxy nebula",
            "فضا" to "outer space",
            "برف" to "snowy winter",
            "پاییز" to "autumn leaves",
            "بهار" to "spring nature",
            "باران" to "rain",
            "بارون" to "rain",
            "رعد" to "thunderstorm",
            "ماشین" to "sports car",
            "موتور" to "motorcycle",
            "هواپیما" to "airplane",
            "پیتزا" to "pizza",
            "کیک" to "chocolate cake",
            "بستنی" to "ice cream",
            "قهوه" to "coffee",
            "چای" to "tea",
            "طبیعت" to "nature scenery",
            "ایران" to "Iran",
            "تهران" to "Tehran",
            "اصفهان" to "Isfahan",
            "شیراز" to "Shiraz",
            "فوتبال" to "football soccer",
            "کیوت" to "cute",
            "ناز" to "cute",
            "قشنگ" to "beautiful",
            "زیبا" to "beautiful",
            "شاد" to "happy upbeat pop",
            "انرژی" to "energetic dance",
            "آروم" to "calm relaxing",
            "آرام" to "calm ambient",
            "غمگین" to "sad acoustic",
            "عاشقانه" to "romantic acoustic",
            "لایت" to "chill lo-fi",
            "پیانو" to "piano",
            "گیتار" to "guitar",
            "ویولن" to "violin",
            "سنتی" to "persian classical music",
            "پاپ" to "pop music",
            "راک" to "rock music",
            "رپ" to "hip hop",
            "کلاسیک" to "classical orchestra",
            "بی کلام" to "instrumental",
            "بی‌کلام" to "instrumental",
            "خواب" to "sleep lullaby",
        )
        for ((fa, en) in dictionary) {
            if (fa in norm) matches += en
        }
        val asciiWords = norm.split(Regex("\\s+"))
            .filter { token -> token.any { it in 'a'..'z' || it in '0'..'9' } }
        matches.addAll(asciiWords)

        return if (matches.isNotEmpty()) {
            matches.distinct().joinToString(" ")
        } else {
            if (isAudio) "happy upbeat pop music" else "cute cat"
        }
    }
}
