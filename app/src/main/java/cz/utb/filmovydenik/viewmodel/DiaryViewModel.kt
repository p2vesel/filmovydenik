package cz.utb.filmovydenik.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.utb.filmovydenik.data.DiaryEntry
import cz.utb.filmovydenik.data.DiaryRepository
import cz.utb.filmovydenik.data.location.CurrentLocationProvider
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DiaryViewModel(
    private val repository: DiaryRepository,
    private val currentLocationProvider: CurrentLocationProvider
) : ViewModel() {
    private val _locationState = MutableStateFlow<LocationCaptureState>(LocationCaptureState.Idle)
    val locationState: StateFlow<LocationCaptureState> = _locationState.asStateFlow()

    private var locationJob: Job? = null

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

    fun addEntry(
        movieTitle: String,
        watchedOn: LocalDate,
        latitude: Double?,
        longitude: Double?
    ) {
        val trimmedTitle = movieTitle.trim()
        if (trimmedTitle.isEmpty()) return

        clearLocation()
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
}

sealed interface LocationCaptureState {
    data object Idle : LocationCaptureState
    data object Loading : LocationCaptureState
    data class Ready(val latitude: Double, val longitude: Double) : LocationCaptureState
    data object PermissionDenied : LocationCaptureState
    data object Unavailable : LocationCaptureState
    data object Error : LocationCaptureState
}
