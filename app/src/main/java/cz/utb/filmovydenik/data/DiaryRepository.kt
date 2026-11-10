package cz.utb.filmovydenik.data

import java.time.LocalDate

interface DiaryRepository {
    fun getEntries(): List<DiaryEntry>

    fun addEntry(movieTitle: String, watchedOn: LocalDate)
}

class InMemoryDiaryRepository : DiaryRepository {
    private val entries = mutableListOf<DiaryEntry>()

    override fun getEntries(): List<DiaryEntry> = entries.toList()

    override fun addEntry(movieTitle: String, watchedOn: LocalDate) {
        entries.add(DiaryEntry(title = movieTitle.trim(), watchedOn = watchedOn))
    }
}
