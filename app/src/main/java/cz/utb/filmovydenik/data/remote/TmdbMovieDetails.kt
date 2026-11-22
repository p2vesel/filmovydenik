package cz.utb.filmovydenik.data.remote

data class TmdbMovieDetails(
    val id: Int,
    val title: String,
    val releaseYear: String?,
    val overview: String?,
    val voteAverage: Double?,
    val voteCount: Int,
    val posterPath: String?,
    val backdropPath: String?,
    val cast: List<TmdbCastMember>,
    val posterPaths: List<String>,
    val backdropPaths: List<String>
)

data class TmdbCastMember(
    val id: Int,
    val name: String,
    val character: String?,
    val profilePath: String?
)
