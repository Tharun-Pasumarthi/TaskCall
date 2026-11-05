package com.taskcall.core.database

import androidx.room.TypeConverter
import com.taskcall.core.model.ChecklistItem
import com.taskcall.core.model.Priority
import com.taskcall.core.model.RecurrenceType
import com.taskcall.core.model.ReminderType
import com.taskcall.core.model.TaskStatus
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class Converters {

    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val timeFormatter = DateTimeFormatter.ISO_LOCAL_TIME

    @TypeConverter
    fun fromLocalDate(date: LocalDate?): String? = date?.format(dateFormatter)

    @TypeConverter
    fun toLocalDate(value: String?): LocalDate? = value?.let { LocalDate.parse(it, dateFormatter) }

    @TypeConverter
    fun fromLocalTime(time: LocalTime?): String? = time?.format(timeFormatter)

    @TypeConverter
    fun toLocalTime(value: String?): LocalTime? = value?.let { LocalTime.parse(it, timeFormatter) }

    @TypeConverter
    fun fromPriority(priority: Priority?): String? = priority?.name

    @TypeConverter
    fun toPriority(value: String?): Priority = value?.let { Priority.valueOf(it) } ?: Priority.MEDIUM

    @TypeConverter
    fun fromRecurrenceType(type: RecurrenceType?): String? = type?.name

    @TypeConverter
    fun toRecurrenceType(value: String?): RecurrenceType =
        value?.let { RecurrenceType.valueOf(it) } ?: RecurrenceType.NONE

    @TypeConverter
    fun fromReminderType(type: ReminderType?): String? = type?.name

    @TypeConverter
    fun toReminderType(value: String?): ReminderType =
        value?.let { ReminderType.valueOf(it) } ?: ReminderType.CALL_STYLE

    @TypeConverter
    fun fromTaskStatus(status: TaskStatus?): String? = status?.name

    @TypeConverter
    fun toTaskStatus(value: String?): TaskStatus =
        value?.let { TaskStatus.valueOf(it) } ?: TaskStatus.UPCOMING

    @TypeConverter
    fun fromChecklist(items: List<ChecklistItem>?): String {
        if (items.isNullOrEmpty()) return "[]"
        val array = JSONArray()
        for (item in items) {
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("text", item.text)
            obj.put("isDone", item.isDone)
            array.put(obj)
        }
        return array.toString()
    }

    @TypeConverter
    fun toChecklist(value: String?): List<ChecklistItem> {
        if (value.isNullOrBlank()) return emptyList()
        val list = mutableListOf<ChecklistItem>()
        return try {
            val array = JSONArray(value)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    ChecklistItem(
                        id = obj.optString("id", java.util.UUID.randomUUID().toString()),
                        text = obj.optString("text", ""),
                        isDone = obj.optBoolean("isDone", false)
                    )
                )
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    @TypeConverter
    fun fromIntList(list: List<Int>?): String {
        if (list.isNullOrEmpty()) return ""
        return list.joinToString(",")
    }

    @TypeConverter
    fun toIntList(value: String?): List<Int> {
        if (value.isNullOrBlank()) return emptyList()
        return try {
            value.split(",").mapNotNull { it.trim().toIntOrNull() }
        } catch (e: Exception) {
            emptyList()
        }
    }
}

