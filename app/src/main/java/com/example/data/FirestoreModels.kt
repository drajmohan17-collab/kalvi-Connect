package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class UserRole(val tamil: String, val english: String) {
    TEACHER("ஆசிரியர்", "Teacher"),
    BEO_1("BEO-1 (பள்ளிகள் 1–50)", "BEO-1 (Schools 1–50)"),
    BEO_2("BEO-2 (பள்ளிகள் 51–100)", "BEO-2 (Schools 51–100)"),
    MAIN_ADMIN("முதன்மை நிர்வாகி (Main Admin)", "Main Admin");

    val isAdmin: Boolean
        get() = this == MAIN_ADMIN || this == BEO_1 || this == BEO_2

    val isMainAdmin: Boolean
        get() = this == MAIN_ADMIN

    val assignedZone: BeoZone
        get() = when (this) {
            MAIN_ADMIN -> BeoZone.ALL
            BEO_1 -> BeoZone.BEO_1
            BEO_2 -> BeoZone.BEO_2
            TEACHER -> BeoZone.BEO_1
        }

    companion object {
        fun fromRaw(raw: String): UserRole =
            entries.firstOrNull { it.name == raw } ?: TEACHER
    }
}

enum class BeoZone(val tamil: String, val english: String, val shortLabel: String) {
    ALL("அனைத்து 100 பள்ளிகள்", "All 100 Schools", "ALL 100"),
    BEO_1("BEO-1 (பள்ளிகள் 1–50)", "BEO-1 (Schools 1–50)", "BEO-1"),
    BEO_2("BEO-2 (பள்ளிகள் 51–100)", "BEO-2 (Schools 51–100)", "BEO-2");

    companion object {
        fun fromRaw(raw: String): BeoZone =
            entries.firstOrNull { it.name == raw } ?: ALL
    }
}

enum class ApprovalStatus(val tamil: String, val english: String) {
    PENDING("ஒப்புதல் நிலுவையில்", "Pending Approval"),
    APPROVED("ஒப்புதல் அளிக்கப்பட்டது", "Approved"),
    REJECTED("நிராகரிக்கப்பட்டது", "Rejected");

