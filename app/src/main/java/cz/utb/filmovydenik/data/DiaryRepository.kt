package cz.utb.filmovydenik.data

interface DiaryRepository {
    fun getEntries(): List<DiaryEntry>

    fun addEntry(movieTitle: String)
}

class InMemoryDiaryRepository : DiaryRepository {
    private val entries = mutableListOf<DiaryEntry>()

    override fun getEntries(): List<DiaryEntry> = entries.toList()

    override fun addEntry(movieTitle: String) {
        entries.add(DiaryEntry(title = movieTitle.trim()))
    }
}
