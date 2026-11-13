package cz.utb.filmovydenik.data

import java.time.LocalDate
import java.util.UUID

data class DiaryEntry(
    val title: String,
    val watchedOn: LocalDate = LocalDate.now(),
    val id: String = UUID.randomUUID().toString(),
    val latitude: Double? = null,
    val longitude: Double? = null
)
