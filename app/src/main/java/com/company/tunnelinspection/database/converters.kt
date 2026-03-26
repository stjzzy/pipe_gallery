package com.company.tunnelinspection.database

import androidx.room.TypeConverter
import java.util.Date
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class Converters {
    @TypeConverter
    fun fromTimestamp(value: Long?): Date? {
        return value?.let { Date(it) }
    }
    
    @TypeConverter
    fun dateToTimestamp(date: Date?): Long? {
        return date?.time
    }
    
    @TypeConverter
    fun fromSeverity(severity: Severity): String {
        return severity.name
    }
    
    @TypeConverter
    fun toSeverity(severity: String): Severity {
        return Severity.valueOf(severity)
    }
    
    @TypeConverter
    fun fromRecordStatus(status: RecordStatus): String {
        return status.name
    }
    
    @TypeConverter
    fun toRecordStatus(status: String): RecordStatus {
        return RecordStatus.valueOf(status)
    }
    
    @TypeConverter
    fun fromInspectionType(type: InspectionType): String {
        return type.name
    }
    
    @TypeConverter
    fun toInspectionType(type: String): InspectionType {
        return InspectionType.valueOf(type)
    }
    
    @TypeConverter
    fun fromPriority(priority: Priority): String {
        return priority.name
    }
    
    @TypeConverter
    fun toPriority(priority: String): Priority {
        return Priority.valueOf(priority)
    }
    
    @TypeConverter
    fun fromTaskStatus(status: TaskStatus): String {
        return status.name
    }
    
    @TypeConverter
    fun toTaskStatus(status: String): TaskStatus {
        return TaskStatus.valueOf(status)
    }
    
    @TypeConverter
    fun fromRole(role: Role): String {
        return role.name
    }
    
    @TypeConverter
    fun toRole(role: String): Role {
        return Role.valueOf(role)
    }
    
    @TypeConverter
    fun fromStringList(list: List<String>): String {
        return Gson().toJson(list)
    }
    
    @TypeConverter
    fun toStringList(value: String): List<String> {
        val listType = object : TypeToken<List<String>>() {}.type
        return Gson().fromJson(value, listType)
    }
}