package cz.utb.filmovydenik.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "diary_entries")
data class DiaryEntryEntity(
    @PrimaryKey val id: String,
    val title: String,
    val watchedOn: String,
    val latitude: Double? = null,
    val longitude: Double? = null
)
