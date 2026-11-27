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

    suspend fun searchMovies(query: String, page: Int): TmdbMovieSearchPage =
        withContext(Dispatchers.IO) {
            check(isConfigured) { "TMDB access token is missing" }

            val encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
            val url = URL(
                "https://api.themoviedb.org/3/search/movie?query=$encodedQuery" +
                    "&language=cs-CZ&page=$page"
            )
            val response = requestJson(url)
            val results = response.optJSONArray("results")
                ?: return@withContext TmdbMovieSearchPage(
                    movies = emptyList(),
                    page = response.optInt("page", page),
                    totalPages = response.optInt("total_pages", 1)
                )

            val movies = buildList {
                for (index in 0 until results.length()) {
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

            TmdbMovieSearchPage(
                movies = movies,
                page = response.optInt("page", page),
                totalPages = response.optInt("total_pages", page)
            )
        }

    suspend fun getMovieDetails(movieId: Int): TmdbMovieDetails = withContext(Dispatchers.IO) {
        check(isConfigured) { "TMDB access token is missing" }

        val appendedEndpoints = URLEncoder.encode("credits,images", StandardCharsets.UTF_8.name())
        val url = URL(
            "https://api.themoviedb.org/3/movie/$movieId?language=cs-CZ" +
                "&append_to_response=$appendedEndpoints"
        )
        val movie = requestJson(url)
        val title = movie.optString("title").takeIf { it.isNotBlank() }
            ?: throw IOException("TMDB movie details did not contain a title")
        val credits = movie.optJSONObject("credits")
        val castArray = credits?.optJSONArray("cast")
        val cast = buildList {
            for (index in 0 until (castArray?.length() ?: 0).coerceAtMost(10)) {
                val member = castArray?.optJSONObject(index) ?: continue
                val name = member.optString("name").takeIf { it.isNotBlank() } ?: continue
                val id = member.optInt("id")
                if (id == 0) continue

                add(
                    TmdbCastMember(
                        id = id,
                        name = name,
                        character = member.optString("character")
                            .takeIf { it.isNotBlank() },
                        profilePath = member.optString("profile_path")
                            .takeIf { it.isNotBlank() && it != "null" }
                    )
                )
            }
        }

        TmdbMovieDetails(
            id = movieId,
            title = title,
            releaseYear = movie.optString("release_date")
                .takeIf { it.isNotBlank() }
                ?.take(4),
            overview = movie.optString("overview").takeIf { it.isNotBlank() },
            voteAverage = movie.optDouble("vote_average").takeIf { it > 0.0 },
            voteCount = movie.optInt("vote_count"),
            posterPath = movie.optString("poster_path")
                .takeIf { it.isNotBlank() && it != "null" },
            backdropPath = movie.optString("backdrop_path")
                .takeIf { it.isNotBlank() && it != "null" },
            cast = cast,
            posterPaths = movie.imagePaths("posters"),
            backdropPaths = movie.imagePaths("backdrops")
        )
    }

    private fun requestJson(url: URL): JSONObject {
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
            return JSONObject(response)
        } finally {
            connection.disconnect()
        }
    }
}

private fun JSONObject.imagePaths(imageType: String): List<String> {
    val imageArray = optJSONObject("images")?.optJSONArray(imageType) ?: return emptyList()

    return buildList {
        for (index in 0 until imageArray.length().coerceAtMost(10)) {
            val path = imageArray.optJSONObject(index)
                ?.optString("file_path")
                ?.takeIf { it.isNotBlank() && it != "null" }
                ?: continue
            add(path)
        }
    }
}
