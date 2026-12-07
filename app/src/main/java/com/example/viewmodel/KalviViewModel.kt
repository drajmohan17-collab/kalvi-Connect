package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminAndAudioRepository
import com.example.data.AdminRecord
import com.example.data.AppLanguage
import com.example.data.ApprovalStatus
import com.example.data.AudioMeetParticipant
import com.example.data.AudioMeetRoom
import com.example.data.BeoZone
import com.example.data.BlockZoneConfig
import com.example.data.Circular
import com.example.data.CircularAck
import com.example.data.CircularCategory
import com.example.data.Grievance
import com.example.data.GrievanceCategory
import com.example.data.GrievanceStatus
import com.example.data.KalviRepository
import com.example.data.Meeting
import com.example.data.MeetingRsvp
import com.example.data.MeetingType
import com.example.data.NotificationItem
import com.example.data.PriorityLevel
import com.example.data.School
import com.example.data.SubmissionStatus
import com.example.data.TaskAssignment
import com.example.data.TaskCategory
import com.example.data.TaskSubmission
import com.example.data.UiState
import com.example.data.UserPrivateInfo
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.isBootstrappedBeo
import com.example.util.ExportedFileRecord
import com.example.util.PushNotificationHelper
import com.example.util.ReportExporter
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class KalviViewModel(
    private val repository: KalviRepository,
    private val adminAudioRepository: AdminAndAudioRepository,
    val currentUserId: String
) : ViewModel() {

    val isBootstrappedMainAdmin: Boolean = Firebase.auth.currentUser?.isBootstrappedBeo() == true

    // Main Admin can preview as MAIN_ADMIN, BEO_1 (Schools 1-50), BEO_2 (Schools 51-100), or TEACHER
    private val _adminPreviewRole = MutableStateFlow<UserRole?>(null)
    val adminPreviewRole: StateFlow<UserRole?> = _adminPreviewRole.asStateFlow()

    // Main Admin dashboard zone filter (ALL / BEO_1 / BEO_2)
    private val _selectedZoneFilter = MutableStateFlow(BeoZone.ALL)
    val selectedZoneFilter: StateFlow<BeoZone> = _selectedZoneFilter.asStateFlow()

    private val _language = MutableStateFlow(AppLanguage.TAMIL)
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isActionBusy = MutableStateFlow(false)
    val isActionBusy: StateFlow<Boolean> = _isActionBusy.asStateFlow()

    private val _selectedTaskId = MutableStateFlow<String?>(null)
    val selectedTaskId: StateFlow<String?> = _selectedTaskId.asStateFlow()

    private val _recentExports = MutableStateFlow<List<ExportedFileRecord>>(emptyList())
    val recentExports: StateFlow<List<ExportedFileRecord>> = _recentExports.asStateFlow()

    private val _seenNotificationIds = MutableStateFlow<Set<String>>(emptySet())
    private var initialNotificationsLoaded = false

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val adminRecordState: StateFlow<UiState<AdminRecord?>> =
        adminAudioRepository.observeOwnAdminRecord(currentUserId).toUiState("adminRecord")

    val blockZoneConfigState: StateFlow<UiState<BlockZoneConfig>> =
        adminAudioRepository.observeBlockZoneConfig().toUiState("blockZoneConfig")

    val userProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiState("profile")

    val userPrivateInfo: StateFlow<UiState<UserPrivateInfo?>> =
        repository.observeUserPrivateInfo(currentUserId).toUiState("privateInfo")

    // Actual authority role (ignoring preview)
    val actualRole: StateFlow<UserRole> = adminRecordState
        .map { state ->
            val rec = (state as? UiState.Success)?.data
            when {
                isBootstrappedMainAdmin -> UserRole.MAIN_ADMIN
                rec != null -> UserRole.fromRaw(rec.role)
                else -> UserRole.TEACHER
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = if (isBootstrappedMainAdmin) UserRole.MAIN_ADMIN else UserRole.TEACHER
        )

    // Effective UI role (respects Main Admin preview switcher)
    val effectiveRole: StateFlow<UserRole> = combine(actualRole, _adminPreviewRole) { actual, preview ->
        if (actual == UserRole.MAIN_ADMIN && preview != null) preview else actual
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = if (isBootstrappedMainAdmin) UserRole.MAIN_ADMIN else UserRole.TEACHER
    )

    val schoolsState: StateFlow<UiState<List<School>>> =
        repository.observeSchools().toUiState("schools")

    val managedUsersState: StateFlow<UiState<List<UserProfile>>> = actualRole
        .flatMapLatest { role -> adminAudioRepository.observeManagedUsers(role) }
        .toUiState("managedUsers")

    val circularsState: StateFlow<UiState<List<Circular>>> =
        repository.observeCirculars().toUiState("circulars")

    val circularAcksState: StateFlow<UiState<List<CircularAck>>> = actualRole
        .flatMapLatest { role -> repository.observeCircularAcks(role) }
        .toUiState("circularAcks")

    val tasksState: StateFlow<UiState<List<TaskAssignment>>> =
        repository.observeTasks().toUiState("tasks")

    val submissionsState: StateFlow<UiState<List<TaskSubmission>>> = actualRole
        .flatMapLatest { role -> repository.observeTaskSubmissions(role) }
        .toUiState("submissions")

    val meetingsState: StateFlow<UiState<List<Meeting>>> =
        repository.observeMeetings().toUiState("meetings")

    val meetingRsvpsState: StateFlow<UiState<List<MeetingRsvp>>> = actualRole
        .flatMapLatest { role -> repository.observeMeetingRsvps(role) }
        .toUiState("meetingRsvps")

    val grievancesState: StateFlow<UiState<List<Grievance>>> = actualRole
        .flatMapLatest { role -> repository.observeGrievances(role) }
        .toUiState("grievances")

    val notificationsState: StateFlow<UiState<List<NotificationItem>>> = actualRole
        .flatMapLatest { role -> repository.observeNotifications(role) }
        .toUiState("notifications")

    val audioMeetsState: StateFlow<UiState<List<AudioMeetRoom>>> =
        adminAudioRepository.observeAudioMeets().toUiState("audioMeets")

    val audioParticipantsState: StateFlow<UiState<List<AudioMeetParticipant>>> =
        adminAudioRepository.observeAudioParticipants().toUiState("audioParticipants")

    private val _unreadNotificationCount = MutableStateFlow(0)
    val unreadNotificationCount: StateFlow<Int> = _unreadNotificationCount.asStateFlow()

    fun toggleLanguage() {
        _language.value = if (_language.value == AppLanguage.TAMIL) AppLanguage.ENGLISH else AppLanguage.TAMIL
    }

    fun setAdminPreviewRole(role: UserRole?) {
        if (actualRole.value == UserRole.MAIN_ADMIN) {
            _adminPreviewRole.value = if (role == UserRole.MAIN_ADMIN) null else role
            _selectedZoneFilter.value = when (role) {
                UserRole.BEO_1 -> BeoZone.BEO_1
                UserRole.BEO_2 -> BeoZone.BEO_2
                else -> BeoZone.ALL
            }
        }
    }

    fun setSelectedZoneFilter(zone: BeoZone) {
        _selectedZoneFilter.value = zone
    }

    fun selectTask(taskId: String?) {
        _selectedTaskId.value = taskId
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun markNotificationsRead(items: List<NotificationItem>) {
        _seenNotificationIds.value = _seenNotificationIds.value + items.map { it.id }
        _unreadNotificationCount.value = 0
    }

    fun processIncomingNotifications(context: Context, items: List<NotificationItem>) {
        val ids = items.map { it.id }.toSet()
        if (!initialNotificationsLoaded) {
            initialNotificationsLoaded = true
            _seenNotificationIds.value = ids
            _unreadNotificationCount.value = 0
            return
        }
        val unseen = items.filter { it.id !in _seenNotificationIds.value && it.userId != currentUserId }
        if (unseen.isNotEmpty()) {
            _unreadNotificationCount.value = unseen.size
            unseen.take(3).forEach { notif ->
                PushNotificationHelper.showInstantNotification(
                    context = context,
                    notificationId = notif.id.hashCode(),
                    title = notif.title,
                    message = notif.message
                )
            }
        }
    }

    fun currentZoneConfig(): BlockZoneConfig =
        (blockZoneConfigState.value as? UiState.Success)?.data ?: BlockZoneConfig(id = "zones")

    fun activeWriteZone(): String = when (effectiveRole.value) {
        UserRole.MAIN_ADMIN -> _selectedZoneFilter.value.name
        UserRole.BEO_1 -> "BEO_1"
        UserRole.BEO_2 -> "BEO_2"
        UserRole.TEACHER -> currentResolvedProfile().beoZone.ifBlank { "BEO_1" }
    }

    fun currentResolvedProfile(): UserProfile {
        val loaded = (userProfile.value as? UiState.Success)?.data
        if (loaded != null) return loaded
        val user = Firebase.auth.currentUser
        val roleNow = actualRole.value
        val zoneNow = when (roleNow) {
            UserRole.MAIN_ADMIN -> "ALL"
            UserRole.BEO_1 -> "BEO_1"
            UserRole.BEO_2 -> "BEO_2"
            UserRole.TEACHER -> "BEO_1"
        }
        return UserProfile(
            id = currentUserId,
            userId = currentUserId,
            fullName = user?.displayName?.ifBlank { "Officer" } ?: "Officer",
            role = roleNow.name,
            requestedRole = if (roleNow == UserRole.MAIN_ADMIN) "BEO_1" else roleNow.name,
            approvalStatus = if (roleNow.isAdmin) "APPROVED" else "PENDING",
            beoZone = zoneNow,
            assignedBeoEmail = currentZoneConfig().emailForZone(zoneNow),
            permanentSchoolNo = if (roleNow == UserRole.MAIN_ADMIN) "MAIN-ADMIN" else "TN-B1-001",
            schoolCode = if (roleNow == UserRole.MAIN_ADMIN) "MAIN00" else "SCH001",
            schoolName = if (roleNow == UserRole.MAIN_ADMIN) "Main Admin Block Control" else "PUPS Anna Nagar (North)",
            udiseCode = "33010110001",
            clusterName = "North Cluster",
            designation = when (roleNow) {
                UserRole.MAIN_ADMIN -> "Main Administrator (100 Schools)"
                UserRole.BEO_1 -> "BEO-1 (Schools 1–50)"
                UserRole.BEO_2 -> "BEO-2 (Schools 51–100)"
                UserRole.TEACHER -> "Headmaster / Teacher"
            }
        )
    }

    // --- PROFILE & PERMANENT SCHOOL NUMBER REGISTRATION ---

    fun saveProfile(
        fullName: String,
        permanentSchoolNo: String,
        schoolCode: String,
        schoolName: String,
        udiseCode: String,
        clusterName: String,
        designation: String,
        phone: String,
        emisId: String,
        requestedRole: String = "TEACHER",
        beoZone: String = "BEO_1"
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val cfg = currentZoneConfig()
            val resolvedZone = if (actualRole.value == UserRole.MAIN_ADMIN) "ALL" else beoZone
            val assignedEmail = cfg.emailForZone(resolvedZone)
            val res = repository.saveUserProfile(
                fullName = fullName,
                permanentSchoolNo = permanentSchoolNo,
                schoolCode = schoolCode,
                schoolName = schoolName,
                udiseCode = udiseCode,
                clusterName = clusterName,
                designation = designation,
                phone = phone,
                emisId = emisId,
                requestedRole = requestedRole,
                beoZone = resolvedZone,
                assignedBeoEmail = assignedEmail
            )
            _isActionBusy.value = false
            _statusMessage.value = if (res.isSuccess) {
                if (_language.value == AppLanguage.TAMIL) {
                    "விவரங்கள் சேமிக்கப்பட்டு ஒப்புதலுக்கு அனுப்பப்பட்டது"
                } else {
                    "Profile saved and synced to cloud"
                }
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to save profile"
            }
        }
    }

    // --- MAIN ADMIN & 2-BEO MANAGEMENT ---

    fun saveBlockZoneConfig(
        beo1Name: String,
        beo1Email: String,
        beo1ZoneLabel: String,
        beo2Name: String,
        beo2Email: String,
        beo2ZoneLabel: String
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val schools = (schoolsState.value as? UiState.Success)?.data.orEmpty()
            val res = adminAudioRepository.saveBlockZoneConfig(
                beo1Name = beo1Name,
                beo1Email = beo1Email,
                beo1ZoneLabel = beo1ZoneLabel,
                beo2Name = beo2Name,
                beo2Email = beo2Email,
                beo2ZoneLabel = beo2ZoneLabel,
                existingSchools = schools
            )
            _isActionBusy.value = false
            _statusMessage.value = if (res.isSuccess) {
                if (_language.value == AppLanguage.TAMIL) {
                    "BEO-1 (1–50) & BEO-2 (51–100) ஒதுக்கீடுகள் சேமிக்கப்பட்டன"
                } else {
                    "BEO-1 (1–50) & BEO-2 (51–100) assignments saved"
                }
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to save zone config"
            }
        }
    }

    fun approveOrRejectUser(
        targetUser: UserProfile,
        newStatus: ApprovalStatus,
        assignRole: UserRole? = null
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = adminAudioRepository.approveOrRejectUser(
                targetUser = targetUser,
                newStatus = newStatus,
                assignRole = assignRole,
                approverRole = actualRole.value,
                zoneConfig = currentZoneConfig()
            )
            _isActionBusy.value = false
            _statusMessage.value = if (res.isSuccess) {
                if (_language.value == AppLanguage.TAMIL) {
                    "${targetUser.fullName}: ${newStatus.tamil}"
                } else {
                    "${targetUser.fullName}: ${newStatus.english}"
                }
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Approval update failed"
            }
        }
    }

    fun updateSchoolPermanentNo(school: School, newPermanentNo: String, newBeoZone: String) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = adminAudioRepository.updateSchoolPermanentNo(
                school = school,
                newPermanentNo = newPermanentNo,
                newBeoZone = newBeoZone,
                zoneConfig = currentZoneConfig()
            )
            _isActionBusy.value = false
            _statusMessage.value = if (res.isSuccess) {
                if (_language.value == AppLanguage.TAMIL) {
                    "${school.schoolCode} நிரந்தர எண் புதுப்பிக்கப்பட்டது: $newPermanentNo"
                } else {
                    "Updated permanent number for ${school.schoolCode}: $newPermanentNo"
                }
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to update school"
            }
        }
    }

    // --- 100 SCHOOLS SEED & ADD ---

    fun seed100Schools() {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = repository.initialize100Schools(currentZoneConfig())
            _isActionBusy.value = false
            _statusMessage.value = if (res.isSuccess) {
                if (_language.value == AppLanguage.TAMIL) {
                    "100 பள்ளிகள் (50 BEO-1 + 50 BEO-2) சேர்க்கப்பட்டன"
                } else {
                    "100 schools initialized (50 BEO-1 + 50 BEO-2)"
                }
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to initialize schools"
            }
        }
    }

    fun addSchool(
        schoolCode: String,
        permanentSchoolNo: String,
        udiseCode: String,
        schoolName: String,
        schoolNameTa: String,
        clusterName: String,
        beoZone: String,
        schoolType: String,
        headmasterName: String,
        studentCount: Long,
        teacherCount: Long
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = repository.addSchool(
                schoolCode, permanentSchoolNo, udiseCode, schoolName, schoolNameTa,
                clusterName, beoZone, currentZoneConfig(), schoolType, headmasterName,
                studentCount, teacherCount
            )
            _isActionBusy.value = false
            _statusMessage.value = if (res.isSuccess) {
                if (_language.value == AppLanguage.TAMIL) "புதிய பள்ளி சேர்க்கப்பட்டது" else "School added successfully"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to add school"
            }
        }
    }

    // --- CIRCULARS, TASKS, MEETINGS, GRIEVANCES ---

    fun publishCircular(
        referenceNo: String,
        title: String,
        body: String,
        category: CircularCategory,
        priority: PriorityLevel,
        targetZone: String = activeWriteZone()
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = repository.publishCircular(
                authorName = currentResolvedProfile().fullName,
                beoZone = targetZone,
                zoneConfig = currentZoneConfig(),
                referenceNo = referenceNo,
                title = title,
                body = body,
                category = category,
                priority = priority
            )
            _isActionBusy.value = false
            _statusMessage.value = if (res.isSuccess) {
                if (_language.value == AppLanguage.TAMIL) "சுற்றறிக்கை அனுப்பப்பட்டது ($targetZone)" else "Circular broadcast ($targetZone)"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to publish circular"
            }
        }
    }

    fun acknowledgeCircular(circularId: String) {
        viewModelScope.launch {
            val res = repository.acknowledgeCircular(circularId, currentResolvedProfile(), currentZoneConfig())
            _statusMessage.value = if (res.isSuccess) {
                if (_language.value == AppLanguage.TAMIL) "சுற்றறிக்கை படித்தமை உறுதிசெய்யப்பட்டது" else "Circular acknowledged"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to acknowledge"
            }
        }
    }

    fun createTask(
        title: String,
        description: String,
        category: TaskCategory,
        dueDate: String,
        metricLabel: String,
        secondaryMetricLabel: String,
        targetSchoolCount: Long,
        targetZone: String = activeWriteZone()
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = repository.createTask(
                authorName = currentResolvedProfile().fullName,
                beoZone = targetZone,
                zoneConfig = currentZoneConfig(),
                title = title,
                description = description,
                category = category,
                dueDate = dueDate,
                metricLabel = metricLabel,
                secondaryMetricLabel = secondaryMetricLabel,
                targetSchoolCount = targetSchoolCount
            )
            _isActionBusy.value = false
            res.onSuccess { newId -> _selectedTaskId.value = newId }
            _statusMessage.value = if (res.isSuccess) {
                if (_language.value == AppLanguage.TAMIL) "புதிய பணி ஒதுக்கப்பட்டது ($targetZone)" else "Task assigned ($targetZone)"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to create task"
            }
        }
    }

    fun toggleTaskStatus(task: TaskAssignment) {
        viewModelScope.launch {
            val next = if (task.status == "OPEN") "CLOSED" else "OPEN"
            val res = repository.toggleTaskStatus(task.id, next)
            _statusMessage.value = if (res.isSuccess) {
                if (_language.value == AppLanguage.TAMIL) "பணி நிலை புதுப்பிக்கப்பட்டது" else "Task status updated"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to update task"
            }
        }
    }

    fun submitReport(
        task: TaskAssignment,
        school: School?,
        reportSummary: String,
        metricValue: Long,
        secondaryMetricValue: Long
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val profile = currentResolvedProfile()
            val zone = school?.beoZone ?: profile.beoZone.ifBlank { "BEO_1" }
            val assignedEmail = school?.assignedBeoEmail?.ifBlank { currentZoneConfig().emailForZone(zone) }
                ?: profile.assignedBeoEmail.ifBlank { currentZoneConfig().emailForZone(zone) }
            val res = repository.submitTaskReport(
                task = task,
                schoolCode = school?.schoolCode ?: profile.schoolCode.ifBlank { "SCH001" },
                schoolName = school?.schoolName ?: profile.schoolName.ifBlank { "School" },
                udiseCode = school?.udiseCode ?: profile.udiseCode,
                clusterName = school?.clusterName ?: profile.clusterName,
                beoZone = zone,
                assignedBeoEmail = assignedEmail,
                teacherName = profile.fullName,
                reportSummary = reportSummary,
                metricValue = metricValue,
                secondaryMetricValue = secondaryMetricValue
            )
            _isActionBusy.value = false
            _statusMessage.value = if (res.isSuccess) {
                if (_language.value == AppLanguage.TAMIL) "அறிக்கை பதிவேற்றப்பட்டு BEO-க்கு அறிவிப்பு அனுப்பப்பட்டது" else "Report uploaded & BEO notified instantly"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to upload report"
            }
        }
    }

    fun reviewSubmission(submissionId: String, status: SubmissionStatus, remarks: String) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = repository.reviewSubmission(submissionId, status, remarks)
            _isActionBusy.value = false
            _statusMessage.value = if (res.isSuccess) {
                if (_language.value == AppLanguage.TAMIL) "அறிக்கை நிலை புதுப்பிக்கப்பட்டது" else "Submission review saved"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to review submission"
            }
        }
    }

    fun sendPendingReminder(task: TaskAssignment, pendingCount: Int) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = repository.sendBroadcastNotification(
                senderName = currentResolvedProfile().fullName,
                beoZone = task.beoZone.ifBlank { activeWriteZone() },
                zoneConfig = currentZoneConfig(),
                title = "Reminder: ${task.title}",
                message = "$pendingCount schools have not submitted yet. Please upload your report before ${task.dueDate}.",
                type = "REMINDER"
            )
            _isActionBusy.value = false
            _statusMessage.value = if (res.isSuccess) {
                if (_language.value == AppLanguage.TAMIL) "அனுப்பாத $pendingCount பள்ளிகளுக்கு நினைவூட்டல் அனுப்பப்பட்டது" else "Reminder sent to $pendingCount pending schools"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to send reminder"
            }
        }
    }

    fun scheduleMeeting(
        title: String,
        agenda: String,
        type: MeetingType,
        dateText: String,
        timeText: String,
        venue: String,
        targetZone: String = activeWriteZone()
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = repository.scheduleMeeting(
                authorName = currentResolvedProfile().fullName,
                beoZone = targetZone,
                zoneConfig = currentZoneConfig(),
                title = title,
                agenda = agenda,
                meetingType = type,
                dateText = dateText,
                timeText = timeText,
                venue = venue
            )
            _isActionBusy.value = false
            _statusMessage.value = if (res.isSuccess) {
                if (_language.value == AppLanguage.TAMIL) "கூட்டம் / பயிற்சி அறிவிக்கப்பட்டது" else "Meeting/Training scheduled & notified"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to schedule meeting"
            }
        }
    }

    fun confirmMeetingRsvp(meetingId: String) {
        viewModelScope.launch {
            val res = repository.confirmMeetingRsvp(meetingId, currentResolvedProfile(), currentZoneConfig())
            _statusMessage.value = if (res.isSuccess) {
                if (_language.value == AppLanguage.TAMIL) "பங்கேற்பு உறுதிசெய்யப்பட்டது" else "Attendance confirmed"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to confirm RSVP"
            }
        }
    }

    fun submitGrievance(
        category: GrievanceCategory,
        subject: String,
        description: String,
        priority: PriorityLevel
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = repository.submitGrievance(
                profile = currentResolvedProfile(),
                zoneConfig = currentZoneConfig(),
                category = category,
                subject = subject,
                description = description,
                priority = priority
            )
            _isActionBusy.value = false
            _statusMessage.value = if (res.isSuccess) {
                if (_language.value == AppLanguage.TAMIL) "குறைதீர்ப்பு மனு பதிவுசெய்யப்பட்டு BEO-க்கு தெரிவிக்கப்பட்டது" else "Grievance submitted & BEO notified"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to submit grievance"
            }
        }
    }

    fun respondToGrievance(grievanceId: String, status: GrievanceStatus, response: String) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = repository.respondToGrievance(grievanceId, status, response)
            _isActionBusy.value = false
            _statusMessage.value = if (res.isSuccess) {
                if (_language.value == AppLanguage.TAMIL) "குறைதீர்ப்பு பதில் சேமிக்கப்பட்டது" else "Grievance response saved"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to update grievance"
            }
        }
    }

    fun sendQuickBroadcast(title: String, message: String) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = repository.sendBroadcastNotification(
                senderName = currentResolvedProfile().fullName,
                beoZone = activeWriteZone(),
                zoneConfig = currentZoneConfig(),
                title = title,
                message = message,
                type = "REMINDER"
            )
            _isActionBusy.value = false
            _statusMessage.value = if (res.isSuccess) {
                if (_language.value == AppLanguage.TAMIL) "அவசர அறிவிப்பு அனுப்பப்பட்டது" else "Broadcast notification sent"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to send broadcast"
            }
        }
    }

    // --- FREE 4-HOUR AUDIO MEET WITH ADMIN CONTROLS ---

    fun createAudioMeet(
        title: String,
        agenda: String,
        beoZone: String,
        maxDurationMinutes: Long,
        customJoinUrl: String
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = adminAudioRepository.createAudioMeet(
                hostName = currentResolvedProfile().fullName,
                hostRole = actualRole.value,
                beoZone = beoZone,
                title = title,
                agenda = agenda,
                maxDurationMinutes = maxDurationMinutes,
                customJoinUrl = customJoinUrl,
                zoneConfig = currentZoneConfig()
            )
            _isActionBusy.value = false
            _statusMessage.value = if (res.isSuccess) {
                if (_language.value == AppLanguage.TAMIL) {
                    "4 மணி நேர இலவச ஆடியோ கூட்டம் தொடங்கப்பட்டது!"
                } else {
                    "Free 4-Hour Audio Meet started live!"
                }
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to create audio meet"
            }
        }
    }

    fun updateAudioMeetControls(
        meet: AudioMeetRoom,
        allMuted: Boolean = meet.allMuted,
        roomLocked: Boolean = meet.roomLocked,
        allowUnmute: Boolean = meet.allowUnmute,
        status: String = meet.status
    ) {
        viewModelScope.launch {
            val res = adminAudioRepository.updateAudioMeetControls(
                meetId = meet.id,
                allMuted = allMuted,
                roomLocked = roomLocked,
                allowUnmute = allowUnmute,
                status = status
            )
            if (res.isFailure) {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Control update failed"
            } else if (status == "ENDED") {
                _statusMessage.value = if (_language.value == AppLanguage.TAMIL) {
                    "ஆடியோ கூட்டம் அனைவருக்கும் முடிக்கப்பட்டது"
                } else {
                    "Audio Meet ended for all participants"
                }
            }
        }
    }

    fun joinAudioMeet(meet: AudioMeetRoom, onJoined: (String) -> Unit) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = adminAudioRepository.joinAudioMeet(
                meet = meet,
                profile = currentResolvedProfile(),
                effectiveRole = effectiveRole.value
            )
            _isActionBusy.value = false
            if (res.isSuccess) {
                onJoined(meet.joinUrl)
            } else {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage
                    ?: if (_language.value == AppLanguage.TAMIL) "அறை பூட்டப்பட்டுள்ளது அல்லது அனுமதி இல்லை" else "Room is locked or access denied"
            }
        }
    }

    fun leaveAudioMeet(meetId: String) {
        viewModelScope.launch {
            adminAudioRepository.leaveAudioMeet(meetId)
        }
    }

    fun toggleSelfMute(participant: AudioMeetParticipant, meet: AudioMeetRoom) {
        if (!effectiveRole.value.isAdmin && participant.muted && (!meet.allowUnmute || meet.allMuted)) {
            _statusMessage.value = if (_language.value == AppLanguage.TAMIL) {
                "நிர்வாகி அனைவரையும் Mute செய்துள்ளார். பேச 'கை உயர்த்து' (Raise Hand) அழுத்தவும்."
            } else {
                "Admin muted everyone. Tap 'Raise Hand' to request speaking permission."
            }
            return
        }
        viewModelScope.launch {
            adminAudioRepository.updateSelfAudioState(
                participantId = participant.id,
                muted = !participant.muted,
                handRaised = participant.handRaised
            )
        }
    }

    fun toggleSelfRaiseHand(participant: AudioMeetParticipant) {
        viewModelScope.launch {
            adminAudioRepository.updateSelfAudioState(
                participantId = participant.id,
                muted = participant.muted,
                handRaised = !participant.handRaised
            )
        }
    }

    fun adminControlParticipant(
        participant: AudioMeetParticipant,
        muted: Boolean = participant.muted,
        handRaised: Boolean = participant.handRaised,
        kicked: Boolean = participant.kicked
    ) {
        viewModelScope.launch {
            val res = adminAudioRepository.adminControlParticipant(
                participantId = participant.id,
                muted = muted,
                handRaised = handRaised,
                kicked = kicked
            )
            if (res.isFailure) {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to update participant"
            }
        }
    }

    // --- EXCEL (.xls) & PDF EXPORTS ---

    fun recordExport(record: ExportedFileRecord) {
        _recentExports.value = listOf(record) + _recentExports.value.take(14)
        val locationHint = if (record.savedToDownloads) "Downloads/KalviConnect/" else ""
        _statusMessage.value = if (_language.value == AppLanguage.TAMIL) {
            "${record.formatLabel} பதிவிறக்கப்பட்டது: $locationHint${record.fileName}"
        } else {
            "${record.formatLabel} saved: $locationHint${record.fileName}"
        }
    }

    fun exportSubmissions(context: Context, task: TaskAssignment?, submissions: List<TaskSubmission>, asPdf: Boolean): ExportedFileRecord {
        val record = ReportExporter.exportTaskSubmissions(context, task, submissions, asPdf)
        recordExport(record)
        return record
    }

    fun exportPendingSchools(context: Context, task: TaskAssignment?, pendingSchools: List<School>, asPdf: Boolean): ExportedFileRecord {
        val record = ReportExporter.exportPendingSchools(context, task, pendingSchools, asPdf)
        recordExport(record)
        return record
    }

    fun exportMasterCompliance(context: Context, schools: List<School>, submissions: List<TaskSubmission>, totalTasks: Int, asPdf: Boolean): ExportedFileRecord {
        val record = ReportExporter.exportMasterSchoolCompliance(context, schools, submissions, totalTasks, asPdf)
        recordExport(record)
        return record
    }

    fun exportGrievances(context: Context, grievances: List<Grievance>, asPdf: Boolean): ExportedFileRecord {
        val record = ReportExporter.exportGrievances(context, grievances, asPdf)
        recordExport(record)
        return record
    }

    fun exportMeetings(context: Context, meetings: List<Meeting>, rsvps: List<MeetingRsvp>, asPdf: Boolean): ExportedFileRecord {
        val record = ReportExporter.exportMeetingsAttendance(context, meetings, rsvps, asPdf)
        recordExport(record)
        return record
    }

    private companion object {
        const val TAG = "KalviViewModel"
    }
}
