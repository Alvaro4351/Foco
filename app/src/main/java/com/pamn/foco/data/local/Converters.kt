package com.pamn.foco.data.local

import androidx.room.TypeConverter
import com.pamn.foco.domain.model.Priority
import com.pamn.foco.domain.model.TaskStatus

/** Room guarda los enums como texto ("HIGH", "DONE") para que la tabla sea legible. */
class Converters {
    @TypeConverter
    fun priorityToString(value: Priority): String = value.name

    @TypeConverter
    fun stringToPriority(value: String): Priority =
        Priority.entries.firstOrNull { it.name == value } ?: Priority.MEDIUM

    @TypeConverter
    fun statusToString(value: TaskStatus): String = value.name

    @TypeConverter
    fun stringToStatus(value: String): TaskStatus =
        TaskStatus.entries.firstOrNull { it.name == value } ?: TaskStatus.PENDING
}
