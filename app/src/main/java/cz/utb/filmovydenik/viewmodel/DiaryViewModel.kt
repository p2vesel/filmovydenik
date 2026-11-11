package cz.utb.filmovydenik.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.utb.filmovydenik.data.DiaryEntry
import cz.utb.filmovydenik.data.DiaryRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DiaryViewModel(
    private val repository: DiaryRepository
) : ViewModel() {
    val entries: StateFlow<List<DiaryEntry>> = repository.observeEntries().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    fun addEntry(movieTitle: String, watchedOn: LocalDate) {
        val trimmedTitle = movieTitle.trim()
        if (trimmedTitle.isEmpty()) return

        viewModelScope.launch {
            repository.addEntry(
                DiaryEntry(
                    title = trimmedTitle,
                    watchedOn = watchedOn
                )
            )
        }
    }
}
