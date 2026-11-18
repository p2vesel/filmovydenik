package cz.utb.filmovydenik.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

class TmdbMovieRepository(
    private val accessToken: String
) {
    val isConfigured: Boolean
        get() = accessToken.isNotBlank()

    suspend fun searchMovies(query: String): List<TmdbMovie> = withContext(Dispatchers.IO) {
        check(isConfigured) { "TMDB access token is missing" }

        val encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
        val url = URL(
            "https://api.themoviedb.org/3/search/movie?query=$encodedQuery&language=cs-CZ"
        )
        val connection = url.openConnection() as HttpURLConnection

        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 15_000
            connection.readTimeout = 15_000
            connection.setRequestProperty("Authorization", "Bearer $accessToken")
            connection.setRequestProperty("Accept", "application/json")

            if (connection.responseCode !in 200..299) {
                throw IOException("TMDB request failed with HTTP ${connection.responseCode}")
            }

            val response = connection.inputStream.bufferedReader().use { it.readText() }
            val results = JSONObject(response).optJSONArray("results") ?: return@withContext emptyList()

            buildList {
                for (index in 0 until results.length().coerceAtMost(5)) {
                    val movie = results.optJSONObject(index) ?: continue
                    val title = movie.optString("title").takeIf { it.isNotBlank() } ?: continue
                    val id = movie.optInt("id")
                    if (id == 0) continue

                    val releaseYear = movie.optString("release_date")
                        .takeIf { it.isNotBlank() }
                        ?.take(4)

                    add(
                        TmdbMovie(
                            id = id,
                            title = title,
                            releaseYear = releaseYear
                        )
                    )
                }
            }
        } finally {
            connection.disconnect()
        }
    }
}
