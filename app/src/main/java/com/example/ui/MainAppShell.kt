package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppLanguage
import com.example.data.BeoZone
import com.example.data.BlockZoneConfig
import com.example.data.UiState
import com.example.data.UserRole
import com.example.data.signOutUser
import com.example.data.t
import com.example.ui.screens.AdminControlScreen
import com.example.ui.screens.AppModuleRoute
import com.example.ui.screens.ApprovalGateScreen
import com.example.ui.screens.AudioMeetScreen
import com.example.ui.screens.BeoDashboardScreen
import com.example.ui.screens.CircularsScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.GrievancesScreen
import com.example.ui.screens.MeetingsScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.TasksAndStatusScreen
import com.example.viewmodel.KalviViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppShell(
    viewModel: KalviViewModel,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val language by viewModel.language.collectAsStateWithLifecycle()
    val actualRole by viewModel.actualRole.collectAsStateWithLifecycle()
    val effectiveRole by viewModel.effectiveRole.collectAsStateWithLifecycle()
    val selectedZoneFilter by viewModel.selectedZoneFilter.collectAsStateWithLifecycle()
    val isBusy by viewModel.isActionBusy.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val selectedTaskId by viewModel.selectedTaskId.collectAsStateWithLifecycle()
    val recentExports by viewModel.recentExports.collectAsStateWithLifecycle()
    val unreadNotifications by viewModel.unreadNotificationCount.collectAsStateWithLifecycle()

    val adminRecordState by viewModel.adminRecordState.collectAsStateWithLifecycle()
    val zoneConfigState by viewModel.blockZoneConfigState.collectAsStateWithLifecycle()
    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val privateInfoState by viewModel.userPrivateInfo.collectAsStateWithLifecycle()
    val schoolsState by viewModel.schoolsState.collectAsStateWithLifecycle()
    val managedUsersState by viewModel.managedUsersState.collectAsStateWithLifecycle()
    val circularsState by viewModel.circularsState.collectAsStateWithLifecycle()
    val circularAcksState by viewModel.circularAcksState.collectAsStateWithLifecycle()
    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val submissionsState by viewModel.submissionsState.collectAsStateWithLifecycle()
    val meetingsState by viewModel.meetingsState.collectAsStateWithLifecycle()
    val meetingRsvpsState by viewModel.meetingRsvpsState.collectAsStateWithLifecycle()
    val grievancesState by viewModel.grievancesState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val audioMeetsState by viewModel.audioMeetsState.collectAsStateWithLifecycle()
    val audioParticipantsState by viewModel.audioParticipantsState.collectAsStateWithLifecycle()

    val zoneConfig = (zoneConfigState as? UiState.Success)?.data ?: BlockZoneConfig(id = "zones")
    val allSchools = (schoolsState as? UiState.Success)?.data.orEmpty()
    val managedUsers = (managedUsersState as? UiState.Success)?.data.orEmpty()
    val allCirculars = (circularsState as? UiState.Success)?.data.orEmpty()
    val allCircularAcks = (circularAcksState as? UiState.Success)?.data.orEmpty()
    val allTasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val allSubmissions = (submissionsState as? UiState.Success)?.data.orEmpty()
    val allMeetings = (meetingsState as? UiState.Success)?.data.orEmpty()
    val allRsvps = (meetingRsvpsState as? UiState.Success)?.data.orEmpty()
    val allGrievances = (grievancesState as? UiState.Success)?.data.orEmpty()
    val allNotifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val allAudioMeets = (audioMeetsState as? UiState.Success)?.data.orEmpty()
    val audioParticipants = (audioParticipantsState as? UiState.Success)?.data.orEmpty()
    val profile = (profileState as? UiState.Success)?.data
    val privateInfo = (privateInfoState as? UiState.Success)?.data

    // Show clean pure-white loading screen until auth profile & admin role resolve
    val isInitialGateLoading = !viewModel.isBootstrappedMainAdmin &&
        (profileState is UiState.Loading || adminRecordState is UiState.Loading)

    if (isInitialGateLoading) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }
        return
    }

    // PERMANENT SCHOOL NUMBER LOGIN + BEO / MAIN ADMIN APPROVAL GATE
    val requiresApprovalGate = !actualRole.isAdmin &&
        (profile == null || profile.approvalStatus != "APPROVED")

    if (requiresApprovalGate) {
        ApprovalGateScreen(
            language = language,
            isBusy = isBusy,
            profile = profile,
            privateInfo = privateInfo,
            schools = allSchools,
            zoneConfig = zoneConfig,
            onToggleLanguage = { viewModel.toggleLanguage() },
            onSubmitRegistration = { name, permNo, code, sName, udise, cluster, desig, phone, emis, reqRole, zone ->
                viewModel.saveProfile(name, permNo, code, sName, udise, cluster, desig, phone, emis, reqRole, zone)
            },
            onSignOut = {
                signOutUser(
                    credentialManager = credentialManager,
                    scope = scope,
                    onSignOutComplete = onSignedOut
                )
            }
        )
        return
    }

    // Active zone scoping (Main Admin sees All 100 or filters BEO-1 / BEO-2; BEO-1 sees 1-50; BEO-2 sees 51-100)
    val activeZone: BeoZone = when (effectiveRole) {
        UserRole.MAIN_ADMIN -> selectedZoneFilter
        UserRole.BEO_1 -> BeoZone.BEO_1
        UserRole.BEO_2 -> BeoZone.BEO_2
        UserRole.TEACHER -> BeoZone.fromRaw(profile?.beoZone ?: "BEO_1")
    }

    val schools = remember(allSchools, activeZone) {
        if (activeZone == BeoZone.ALL) allSchools
        else allSchools.filter { it.beoZone == activeZone.name }
    }
    val circulars = remember(allCirculars, activeZone) {
        if (activeZone == BeoZone.ALL) allCirculars
        else allCirculars.filter { it.beoZone == "ALL" || it.beoZone == activeZone.name }
    }
    val circularAcks = remember(allCircularAcks, activeZone) {
        if (activeZone == BeoZone.ALL) allCircularAcks
        else allCircularAcks.filter { it.beoZone == "ALL" || it.beoZone == activeZone.name }
    }
    val tasks = remember(allTasks, activeZone) {
        if (activeZone == BeoZone.ALL) allTasks
        else allTasks.filter { it.beoZone == "ALL" || it.beoZone == activeZone.name }
    }
    val submissions = remember(allSubmissions, activeZone) {
        if (activeZone == BeoZone.ALL) allSubmissions
        else allSubmissions.filter { it.beoZone == "ALL" || it.beoZone == activeZone.name }
    }
    val meetings = remember(allMeetings, activeZone) {
        if (activeZone == BeoZone.ALL) allMeetings
        else allMeetings.filter { it.beoZone == "ALL" || it.beoZone == activeZone.name }
    }
    val rsvps = remember(allRsvps, activeZone) {
        if (activeZone == BeoZone.ALL) allRsvps
        else allRsvps.filter { it.beoZone == "ALL" || it.beoZone == activeZone.name }
    }
    val grievances = remember(allGrievances, activeZone) {
        if (activeZone == BeoZone.ALL) allGrievances
        else allGrievances.filter { it.beoZone == "ALL" || it.beoZone == activeZone.name }
    }
    val notifications = remember(allNotifications, activeZone) {
        if (activeZone == BeoZone.ALL) allNotifications
        else allNotifications.filter { it.beoZone == "ALL" || it.beoZone == activeZone.name }
    }
    val audioMeets = remember(allAudioMeets, activeZone) {
        if (activeZone == BeoZone.ALL) allAudioMeets
        else allAudioMeets.filter { it.beoZone == "ALL" || it.beoZone == activeZone.name }
    }

    val isBeoMode = effectiveRole.isAdmin
    val pendingApprovalsCount = managedUsers.count { it.approvalStatus == "PENDING" && it.role != "MAIN_ADMIN" }
    val liveAudioMeetsCount = audioMeets.count { it.status == "LIVE" }

    // Trigger instant Android local push notifications whenever new Firestore notification arrives
    LaunchedEffect(notifications) {
        viewModel.processIncomingNotifications(context, notifications)
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    var currentRoute by remember { mutableStateOf(AppModuleRoute.DASHBOARD) }
    var tasksInitialTab by remember { mutableIntStateOf(0) }

    val isSubScreen = currentRoute in setOf(
        AppModuleRoute.MEETINGS,
        AppModuleRoute.GRIEVANCES,
        AppModuleRoute.NOTIFICATIONS,
        AppModuleRoute.DOWNLOADS,
        AppModuleRoute.ADMIN_CONTROL
    )

    BackHandler(enabled = currentRoute != AppModuleRoute.DASHBOARD) {
        currentRoute = AppModuleRoute.DASHBOARD
    }

    val navigateTo: (AppModuleRoute) -> Unit = { route ->
        when (route) {
            AppModuleRoute.TASK_STATUS_PENDING -> {
                tasksInitialTab = 2
                currentRoute = AppModuleRoute.TASKS_ASSIGNMENT
            }
            AppModuleRoute.TASKS_ASSIGNMENT -> {
                tasksInitialTab = 0
                currentRoute = AppModuleRoute.TASKS_ASSIGNMENT
            }
            else -> currentRoute = route
        }
    }

    val topBarTitle = when (currentRoute) {
        AppModuleRoute.DASHBOARD -> language.t("கல்வி இணைப்பு • முகப்பு", "Kalvi Connect")
        AppModuleRoute.CIRCULARS -> language.t("BEO சுற்றறிக்கைகள்", "BEO Circulars")
        AppModuleRoute.TASKS_ASSIGNMENT, AppModuleRoute.TASK_STATUS_PENDING ->
            language.t("பணிகள் & நிறைவு நிலை", "Tasks & Status")
        AppModuleRoute.MEETINGS -> language.t("கூட்டம் & பயிற்சி", "Meetings & Training")
        AppModuleRoute.GRIEVANCES -> language.t("ஆசிரியர் குறைதீர்ப்பு", "Teacher Grievances")
        AppModuleRoute.NOTIFICATIONS -> language.t("உடனடி அறிவிப்புகள்", "Push Notifications")
        AppModuleRoute.DOWNLOADS -> language.t("PDF / Excel பதிவிறக்கம்", "PDF & Excel Downloads")
        AppModuleRoute.PROFILE -> language.t("ஆசிரியர் சுயவிவரம்", "Profile & Roles")
        AppModuleRoute.AUDIO_MEET -> language.t("4 மணி ஆடியோ கூட்டம்", "4-Hr Audio Meet")
        AppModuleRoute.ADMIN_CONTROL -> language.t("ஒப்புதல் & 2 BEO கட்டுப்பாடு", "Approvals & 2 BEO Control")
    }

    val navItems = listOf(
        Triple(AppModuleRoute.DASHBOARD, language.t("முகப்பு", "Home"), Icons.Filled.Dashboard),
        Triple(AppModuleRoute.TASKS_ASSIGNMENT, language.t("பணிகள்", "Tasks"), Icons.AutoMirrored.Filled.Assignment),
        Triple(AppModuleRoute.AUDIO_MEET, language.t("ஆடியோ", "Audio"), Icons.Filled.HeadsetMic),
        Triple(AppModuleRoute.CIRCULARS, language.t("சுற்றறிக்கை", "Circulars"), Icons.Filled.Campaign),
        Triple(AppModuleRoute.PROFILE, language.t("சுயவிவரம்", "Profile"), Icons.Filled.Person)
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useRail = maxWidth >= 680.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    navItems.forEach { (route, label, icon) ->
                        val selected = currentRoute == route ||
                            (route == AppModuleRoute.TASKS_ASSIGNMENT && currentRoute == AppModuleRoute.TASK_STATUS_PENDING)
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTo(route) },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = topBarTitle,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        navigationIcon = {
                            if (isSubScreen) {
                                IconButton(
                                    onClick = { currentRoute = AppModuleRoute.DASHBOARD },
                                    modifier = Modifier.testTag("top_bar_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = language.t("பின்செல்", "Back")
                                    )
                                }
                            }
                        },
                        actions = {
                            TextButton(
                                onClick = { viewModel.toggleLanguage() },
                                modifier = Modifier.testTag("top_bar_language_toggle")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Language,
                                    contentDescription = "Language",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (language == AppLanguage.TAMIL) "EN" else "தமிழ்")
                            }
                            IconButton(
                                onClick = { currentRoute = AppModuleRoute.NOTIFICATIONS },
                                modifier = Modifier.testTag("top_bar_notifications_button")
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (unreadNotifications > 0) {
                                            Badge { Text("$unreadNotifications") }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Notifications,
                                        contentDescription = language.t("அறிவிப்புகள்", "Notifications")
                                    )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            navItems.forEach { (route, label, icon) ->
                                val selected = currentRoute == route ||
                                    (route == AppModuleRoute.TASKS_ASSIGNMENT && currentRoute == AppModuleRoute.TASK_STATUS_PENDING)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(route) },
                                    icon = {
                                        if (route == AppModuleRoute.AUDIO_MEET && liveAudioMeetsCount > 0) {
                                            BadgedBox(badge = { Badge { Text("$liveAudioMeetsCount") } }) {
                                                Icon(icon, contentDescription = label)
                                            }
                                        } else {
                                            Icon(icon, contentDescription = label)
                                        }
                                    },
                                    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    modifier = Modifier.testTag("nav_${route.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(innerPadding)
                ) {
                    val resolvedProfile = profile ?: viewModel.currentResolvedProfile()
                    val expectedSchoolsCount = if (activeZone == BeoZone.ALL) 100 else 50

                    when (currentRoute) {
                        AppModuleRoute.DASHBOARD -> BeoDashboardScreen(
                            language = language,
                            effectiveRole = effectiveRole,
                            actualRole = actualRole,
                            selectedZoneFilter = selectedZoneFilter,
                            onSelectZoneFilter = { viewModel.setSelectedZoneFilter(it) },
                            isBusy = isBusy,
                            profile = resolvedProfile,
                            schools = schools,
                            allSchoolsCount = allSchools.size,
                            circulars = circulars,
                            tasks = tasks,
                            submissions = submissions,
                            meetings = meetings,
                            grievances = grievances,
                            unreadNotifications = unreadNotifications,
                            pendingApprovalsCount = pendingApprovalsCount,
                            liveAudioMeetsCount = liveAudioMeetsCount,
                            onInitialize100Schools = { viewModel.seed100Schools() },
                            onNavigate = navigateTo
                        )
                        AppModuleRoute.CIRCULARS -> CircularsScreen(
                            language = language,
                            isBeoMode = isBeoMode,
                            currentUserId = viewModel.currentUserId,
                            totalSchools = schools.size.coerceAtLeast(expectedSchoolsCount),
                            circulars = circulars,
                            acks = circularAcks,
                            onPublishCircular = { ref, title, body, cat, prio ->
                                viewModel.publishCircular(ref, title, body, cat, prio)
                            },
                            onAcknowledge = { viewModel.acknowledgeCircular(it) }
                        )
                        AppModuleRoute.TASKS_ASSIGNMENT, AppModuleRoute.TASK_STATUS_PENDING -> TasksAndStatusScreen(
                            language = language,
                            isBeoMode = isBeoMode,
                            initialTab = tasksInitialTab,
                            profile = resolvedProfile,
                            schools = schools,
                            tasks = tasks,
                            submissions = submissions,
                            selectedTaskId = selectedTaskId,
                            onSelectTask = { viewModel.selectTask(it) },
                            onCreateTask = { t, d, c, due, m1, m2, cnt ->
                                val adjustedCnt = if (activeZone != BeoZone.ALL && cnt == 100L) 50L else cnt
                                viewModel.createTask(t, d, c, due, m1, m2, adjustedCnt)
                            },
                            onToggleTaskStatus = { viewModel.toggleTaskStatus(it) },
                            onSubmitReport = { task, sc, sum, v1, v2 ->
                                viewModel.submitReport(task, sc, sum, v1, v2)
                            },
                            onReviewSubmission = { id, st, rem ->
                                viewModel.reviewSubmission(id, st, rem)
                            },
                            onSendPendingReminder = { task, cnt ->
                                viewModel.sendPendingReminder(task, cnt)
                            },
                            onExportSubmitted = { task, list, asPdf ->
                                viewModel.exportSubmissions(context, task, list, asPdf)
                            },
                            onExportPending = { task, pendingList, asPdf ->
                                viewModel.exportPendingSchools(context, task, pendingList, asPdf)
                            }
                        )
                        AppModuleRoute.MEETINGS -> MeetingsScreen(
                            language = language,
                            isBeoMode = isBeoMode,
                            currentUserId = viewModel.currentUserId,
                            totalSchools = schools.size.coerceAtLeast(expectedSchoolsCount),
                            meetings = meetings,
                            rsvps = rsvps,
                            onScheduleMeeting = { t, a, ty, dt, tm, vn ->
                                viewModel.scheduleMeeting(t, a, ty, dt, tm, vn)
                            },
                            onConfirmRsvp = { viewModel.confirmMeetingRsvp(it) }
                        )
                        AppModuleRoute.GRIEVANCES -> GrievancesScreen(
                            language = language,
                            isBeoMode = isBeoMode,
                            grievances = grievances,
                            onSubmitGrievance = { cat, sub, desc, prio ->
                                viewModel.submitGrievance(cat, sub, desc, prio)
                            },
                            onRespondGrievance = { id, st, reply ->
                                viewModel.respondToGrievance(id, st, reply)
                            }
                        )
                        AppModuleRoute.NOTIFICATIONS -> NotificationsScreen(
                            language = language,
                            isBeoMode = isBeoMode,
                            notifications = notifications,
                            onMarkAllRead = { viewModel.markNotificationsRead(notifications) },
                            onSendQuickBroadcast = { t, m -> viewModel.sendQuickBroadcast(t, m) }
                        )
                        AppModuleRoute.DOWNLOADS -> DownloadsScreen(
                            language = language,
                            schools = schools,
                            tasks = tasks,
                            submissions = submissions,
                            grievances = grievances,
                            meetings = meetings,
                            rsvps = rsvps,
                            selectedTaskId = selectedTaskId,
                            recentExports = recentExports,
                            onSelectTask = { viewModel.selectTask(it) },
                            onExportSubmissions = { t, list, pdf -> viewModel.exportSubmissions(context, t, list, pdf) },
                            onExportPending = { t, list, pdf -> viewModel.exportPendingSchools(context, t, list, pdf) },
                            onExportMasterCompliance = { pdf -> viewModel.exportMasterCompliance(context, schools, submissions, tasks.size, pdf) },
                            onExportGrievances = { pdf -> viewModel.exportGrievances(context, grievances, pdf) },
                            onExportMeetings = { pdf -> viewModel.exportMeetings(context, meetings, rsvps, pdf) }
                        )
                        AppModuleRoute.AUDIO_MEET -> AudioMeetScreen(
                            language = language,
                            effectiveRole = effectiveRole,
                            actualRole = actualRole,
                            currentUserId = viewModel.currentUserId,
                            isBusy = isBusy,
                            audioMeets = audioMeets,
                            participants = audioParticipants,
                            onCreateAudioMeet = { title, agenda, zone, mins, url ->
                                viewModel.createAudioMeet(title, agenda, zone, mins, url)
                            },
                            onUpdateControls = { meet, allMuted, locked, allowUnmute, status ->
                                viewModel.updateAudioMeetControls(meet, allMuted, locked, allowUnmute, status)
                            },
                            onJoinMeet = { meet, onJoined ->
                                viewModel.joinAudioMeet(meet, onJoined)
                            },
                            onLeaveMeet = { viewModel.leaveAudioMeet(it) },
                            onToggleSelfMute = { p, m -> viewModel.toggleSelfMute(p, m) },
                            onToggleSelfRaiseHand = { viewModel.toggleSelfRaiseHand(it) },
                            onAdminControlParticipant = { p, muted, hand, kicked ->
                                viewModel.adminControlParticipant(p, muted, hand, kicked)
                            }
                        )
                        AppModuleRoute.ADMIN_CONTROL -> AdminControlScreen(
                            language = language,
                            actualRole = actualRole,
                            isBusy = isBusy,
                            zoneConfig = zoneConfig,
                            managedUsers = managedUsers,
                            schools = allSchools,
                            submissions = allSubmissions,
                            grievances = allGrievances,
                            onApproveOrReject = { user, st, role ->
                                viewModel.approveOrRejectUser(user, st, role)
                            },
                            onSaveZoneConfig = { b1n, b1e, b1l, b2n, b2e, b2l ->
                                viewModel.saveBlockZoneConfig(b1n, b1e, b1l, b2n, b2e, b2l)
                            },
                            onUpdateSchoolPermanentNo = { sc, perm, zone ->
                                viewModel.updateSchoolPermanentNo(sc, perm, zone)
                            }
                        )
                        AppModuleRoute.PROFILE -> ProfileScreen(
                            language = language,
                            actualRole = actualRole,
                            effectiveRole = effectiveRole,
                            isBusy = isBusy,
                            profile = profile,
                            privateInfo = privateInfo,
                            schools = allSchools,
                            onSelectPreviewRole = { viewModel.setAdminPreviewRole(it) },
                            onSaveProfile = { name, permNo, code, sName, udise, cluster, desig, phone, emis, reqRole, zone ->
                                viewModel.saveProfile(name, permNo, code, sName, udise, cluster, desig, phone, emis, reqRole, zone)
                            },
                            onSignOut = {
                                signOutUser(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onSignOutComplete = onSignedOut
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}
