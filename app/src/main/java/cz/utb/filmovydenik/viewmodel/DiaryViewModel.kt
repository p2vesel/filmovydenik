package cz.utb.filmovydenik.viewmodel

import androidx.lifecycle.ViewModel
import cz.utb.filmovydenik.data.DiaryRepository
import cz.utb.filmovydenik.data.InMemoryDiaryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

class DiaryViewModel : ViewModel() {
    private val repository: DiaryRepository = InMemoryDiaryRepository()

    private val _entries = MutableStateFlow(repository.getEntries())
    val entries = _entries.asStateFlow()

    fun addEntry(movieTitle: String, watchedOn: LocalDate) {
        val trimmedTitle = movieTitle.trim()
        if (trimmedTitle.isEmpty()) return

        repository.addEntry(trimmedTitle, watchedOn)
        _entries.value = repository.getEntries()
    }
}
