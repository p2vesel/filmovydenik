package cz.utb.filmovydenik.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.utb.filmovydenik.data.DiaryEntry
import cz.utb.filmovydenik.data.DiaryRepository
import cz.utb.filmovydenik.data.location.CurrentLocationProvider
import cz.utb.filmovydenik.data.remote.TmdbMovieDetails
import cz.utb.filmovydenik.data.remote.TmdbMovie
import cz.utb.filmovydenik.data.remote.TmdbMovieRepository
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DiaryViewModel(
    private val repository: DiaryRepository,
    private val currentLocationProvider: CurrentLocationProvider,
    private val tmdbMovieRepository: TmdbMovieRepository
) : ViewModel() {
    private val _locationState = MutableStateFlow<LocationCaptureState>(LocationCaptureState.Idle)
    val locationState: StateFlow<LocationCaptureState> = _locationState.asStateFlow()

    private var locationJob: Job? = null
    private val _tmdbSearchState = MutableStateFlow<TmdbSearchState>(TmdbSearchState.Idle)
    val tmdbSearchState: StateFlow<TmdbSearchState> = _tmdbSearchState.asStateFlow()

    private var tmdbSearchJob: Job? = null
    private val _tmdbMovieDetailsState =
        MutableStateFlow<TmdbMovieDetailsState>(TmdbMovieDetailsState.Idle)
    val tmdbMovieDetailsState: StateFlow<TmdbMovieDetailsState> =
        _tmdbMovieDetailsState.asStateFlow()

    private var tmdbMovieDetailsJob: Job? = null

    val entries: StateFlow<List<DiaryEntry>> = repository.observeEntries().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    fun requestCurrentLocation() {
        locationJob?.cancel()
        _locationState.value = LocationCaptureState.Loading

        locationJob = viewModelScope.launch {
            _locationState.value = try {
                currentLocationProvider.getCurrentLocation()?.let { location ->
                    LocationCaptureState.Ready(
                        latitude = location.latitude,
                        longitude = location.longitude
                    )
                } ?: LocationCaptureState.Unavailable
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                LocationCaptureState.Error
            }
        }
    }

    fun locationPermissionDenied() {
        _locationState.value = LocationCaptureState.PermissionDenied
    }

    fun clearLocation() {
        locationJob?.cancel()
        locationJob = null
        _locationState.value = LocationCaptureState.Idle
    }

    fun searchTmdbMovies(query: String) {
        val searchQuery = query.trim()
        if (searchQuery.isEmpty()) {
            clearTmdbSearch()
            return
        }
        if (!tmdbMovieRepository.isConfigured) {
            _tmdbSearchState.value = TmdbSearchState.MissingToken
            return
        }

        tmdbSearchJob?.cancel()
        _tmdbSearchState.value = TmdbSearchState.Loading
        tmdbSearchJob = viewModelScope.launch {
            _tmdbSearchState.value = try {
                val result = tmdbMovieRepository.searchMovies(searchQuery, page = 1)
                if (result.movies.isEmpty()) {
                    TmdbSearchState.Empty
                } else {
                    TmdbSearchState.Results(
                        query = searchQuery,
                        movies = result.movies,
                        currentPage = result.page,
                        totalPages = result.totalPages
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                TmdbSearchState.Failure
            }
        }
    }

    fun loadMoreTmdbMovies() {
        val currentResults = _tmdbSearchState.value as? TmdbSearchState.Results ?: return
        if (
            currentResults.isLoadingMore ||
            currentResults.currentPage >= currentResults.totalPages
        ) {
            return
        }

        val nextPage = currentResults.currentPage + 1
        tmdbSearchJob?.cancel()
        _tmdbSearchState.value = currentResults.copy(
            isLoadingMore = true,
            loadMoreFailed = false
        )
        tmdbSearchJob = viewModelScope.launch {
            try {
                val result = tmdbMovieRepository.searchMovies(currentResults.query, nextPage)
                val latestResults = _tmdbSearchState.value as? TmdbSearchState.Results
                if (latestResults != null && latestResults.query == currentResults.query) {
                    _tmdbSearchState.value = latestResults.copy(
                        movies = (latestResults.movies + result.movies).distinctBy { it.id },
                        currentPage = result.page,
                        totalPages = result.totalPages,
                        isLoadingMore = false
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                val latestResults = _tmdbSearchState.value as? TmdbSearchState.Results
                if (latestResults != null && latestResults.query == currentResults.query) {
                    _tmdbSearchState.value = latestResults.copy(
                        isLoadingMore = false,
                        loadMoreFailed = true
                    )
                }
            }
        }
    }

    fun clearTmdbSearch() {
        tmdbSearchJob?.cancel()
        tmdbSearchJob = null
        _tmdbSearchState.value = TmdbSearchState.Idle
    }

    fun loadTmdbMovieDetails(movieId: Int) {
        tmdbMovieDetailsJob?.cancel()
        if (!tmdbMovieRepository.isConfigured) {
            _tmdbMovieDetailsState.value = TmdbMovieDetailsState.MissingToken
            return
        }

        _tmdbMovieDetailsState.value = TmdbMovieDetailsState.Loading
        tmdbMovieDetailsJob = viewModelScope.launch {
            _tmdbMovieDetailsState.value = try {
                TmdbMovieDetailsState.Loaded(
                    tmdbMovieRepository.getMovieDetails(movieId)
                )
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                TmdbMovieDetailsState.Failure
            }
        }
    }

    fun clearTmdbMovieDetails() {
        tmdbMovieDetailsJob?.cancel()
        tmdbMovieDetailsJob = null
        _tmdbMovieDetailsState.value = TmdbMovieDetailsState.Idle
    }

    fun addEntry(
        movieTitle: String,
        watchedOn: LocalDate,
        latitude: Double?,
        longitude: Double?
    ) {
        val trimmedTitle = movieTitle.trim()
        if (trimmedTitle.isEmpty()) return

        clearLocation()
        clearTmdbSearch()
        viewModelScope.launch {
            repository.addEntry(
                DiaryEntry(
                    title = trimmedTitle,
                    watchedOn = watchedOn,
                    latitude = latitude,
                    longitude = longitude
                )
            )
        }
    }

    fun updateEntry(entry: DiaryEntry) {
        val trimmedTitle = entry.title.trim()
        if (trimmedTitle.isEmpty()) return

        viewModelScope.launch {
            repository.updateEntry(entry.copy(title = trimmedTitle))
        }
    }

    fun deleteEntry(entryId: String) {
        viewModelScope.launch {
            repository.deleteEntry(entryId)
        }
    }
}

sealed interface LocationCaptureState {
    data object Idle : LocationCaptureState
    data object Loading : LocationCaptureState
    data class Ready(val latitude: Double, val longitude: Double) : LocationCaptureState
    data object PermissionDenied : LocationCaptureState
    data object Unavailable : LocationCaptureState
    data object Error : LocationCaptureState
}

sealed interface TmdbSearchState {
    data object Idle : TmdbSearchState
    data object Loading : TmdbSearchState
    data class Results(
        val query: String,
        val movies: List<TmdbMovie>,
        val currentPage: Int,
        val totalPages: Int,
        val isLoadingMore: Boolean = false,
        val loadMoreFailed: Boolean = false
    ) : TmdbSearchState
    data object Empty : TmdbSearchState
    data object MissingToken : TmdbSearchState
    data object Failure : TmdbSearchState
}

sealed interface TmdbMovieDetailsState {
    data object Idle : TmdbMovieDetailsState
    data object Loading : TmdbMovieDetailsState
    data class Loaded(val movie: TmdbMovieDetails) : TmdbMovieDetailsState
    data object MissingToken : TmdbMovieDetailsState
    data object Failure : TmdbMovieDetailsState
}