    companion object {
        fun fromRaw(raw: String): ApprovalStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class CircularCategory(val tamil: String, val english: String) {
    GENERAL("பொது", "General"),
    URGENT("அவசரம்", "Urgent"),
    ACADEMIC("கல்வி", "Academic"),
    EXAM("தேர்வு", "Exam"),
    SCHEME("திட்டம்", "Scheme");

    companion object {
        fun fromRaw(raw: String): CircularCategory =
            entries.firstOrNull { it.name == raw } ?: GENERAL
    }
}

enum class PriorityLevel(val tamil: String, val english: String) {
    NORMAL("சாதாரணம்", "Normal"),
    HIGH("முக்கியம்", "High"),
    URGENT("அவசரம்", "Urgent");

    companion object {
        fun fromRaw(raw: String): PriorityLevel =
            entries.firstOrNull { it.name == raw } ?: NORMAL
    }
}

enum class TaskCategory(val tamil: String, val english: String) {
    ATTENDANCE("வருகைப்பதிவு", "Attendance"),
    MIDDAY_MEAL("சத்துணவு", "Mid-Day Meal"),
    INFRASTRUCTURE("உள்கட்டமைப்பு", "Infrastructure"),
    ACADEMIC("கல்வி அறிக்கை", "Academic"),
    EMIS("EMIS தரவு", "EMIS Data"),
    SCHEME("அரசு திட்டம்", "Govt Scheme");

    companion object {
        fun fromRaw(raw: String): TaskCategory =
            entries.firstOrNull { it.name == raw } ?: ATTENDANCE
    }
}

enum class SubmissionStatus(val tamil: String, val english: String) {
    SUBMITTED("சமர்ப்பிக்கப்பட்டது", "Submitted"),
    VERIFIED("சரிபார்க்கப்பட்டது", "Verified"),
    NEEDS_REVISION("திருத்தம் தேவை", "Needs Revision");

    companion object {
        fun fromRaw(raw: String): SubmissionStatus =
            entries.firstOrNull { it.name == raw } ?: SUBMITTED
    }
}

enum class MeetingType(val tamil: String, val english: String) {
    MEETING("கூட்டம்", "Meeting"),
    TRAINING("பயிற்சி", "Training"),
    REVIEW("ஆய்வுக் கூட்டம்", "Review");

    companion object {
        fun fromRaw(raw: String): MeetingType =
            entries.firstOrNull { it.name == raw } ?: MEETING
    }
}

enum class GrievanceCategory(val tamil: String, val english: String) {
    SALARY_SERVICE("ஊதியம் / பணி", "Salary & Service"),
    INFRASTRUCTURE("பள்ளி வசதி", "Infrastructure"),
    LEAVE_TRANSFER("விடுப்பு / மாறுதல்", "Leave & Transfer"),
    ACADEMIC_SUPPORT("கல்வி உதவி", "Academic Support"),
    TECHNICAL("தொழில்நுட்பம்", "Technical / EMIS"),
    OTHER("மற்றவை", "Other");

    companion object {
        fun fromRaw(raw: String): GrievanceCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class GrievanceStatus(val tamil: String, val english: String) {
    OPEN("திறந்துள்ளது", "Open"),
    IN_PROGRESS("நடவடிக்கையில்", "In Progress"),
    RESOLVED("தீர்க்கப்பட்டது", "Resolved");

    companion object {
        fun fromRaw(raw: String): GrievanceStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class AdminRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val role: String = "BEO_1",
    val beoZone: String = "BEO_1",
    val grantedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BlockZoneConfig(
    @DocumentId val id: String = "",
    val beo1Name: String = "BEO-1 Officer (Schools 1–50)",
    val beo1Email: String = "",
    val beo1ZoneLabel: String = "BEO-1 (பள்ளிகள் 1–50)",
    val beo2Name: String = "BEO-2 Officer (Schools 51–100)",
    val beo2Email: String = "",
    val beo2ZoneLabel: String = "BEO-2 (பள்ளிகள் 51–100)",
    val visibility: String = "BLOCK_PUBLIC",
    val ownerId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun emailForZone(zone: String): String = when (zone) {
        "BEO_1" -> beo1Email.trim().lowercase()
        "BEO_2" -> beo2Email.trim().lowercase()
        else -> ""
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val role: String = "TEACHER",
    val requestedRole: String = "TEACHER",
    val approvalStatus: String = "PENDING",
    val beoZone: String = "BEO_1",
    val assignedBeoEmail: String = "",
    val permanentSchoolNo: String = "",
    val schoolCode: String = "",
    val schoolName: String = "",
    val udiseCode: String = "",
    val clusterName: String = "",
    val designation: String = "",
    val photoUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPrivateInfo(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val phone: String = "",
    val emisId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class School(
    @DocumentId val id: String = "",
    val schoolCode: String = "",
    val permanentSchoolNo: String = "",
    val udiseCode: String = "",
    val schoolName: String = "",
    val schoolNameTa: String = "",
    val clusterName: String = "",
    val beoZone: String = "BEO_1",
    val assignedBeoEmail: String = "",
    val schoolType: String = "PUPS",
    val headmasterName: String = "",
    val visibility: String = "BLOCK_PUBLIC",
    val ownerId: String = "",
    val studentCount: Long = 0L,
    val teacherCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Circular(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val beoZone: String = "ALL",
    val referenceNo: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "GENERAL",
    val priority: String = "NORMAL",
    val audience: String = "ALL_SCHOOLS",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CircularAck(
    @DocumentId val id: String = "",
    val circularId: String = "",
    val userId: String = "",
    val beoZone: String = "BEO_1",
    val assignedBeoEmail: String = "",
    val schoolCode: String = "",
    val schoolName: String = "",
    val teacherName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TaskAssignment(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val beoZone: String = "ALL",
    val title: String = "",
    val description: String = "",
    val category: String = "ATTENDANCE",
    val dueDate: String = "",
    val metricLabel: String = "",
    val secondaryMetricLabel: String = "",
    val audience: String = "ALL_SCHOOLS",
    val status: String = "OPEN",
    val targetSchoolCount: Long = 100L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TaskSubmission(
    @DocumentId val id: String = "",
    val taskId: String = "",
    val taskTitle: String = "",
    val beoZone: String = "BEO_1",
    val assignedBeoEmail: String = "",
    val schoolCode: String = "",
    val schoolName: String = "",
    val udiseCode: String = "",
    val clusterName: String = "",
    val userId: String = "",
    val teacherName: String = "",
    val reportSummary: String = "",
    val metricLabel: String = "",
    val metricValue: Long = 0L,
    val secondaryMetricLabel: String = "",
    val secondaryMetricValue: Long = 0L,
    val status: String = "SUBMITTED",
    val beoRemarks: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Meeting(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val beoZone: String = "ALL",
    val title: String = "",
    val agenda: String = "",
    val meetingType: String = "MEETING",
    val dateText: String = "",
    val timeText: String = "",
    val venue: String = "",
    val audience: String = "ALL_SCHOOLS",
    val status: String = "SCHEDULED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MeetingRsvp(
    @DocumentId val id: String = "",
    val meetingId: String = "",
    val userId: String = "",
    val beoZone: String = "BEO_1",
    val assignedBeoEmail: String = "",
    val schoolCode: String = "",
    val schoolName: String = "",
    val teacherName: String = "",
    val attendanceStatus: String = "CONFIRMED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Grievance(
    @DocumentId val id: String = "",
    val userId: String = "",
    val beoZone: String = "BEO_1",
    val assignedBeoEmail: String = "",
    val teacherName: String = "",
    val schoolCode: String = "",
    val schoolName: String = "",
    val category: String = "OTHER",
    val subject: String = "",
    val description: String = "",
    val priority: String = "NORMAL",
    val status: String = "OPEN",
    val beoResponse: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val senderName: String = "",
    val targetAudience: String = "ALL_SCHOOLS",
    val beoZone: String = "ALL",
    val assignedBeoEmail: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = "CIRCULAR",
    val schoolName: String? = null,
    val referenceId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AudioMeetRoom(
    @DocumentId val id: String = "",
    val hostId: String = "",
    val hostName: String = "",
    val hostRole: String = "MAIN_ADMIN",
    val beoZone: String = "ALL",
    val title: String = "",
    val agenda: String = "",
    val roomCode: String = "",
    val joinUrl: String = "",
    val maxDurationMinutes: Long = 240L,
    val status: String = "LIVE",
    val allMuted: Boolean = false,
    val roomLocked: Boolean = false,
    val allowUnmute: Boolean = true,
    val audience: String = "ALL_SCHOOLS",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AudioMeetParticipant(
    @DocumentId val id: String = "",
    val meetId: String = "",
    val userId: String = "",
    val fullName: String = "",
    val schoolCode: String = "",
    val schoolName: String = "",
    val role: String = "TEACHER",
    val muted: Boolean = true,
    val handRaised: Boolean = false,
    val kicked: Boolean = false,
    val audience: String = "ALL_SCHOOLS",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
