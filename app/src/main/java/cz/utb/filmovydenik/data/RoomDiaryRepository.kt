package cz.utb.filmovydenik.data

import cz.utb.filmovydenik.data.local.DiaryEntryDao
import cz.utb.filmovydenik.data.local.DiaryEntryEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class RoomDiaryRepository(
    private val diaryEntryDao: DiaryEntryDao
) : DiaryRepository {
    override fun observeEntries(): Flow<List<DiaryEntry>> {
        return diaryEntryDao.observeEntries().map { entries ->
            entries.map { entry ->
                DiaryEntry(
                    id = entry.id,
                    title = entry.title,
                    watchedOn = LocalDate.parse(entry.watchedOn),
                    latitude = entry.latitude,
                    longitude = entry.longitude
                )
            }
        }
    }

    override suspend fun addEntry(entry: DiaryEntry) {
        diaryEntryDao.insert(
            DiaryEntryEntity(
                id = entry.id,
                title = entry.title,
                watchedOn = entry.watchedOn.toString(),
                latitude = entry.latitude,
                longitude = entry.longitude
            )
        )
    }

    override suspend fun updateEntry(entry: DiaryEntry) {
        diaryEntryDao.update(
            DiaryEntryEntity(
                id = entry.id,
                title = entry.title,
                watchedOn = entry.watchedOn.toString(),
                latitude = entry.latitude,
                longitude = entry.longitude
            )
        )
    }

    override suspend fun deleteEntry(id: String) {
        diaryEntryDao.deleteById(id)
    }
}
