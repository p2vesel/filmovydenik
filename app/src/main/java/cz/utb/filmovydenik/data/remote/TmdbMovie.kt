package cz.utb.filmovydenik.data.remote

data class TmdbMovie(
    val id: Int,
    val title: String,
    val releaseYear: String?
)

data class TmdbMovieSearchPage(
    val movies: List<TmdbMovie>,
    val page: Int,
    val totalPages: Int
)
