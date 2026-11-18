package cz.utb.filmovydenik.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import cz.utb.filmovydenik.data.DiaryRepository
import cz.utb.filmovydenik.data.location.CurrentLocationProvider

class DiaryViewModelFactory(
    private val repository: DiaryRepository,
    private val currentLocationProvider: CurrentLocationProvider
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DiaryViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return DiaryViewModel(repository, currentLocationProvider) as T
        }

        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
