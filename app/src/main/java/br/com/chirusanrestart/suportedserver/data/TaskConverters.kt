package br.com.chirusanrestart.suportedserver.data

import androidx.room.TypeConverter

class TaskConverters {
    @TypeConverter fun statusToString(value: TaskStatus): String = value.name
    @TypeConverter fun stringToStatus(value: String): TaskStatus = TaskStatus.valueOf(value)
    @TypeConverter fun kindToString(value: TaskKind): String = value.name
    @TypeConverter fun stringToKind(value: String): TaskKind = TaskKind.valueOf(value)
}
