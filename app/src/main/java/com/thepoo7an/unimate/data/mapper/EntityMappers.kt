package com.thepoo7an.unimate.data.mapper

import com.thepoo7an.unimate.data.local.entity.AssessmentEntity
import com.thepoo7an.unimate.data.local.entity.AttendanceEntity
import com.thepoo7an.unimate.data.local.entity.ClassSessionEntity
import com.thepoo7an.unimate.data.local.entity.CourseEntity
import com.thepoo7an.unimate.data.local.entity.SemesterEntity
import com.thepoo7an.unimate.data.local.entity.StudyNoteEntity
import com.thepoo7an.unimate.data.local.entity.TaskEntity
import com.thepoo7an.unimate.domain.model.Assessment
import com.thepoo7an.unimate.domain.model.AttendanceRecord
import com.thepoo7an.unimate.domain.model.ClassSession
import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.Semester
import com.thepoo7an.unimate.domain.model.StudyNote
import com.thepoo7an.unimate.domain.model.StudyTask

fun SemesterEntity.toDomain(): Semester = Semester(
    id = id,
    title = title,
    startDate = startDate,
    endDate = endDate,
    isActive = isActive,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncStatus = syncStatus
)

fun Semester.toEntity(): SemesterEntity = SemesterEntity(
    id = id,
    title = title,
    startDate = startDate,
    endDate = endDate,
    isActive = isActive,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncStatus = syncStatus
)

fun CourseEntity.toDomain(): Course = Course(
    id = id,
    semesterId = semesterId,
    code = code,
    name = name,
    units = units,
    type = type,
    instructor = instructor,
    status = status,
    finalGrade = finalGrade,
    countInGpa = countInGpa,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncStatus = syncStatus
)

fun Course.toEntity(): CourseEntity = CourseEntity(
    id = id,
    semesterId = semesterId,
    code = code,
    name = name,
    units = units,
    type = type,
    instructor = instructor,
    status = status,
    finalGrade = finalGrade,
    countInGpa = countInGpa,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncStatus = syncStatus
)

fun ClassSessionEntity.toDomain(): ClassSession = ClassSession(
    id = id,
    courseId = courseId,
    dayOfWeek = dayOfWeek,
    startTime = startTime,
    endTime = endTime,
    location = location,
    weekType = weekType,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncStatus = syncStatus
)

fun ClassSession.toEntity(): ClassSessionEntity = ClassSessionEntity(
    id = id,
    courseId = courseId,
    dayOfWeek = dayOfWeek,
    startTime = startTime,
    endTime = endTime,
    location = location,
    weekType = weekType,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncStatus = syncStatus
)

fun AssessmentEntity.toDomain(): Assessment = Assessment(
    id = id,
    courseId = courseId,
    type = type,
    title = title,
    date = date,
    startTime = startTime,
    location = location,
    seatNumber = seatNumber,
    score = score,
    maxScore = maxScore,
    weight = weight,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncStatus = syncStatus
)

fun Assessment.toEntity(): AssessmentEntity = AssessmentEntity(
    id = id,
    courseId = courseId,
    type = type,
    title = title,
    date = date,
    startTime = startTime,
    location = location,
    seatNumber = seatNumber,
    score = score,
    maxScore = maxScore,
    weight = weight,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncStatus = syncStatus
)

fun AttendanceEntity.toDomain(): AttendanceRecord = AttendanceRecord(
    id = id,
    courseId = courseId,
    date = date,
    status = status,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncStatus = syncStatus
)

fun AttendanceRecord.toEntity(): AttendanceEntity = AttendanceEntity(
    id = id,
    courseId = courseId,
    date = date,
    status = status,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncStatus = syncStatus
)

fun TaskEntity.toDomain(): StudyTask = StudyTask(
    id = id,
    courseId = courseId,
    title = title,
    notes = notes,
    deadline = deadline,
    isDone = isDone,
    reminderMinutesBefore = reminderMinutesBefore,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncStatus = syncStatus
)

fun StudyTask.toEntity(): TaskEntity = TaskEntity(
    id = id,
    courseId = courseId,
    title = title,
    notes = notes,
    deadline = deadline,
    isDone = isDone,
    reminderMinutesBefore = reminderMinutesBefore,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncStatus = syncStatus
)

fun StudyNoteEntity.toDomain(): StudyNote = StudyNote(
    id = id,
    courseId = courseId,
    title = title,
    content = content,
    fileUri = fileUri,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncStatus = syncStatus
)

fun StudyNote.toEntity(): StudyNoteEntity = StudyNoteEntity(
    id = id,
    courseId = courseId,
    title = title,
    content = content,
    fileUri = fileUri,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncStatus = syncStatus
)
