package com.sahil.vehicletracker.data.remote

import com.sahil.vehicletracker.BuildConfig
import com.sahil.vehicletracker.domain.model.VehicleCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class VehicleImageCandidate(
    val title: String,
    val thumbnailUrl: String,
    val mimeType: String,
    val attribution: String
)

sealed class VehicleImageSearchResult {
    data class Success(val candidates: List<VehicleImageCandidate>) : VehicleImageSearchResult()
    data class Error(val message: String) : VehicleImageSearchResult()
}

interface VehicleImageProvider {
    suspend fun searchModelImages(
        manufacturer: String?,
        model: String?,
        category: VehicleCategory
    ): VehicleImageSearchResult

    suspend fun downloadImageBytes(url: String): ByteArray?
}

/**
 * Keyless, attribution-preserving image provider backed by Wikimedia Commons MediaWiki API.
 * Transmits only non-personal vehicle make/model/category search terms.
 */
class WikimediaCommonsImageProvider : VehicleImageProvider {

    companion object {
        private const val API_BASE = "https://commons.wikimedia.org/w/api.php"
        private const val CONNECT_TIMEOUT_MS = 8_000
        private const val READ_TIMEOUT_MS = 10_000
        private const val MAX_IMAGE_BYTES = 10 * 1024 * 1024
        private val ALLOWED_MIMES = setOf("image/jpeg", "image/jpg", "image/png", "image/webp")
    }

    override suspend fun searchModelImages(
        manufacturer: String?,
        model: String?,
        category: VehicleCategory
    ): VehicleImageSearchResult = withContext(Dispatchers.IO) {
        val queryParts = listOfNotNull(
            manufacturer?.trim()?.takeIf { it.isNotEmpty() },
            model?.trim()?.takeIf { it.isNotEmpty() }
        )
        if (queryParts.isEmpty()) {
            return@withContext VehicleImageSearchResult.Error(
                "Enter a manufacturer or model name first to search for vehicle images."
            )
        }

        val categoryHint = when (category) {
            VehicleCategory.TWO_WHEELER -> "motorcycle scooter"
            VehicleCategory.CAR -> "car automobile"
            VehicleCategory.OTHER_FOUR_WHEELER -> "vehicle"
            VehicleCategory.ELECTRIC_VEHICLE -> "electric vehicle"
        }
        val searchQuery = (queryParts + categoryHint).joinToString(" ")
        val encodedQuery = URLEncoder.encode(searchQuery, "UTF-8")

        val requestUrl = "$API_BASE?action=query&generator=search&gsrnamespace=6" +
            "&gsrsearch=$encodedQuery&gsrlimit=8&prop=imageinfo" +
            "&iiprop=url|mime|extmetadata&iiurlwidth=800&format=json"

        return@withContext try {
            val jsonText = fetchText(requestUrl)
                ?: return@withContext VehicleImageSearchResult.Error("Unable to reach image provider.")
            val candidates = parseCandidates(jsonText)
            if (candidates.isEmpty()) {
                VehicleImageSearchResult.Error("No suitable images found for \"${queryParts.joinToString(" ")}\".")
            } else {
                VehicleImageSearchResult.Success(candidates)
            }
        } catch (_: Exception) {
            VehicleImageSearchResult.Error(
                "Image search unavailable offline or provider unreachable. You can use the generic illustration or upload a photo."
            )
        }
    }

    override suspend fun downloadImageBytes(url: String): ByteArray? = withContext(Dispatchers.IO) {
        if (!url.startsWith("https://")) return@withContext null
        runCatching {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", "GarageLogAndroid/${BuildConfig.VERSION_NAME}")
            }
            try {
                if (conn.responseCode !in 200..299) return@withContext null
                conn.inputStream.use { input -> readBounded(input, MAX_IMAGE_BYTES) }
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    internal fun parseCandidates(jsonText: String): List<VehicleImageCandidate> {
        val root = JSONObject(jsonText)
        val pages = root.optJSONObject("query")?.optJSONObject("pages") ?: return emptyList()
        val results = mutableListOf<VehicleImageCandidate>()
        val keys = pages.keys()
        while (keys.hasNext()) {
            val page = pages.optJSONObject(keys.next()) ?: continue
            val rawTitle = page.optString("title", "")
            val imageInfoArray = page.optJSONArray("imageinfo") ?: continue
            val info = imageInfoArray.optJSONObject(0) ?: continue
            val mime = info.optString("mime", "").lowercase()
            if (mime !in ALLOWED_MIMES) continue

            val thumbUrl = info.optString("thumburl", "").ifBlank { info.optString("url", "") }
            if (!thumbUrl.startsWith("https://")) continue

            val meta = info.optJSONObject("extmetadata")
            val artist = cleanHtml(meta?.optJSONObject("Artist")?.optString("value", "") ?: "")
                .ifBlank { "Wikimedia Commons contributor" }
            val license = cleanHtml(meta?.optJSONObject("LicenseShortName")?.optString("value", "") ?: "")
                .ifBlank { "Open License" }

            results += VehicleImageCandidate(
                title = rawTitle.removePrefix("File:").substringBeforeLast('.'),
                thumbnailUrl = thumbUrl,
                mimeType = mime,
                attribution = "Photo: $artist ($license) via Wikimedia Commons"
            )
        }
        return results
    }

    private fun fetchText(requestUrl: String): String? {
        val conn = (URL(requestUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("User-Agent", "GarageLogAndroid/${BuildConfig.VERSION_NAME}")
        }
        return try {
            if (conn.responseCode !in 200..299) return null
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun readBounded(input: InputStream, maxBytes: Int): ByteArray? {
        val buffer = ByteArray(8192)
        val out = java.io.ByteArrayOutputStream()
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) return null
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun cleanHtml(raw: String): String {
        return raw.replace(Regex("<[^>]*>"), " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(80)
    }
}
