package cz.utb.filmovydenik.data

import kotlinx.coroutines.flow.Flow

interface DiaryRepository {
    fun observeEntries(): Flow<List<DiaryEntry>>

    suspend fun addEntry(entry: DiaryEntry)

    suspend fun updateEntry(entry: DiaryEntry)

    suspend fun deleteEntry(id: String)
}
