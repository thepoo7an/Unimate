package com.thepoo7an.unimate.data.local

import androidx.room.TypeConverter
import com.thepoo7an.unimate.domain.model.AssessmentType
import com.thepoo7an.unimate.domain.model.AttendanceStatus
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.CourseType
import com.thepoo7an.unimate.domain.model.SyncStatus
import com.thepoo7an.unimate.domain.model.WeekType

class UniMateTypeConverters {

    @TypeConverter
    fun fromSyncStatus(value: SyncStatus): String = value.name

    @TypeConverter
    fun toSyncStatus(value: String): SyncStatus = SyncStatus.valueOf(value)

    @TypeConverter
    fun fromCourseType(value: CourseType): String = value.name

    @TypeConverter
    fun toCourseType(value: String): CourseType = CourseType.valueOf(value)

    @TypeConverter
    fun fromCourseStatus(value: CourseStatus): String = value.name

    @TypeConverter
    fun toCourseStatus(value: String): CourseStatus = CourseStatus.valueOf(value)

    @TypeConverter
    fun fromWeekType(value: WeekType): String = value.name

    @TypeConverter
    fun toWeekType(value: String): WeekType = WeekType.valueOf(value)

    @TypeConverter
    fun fromAssessmentType(value: AssessmentType): String = value.name

    @TypeConverter
    fun toAssessmentType(value: String): AssessmentType = AssessmentType.valueOf(value)

    @TypeConverter
    fun fromAttendanceStatus(value: AttendanceStatus): String = value.name

    @TypeConverter
    fun toAttendanceStatus(value: String): AttendanceStatus = AttendanceStatus.valueOf(value)
}
