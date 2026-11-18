package cz.utb.filmovydenik.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import cz.utb.filmovydenik.data.DiaryRepository
import cz.utb.filmovydenik.data.location.CurrentLocationProvider
import cz.utb.filmovydenik.data.remote.TmdbMovieRepository

class DiaryViewModelFactory(
    private val repository: DiaryRepository,
    private val currentLocationProvider: CurrentLocationProvider,
    private val tmdbMovieRepository: TmdbMovieRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DiaryViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return DiaryViewModel(repository, currentLocationProvider, tmdbMovieRepository) as T
        }

        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
