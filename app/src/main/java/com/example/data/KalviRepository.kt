package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class KalviRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun currentEmailLower(): String =
        auth.currentUser?.email?.trim()?.lowercase().orEmpty()

    private fun isCurrentBootstrappedAdmin(): Boolean =
        auth.currentUser?.isBootstrappedBeo() == true

    private fun <T> Flow<T>.logFirestoreErrors(operationType: OperationType, path: String, uid: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, operationType, path)
            }
            throw error
        }

    // --- PROFILE & PRIVATE PII (WITH PERMANENT SCHOOL NUMBER + APPROVAL GATE) ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(OperationType.GET, path, uid)
        )
    }

    fun observeUserPrivateInfo(userId: String): Flow<UserPrivateInfo?> = flow {
        val uid = requireUserId()
        val path = "users/$userId/private/info"
        emitAll(
            db.collection("users").document(userId)
                .collection("private").document("info")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserPrivateInfo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(OperationType.GET, path, uid)
        )
    }

    suspend fun saveUserProfile(
        fullName: String,
        permanentSchoolNo: String,
        schoolCode: String,
        schoolName: String,
        udiseCode: String,
        clusterName: String,
        designation: String,
        phone: String,
        emisId: String,
        requestedRole: String,
        beoZone: String,
        assignedBeoEmail: String
    ): Result<Unit> {
        var path = "users"
        return try {
            val user = auth.currentUser ?: throw IllegalStateException("Not signed in")
            val uid = user.uid
            val isMain = user.isBootstrappedBeo()
            val cleanName = fullName.trim().take(120)
            val cleanPermanent = permanentSchoolNo.trim().uppercase().ifBlank {
                if (isMain) "MAIN-ADMIN" else "TN-B1-001"
            }.take(40)
            val cleanCode = schoolCode.trim().ifBlank { if (isMain) "MAIN00" else "SCH001" }.take(30)
            val cleanSchool = schoolName.trim().ifBlank {
                if (isMain) "Main Block Admin Office (100 Schools)" else "PUPS School"
            }.take(200)
            val cleanUdise = udiseCode.trim().take(30)
            val cleanCluster = clusterName.trim().take(80)
            val cleanDesignation = designation.trim().ifBlank {
                if (isMain) "Main Administrator (Maintenance & BEO Control)" else "Headmaster / Teacher"
            }.take(80)
            val validRequestedRole = if (requestedRole in listOf("TEACHER", "BEO_1", "BEO_2")) requestedRole else "TEACHER"
            val validZone = when {
                isMain -> "ALL"
                beoZone in listOf("BEO_1", "BEO_2") -> beoZone
                else -> "BEO_1"
            }
            val cleanAssignedEmail = assignedBeoEmail.trim().lowercase().take(150)
            require(cleanName.isNotEmpty()) { "Name is required" }

            val userRef = db.collection("users").document(uid)
            path = userRef.path
            val existingSnap = userRef.get().await()

            if (existingSnap.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "fullName" to cleanName,
                    "requestedRole" to validRequestedRole,
                    "beoZone" to validZone,
                    "assignedBeoEmail" to cleanAssignedEmail,
                    "permanentSchoolNo" to cleanPermanent,
                    "schoolCode" to cleanCode,
                    "schoolName" to cleanSchool,
                    "udiseCode" to cleanUdise,
                    "clusterName" to cleanCluster,
                    "designation" to cleanDesignation,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                user.photoUrl?.toString()?.take(500)?.let { updates["photoUrl"] = it }
                userRef.update(updates).await()
            } else {
                val roleValue = if (isMain) "MAIN_ADMIN" else "TEACHER"
                val approvalValue = if (isMain) "APPROVED" else "PENDING"
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "fullName" to cleanName,
                    "role" to roleValue,
                    "requestedRole" to validRequestedRole,
                    "approvalStatus" to approvalValue,
                    "beoZone" to validZone,
                    "assignedBeoEmail" to cleanAssignedEmail,
                    "permanentSchoolNo" to cleanPermanent,
                    "schoolCode" to cleanCode,
                    "schoolName" to cleanSchool,
                    "udiseCode" to cleanUdise,
                    "clusterName" to cleanCluster,
                    "designation" to cleanDesignation,
                    "photoUrl" to user.photoUrl?.toString()?.take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                userRef.set(payload).await()

                // Alert BEO / Main Admin immediately when a teacher requests approval!
                if (!isMain) {
                    runCatching {
                        createNotificationInternal(
                            senderName = cleanName,
                            targetAudience = "BEO_ADMIN",
                            beoZone = validZone,
                            assignedBeoEmail = cleanAssignedEmail,
                            title = "Approval Request ($cleanPermanent)",
                            message = "$cleanName • $cleanSchool ($validRequestedRole) awaiting approval",
                            type = "APPROVAL",
                            schoolName = cleanSchool,
                            referenceId = uid
                        )
                    }
                }
            }

            // Save isolated PII into users/{uid}/private/info
            val privateRef = userRef.collection("private").document("info")
            path = privateRef.path
            val privateSnap = privateRef.get().await()
            val cleanEmail = (user.email ?: "").trim().lowercase().take(150)
            val cleanPhone = phone.trim().take(25)
            val cleanEmis = emisId.trim().take(40)
            if (privateSnap.exists()) {
                privateRef.update(
                    mapOf(
                        "email" to cleanEmail,
                        "phone" to cleanPhone,
                        "emisId" to cleanEmis,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                privateRef.set(
                    mapOf(
                        "userId" to uid,
                        "email" to cleanEmail,
                        "phone" to cleanPhone,
                        "emisId" to cleanEmis,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- 100 SCHOOLS MASTER REGISTRY (50 BEO-1 + 50 BEO-2) ---

    fun observeSchools(): Flow<List<School>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("schools")
                .whereEqualTo("visibility", "BLOCK_PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(School::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.schoolCode }
                }
                .logFirestoreErrors(OperationType.LIST, "schools", uid)
        )
    }

    suspend fun initialize100Schools(zoneConfig: BlockZoneConfig): Result<Int> {
        val path = "schools"
        return try {
            val uid = requireUserId()
            val seeds = SchoolSeedData.generate100Schools()
            val batch = db.batch()
            seeds.forEach { seed ->
                val ref = db.collection("schools").document(seed.schoolCode)
                val payload = mapOf(
                    "schoolCode" to seed.schoolCode,
                    "permanentSchoolNo" to seed.permanentSchoolNo,
                    "udiseCode" to seed.udiseCode,
                    "schoolName" to seed.schoolName,
                    "schoolNameTa" to seed.schoolNameTa,
                    "clusterName" to seed.clusterName,
                    "beoZone" to seed.beoZone,
                    "assignedBeoEmail" to zoneConfig.emailForZone(seed.beoZone),
                    "schoolType" to seed.schoolType,
                    "headmasterName" to seed.headmasterName,
                    "visibility" to "BLOCK_PUBLIC",
                    "ownerId" to uid,
                    "studentCount" to seed.studentCount,
                    "teacherCount" to seed.teacherCount,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(ref, payload)
            }
            batch.commit().await()
            Result.success(seeds.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addSchool(
        schoolCode: String,
        permanentSchoolNo: String,
        udiseCode: String,
        schoolName: String,
        schoolNameTa: String,
        clusterName: String,
        beoZone: String,
        zoneConfig: BlockZoneConfig,
        schoolType: String,
        headmasterName: String,
        studentCount: Long,
        teacherCount: Long
    ): Result<Unit> {
        val cleanCode = schoolCode.trim().uppercase().replace(Regex("[^A-Z0-9_-]"), "").take(30)
        val path = "schools/$cleanCode"
        return try {
            val uid = requireUserId()
            require(cleanCode.length >= 2) { "School code must be at least 2 characters" }
            val validZone = if (beoZone == "BEO_2") "BEO_2" else "BEO_1"
            val cleanPerm = permanentSchoolNo.trim().uppercase().ifBlank { "TN-$cleanCode" }.take(40)
            val ref = db.collection("schools").document(cleanCode)
            val payload = mapOf(
                "schoolCode" to cleanCode,
                "permanentSchoolNo" to cleanPerm,
                "udiseCode" to udiseCode.trim().ifBlank { "33010199999" }.take(30),
                "schoolName" to schoolName.trim().take(200),
                "schoolNameTa" to schoolNameTa.trim().ifBlank { schoolName.trim() }.take(200),
                "clusterName" to clusterName.trim().ifBlank { "Central Cluster" }.take(80),
                "beoZone" to validZone,
                "assignedBeoEmail" to zoneConfig.emailForZone(validZone),
                "schoolType" to schoolType.ifBlank { "PUPS" },
                "headmasterName" to headmasterName.trim().take(120),
                "visibility" to "BLOCK_PUBLIC",
                "ownerId" to uid,
                "studentCount" to studentCount.coerceIn(0L, 10000L),
                "teacherCount" to teacherCount.coerceIn(0L, 500L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- BEO CIRCULARS & CONCURRENT ACKNOWLEDGEMENTS ---

    fun observeCirculars(): Flow<List<Circular>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("circulars")
                .whereEqualTo("audience", "ALL_SCHOOLS")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Circular::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "circulars", uid)
        )
    }

    fun observeCircularAcks(effectiveRole: UserRole): Flow<List<CircularAck>> = flow {
        val uid = requireUserId()
        val myEmail = currentEmailLower()
        val query = when {
            effectiveRole == UserRole.MAIN_ADMIN && isCurrentBootstrappedAdmin() -> db.collection("circular_acks")
            (effectiveRole == UserRole.BEO_1 || effectiveRole == UserRole.BEO_2) && myEmail.isNotBlank() ->
                db.collection("circular_acks").whereEqualTo("assignedBeoEmail", myEmail)
            else -> db.collection("circular_acks").whereEqualTo("userId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(CircularAck::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(OperationType.LIST, "circular_acks", uid)
        )
    }

    suspend fun publishCircular(
        authorName: String,
        beoZone: String,
        zoneConfig: BlockZoneConfig,
        referenceNo: String,
        title: String,
        body: String,
        category: CircularCategory,
        priority: PriorityLevel
    ): Result<String> {
        val docId = "circ_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "circulars/$docId"
        return try {
            val uid = requireUserId()
            require(title.trim().length >= 2) { "Title must be at least 2 characters" }
            require(body.trim().length >= 2) { "Message body is required" }

            val payload = mapOf(
                "authorId" to uid,
                "authorName" to authorName.ifBlank { "BEO Office" }.take(120),
                "beoZone" to beoZone,
                "referenceNo" to referenceNo.trim().ifBlank { "BEO/${System.currentTimeMillis() % 10000}" }.take(60),
                "title" to title.trim().take(200),
                "body" to body.trim().take(5000),
                "category" to category.name,
                "priority" to priority.name,
                "audience" to "ALL_SCHOOLS",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("circulars").document(docId).set(payload).await()

            createNotificationInternal(
                senderName = authorName.ifBlank { "BEO Office" },
                targetAudience = "ALL_SCHOOLS",
                beoZone = beoZone,
                assignedBeoEmail = zoneConfig.emailForZone(beoZone),
                title = title.trim(),
                message = body.trim().take(240),
                type = "CIRCULAR",
                schoolName = "BEO Office ($beoZone)",
                referenceId = docId
            )
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun acknowledgeCircular(
        circularId: String,
        profile: UserProfile,
        zoneConfig: BlockZoneConfig
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val ackId = "${circularId}_${uid}".replace(Regex("[^a-zA-Z0-9_-]"), "").take(128)
        val path = "circular_acks/$ackId"
        return try {
            val zone = profile.beoZone.ifBlank { "BEO_1" }
            val assignedEmail = profile.assignedBeoEmail.ifBlank { zoneConfig.emailForZone(zone) }
            val payload = mapOf(
                "circularId" to circularId,
                "userId" to uid,
                "beoZone" to zone,
                "assignedBeoEmail" to assignedEmail,
                "schoolCode" to profile.schoolCode.ifBlank { "SCH001" }.take(30),
                "schoolName" to profile.schoolName.ifBlank { "School" }.take(200),
                "teacherName" to profile.fullName.ifBlank { "Teacher" }.take(120),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("circular_acks").document(ackId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- TASK ASSIGNMENTS & CONCURRENT SUBMISSIONS ---

    fun observeTasks(): Flow<List<TaskAssignment>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("tasks")
                .whereEqualTo("audience", "ALL_SCHOOLS")
                .snapshots()
                .map { snap ->
                    snap.toObjects(TaskAssignment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "tasks", uid)
        )
    }

    fun observeTaskSubmissions(effectiveRole: UserRole): Flow<List<TaskSubmission>> = flow {
        val uid = requireUserId()
        val myEmail = currentEmailLower()
        val query = when {
            effectiveRole == UserRole.MAIN_ADMIN && isCurrentBootstrappedAdmin() -> db.collection("task_submissions")
            (effectiveRole == UserRole.BEO_1 || effectiveRole == UserRole.BEO_2) && myEmail.isNotBlank() ->
                db.collection("task_submissions").whereEqualTo("assignedBeoEmail", myEmail)
            else -> db.collection("task_submissions").whereEqualTo("userId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(TaskSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "task_submissions", uid)
        )
    }

    suspend fun createTask(
        authorName: String,
        beoZone: String,
        zoneConfig: BlockZoneConfig,
        title: String,
        description: String,
        category: TaskCategory,
        dueDate: String,
        metricLabel: String,
        secondaryMetricLabel: String,
        targetSchoolCount: Long
    ): Result<String> {
        val docId = "task_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "tasks/$docId"
        return try {
            val uid = requireUserId()
            require(title.trim().length >= 2) { "Task title is required" }
            val payload = mapOf(
                "authorId" to uid,
                "authorName" to authorName.ifBlank { "BEO Office" }.take(120),
                "beoZone" to beoZone,
                "title" to title.trim().take(200),
                "description" to description.trim().ifBlank { title.trim() }.take(3000),
                "category" to category.name,
                "dueDate" to dueDate.trim().ifBlank { "2026-12-15" }.take(40),
                "metricLabel" to metricLabel.trim().ifBlank { "Count" }.take(80),
                "secondaryMetricLabel" to secondaryMetricLabel.trim().take(80),
                "audience" to "ALL_SCHOOLS",
                "status" to "OPEN",
                "targetSchoolCount" to targetSchoolCount.coerceIn(1L, 500L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("tasks").document(docId).set(payload).await()

            createNotificationInternal(
                senderName = authorName.ifBlank { "BEO Office" },
                targetAudience = "ALL_SCHOOLS",
                beoZone = beoZone,
                assignedBeoEmail = zoneConfig.emailForZone(beoZone),
                title = "New Task ($beoZone): ${title.trim()}",
                message = "Due: ${dueDate.trim()} • ${description.trim().take(180)}",
                type = "TASK",
                schoolName = "BEO Office",
                referenceId = docId
            )
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleTaskStatus(taskId: String, newStatus: String): Result<Unit> {
        val path = "tasks/$taskId"
        return try {
            requireUserId()
            db.collection("tasks").document(taskId).update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitTaskReport(
        task: TaskAssignment,
        schoolCode: String,
        schoolName: String,
        udiseCode: String,
        clusterName: String,
        beoZone: String,
        assignedBeoEmail: String,
        teacherName: String,
        reportSummary: String,
        metricValue: Long,
        secondaryMetricValue: Long
    ): Result<Unit> {
        val cleanCode = schoolCode.trim().ifBlank { "SCH001" }.replace(Regex("[^a-zA-Z0-9_-]"), "").take(30)
        val docId = "${task.id}_${cleanCode}".take(128)
        val path = "task_submissions/$docId"
        return try {
            val uid = requireUserId()
            require(reportSummary.trim().isNotEmpty()) { "Report summary cannot be empty" }
            val docRef = db.collection("task_submissions").document(docId)
            val existing = docRef.get().await()

            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "reportSummary" to reportSummary.trim().take(3000),
                        "metricLabel" to task.metricLabel.ifBlank { "Count" }.take(80),
                        "metricValue" to metricValue.coerceIn(0L, 1_000_000L),
                        "secondaryMetricLabel" to task.secondaryMetricLabel.take(80),
                        "secondaryMetricValue" to secondaryMetricValue.coerceIn(0L, 1_000_000L),
                        "status" to "SUBMITTED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mapOf(
                    "taskId" to task.id,
                    "taskTitle" to task.title.take(200),
                    "beoZone" to beoZone.ifBlank { "BEO_1" },
                    "assignedBeoEmail" to assignedBeoEmail.trim().lowercase().take(150),
                    "schoolCode" to cleanCode,
                    "schoolName" to schoolName.trim().ifBlank { cleanCode }.take(200),
                    "udiseCode" to udiseCode.trim().take(30),
                    "clusterName" to clusterName.trim().take(80),
                    "userId" to uid,
                    "teacherName" to teacherName.trim().ifBlank { "Teacher" }.take(120),
                    "reportSummary" to reportSummary.trim().take(3000),
                    "metricLabel" to task.metricLabel.ifBlank { "Count" }.take(80),
                    "metricValue" to metricValue.coerceIn(0L, 1_000_000L),
                    "secondaryMetricLabel" to task.secondaryMetricLabel.take(80),
                    "secondaryMetricValue" to secondaryMetricValue.coerceIn(0L, 1_000_000L),
                    "status" to "SUBMITTED",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }

            createNotificationInternal(
                senderName = teacherName.trim().ifBlank { "Teacher" },
                targetAudience = "BEO_ADMIN",
                beoZone = beoZone.ifBlank { "BEO_1" },
                assignedBeoEmail = assignedBeoEmail.trim().lowercase().take(150),
                title = "${schoolName.trim().take(80)} • ${task.title.take(80)}",
                message = "${task.metricLabel}: $metricValue | ${reportSummary.trim().take(180)}",
                type = "SUBMISSION",
                schoolName = schoolName.trim(),
                referenceId = docId
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun reviewSubmission(
        submissionId: String,
        newStatus: SubmissionStatus,
        beoRemarks: String
    ): Result<Unit> {
        val path = "task_submissions/$submissionId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (beoRemarks.isNotBlank()) {
                updates["beoRemarks"] = beoRemarks.trim().take(1000)
            }
            db.collection("task_submissions").document(submissionId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- MEETINGS & TRAINING ---

    fun observeMeetings(): Flow<List<Meeting>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("meetings")
                .whereEqualTo("audience", "ALL_SCHOOLS")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Meeting::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "meetings", uid)
        )
    }

    fun observeMeetingRsvps(effectiveRole: UserRole): Flow<List<MeetingRsvp>> = flow {
        val uid = requireUserId()
        val myEmail = currentEmailLower()
        val query = when {
            effectiveRole == UserRole.MAIN_ADMIN && isCurrentBootstrappedAdmin() -> db.collection("meeting_rsvps")
            (effectiveRole == UserRole.BEO_1 || effectiveRole == UserRole.BEO_2) && myEmail.isNotBlank() ->
                db.collection("meeting_rsvps").whereEqualTo("assignedBeoEmail", myEmail)
            else -> db.collection("meeting_rsvps").whereEqualTo("userId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(MeetingRsvp::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(OperationType.LIST, "meeting_rsvps", uid)
        )
    }

    suspend fun scheduleMeeting(
        authorName: String,
        beoZone: String,
        zoneConfig: BlockZoneConfig,
        title: String,
        agenda: String,
        meetingType: MeetingType,
        dateText: String,
        timeText: String,
        venue: String
    ): Result<String> {
        val docId = "meet_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "meetings/$docId"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "authorId" to uid,
                "authorName" to authorName.ifBlank { "BEO Office" }.take(120),
                "beoZone" to beoZone,
                "title" to title.trim().take(200),
                "agenda" to agenda.trim().ifBlank { title.trim() }.take(3000),
                "meetingType" to meetingType.name,
                "dateText" to dateText.trim().take(40),
                "timeText" to timeText.trim().take(40),
                "venue" to venue.trim().take(200),
                "audience" to "ALL_SCHOOLS",
                "status" to "SCHEDULED",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("meetings").document(docId).set(payload).await()

            createNotificationInternal(
                senderName = authorName.ifBlank { "BEO Office" },
                targetAudience = "ALL_SCHOOLS",
                beoZone = beoZone,
                assignedBeoEmail = zoneConfig.emailForZone(beoZone),
                title = "${meetingType.english} ($beoZone): ${title.trim()}",
                message = "$dateText at $timeText • $venue",
                type = "MEETING",
                schoolName = "BEO Office",
                referenceId = docId
            )
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun confirmMeetingRsvp(
        meetingId: String,
        profile: UserProfile,
        zoneConfig: BlockZoneConfig
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docId = "${meetingId}_${uid}".replace(Regex("[^a-zA-Z0-9_-]"), "").take(128)
        val path = "meeting_rsvps/$docId"
        return try {
            val ref = db.collection("meeting_rsvps").document(docId)
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "attendanceStatus" to "CONFIRMED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val zone = profile.beoZone.ifBlank { "BEO_1" }
                val assignedEmail = profile.assignedBeoEmail.ifBlank { zoneConfig.emailForZone(zone) }
                ref.set(
                    mapOf(
                        "meetingId" to meetingId,
                        "userId" to uid,
                        "beoZone" to zone,
                        "assignedBeoEmail" to assignedEmail,
                        "schoolCode" to profile.schoolCode.ifBlank { "SCH001" }.take(30),
                        "schoolName" to profile.schoolName.ifBlank { "School" }.take(200),
                        "teacherName" to profile.fullName.ifBlank { "Teacher" }.take(120),
                        "attendanceStatus" to "CONFIRMED",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- TEACHER GRIEVANCES ---

    fun observeGrievances(effectiveRole: UserRole): Flow<List<Grievance>> = flow {
        val uid = requireUserId()
        val myEmail = currentEmailLower()
        val query = when {
            effectiveRole == UserRole.MAIN_ADMIN && isCurrentBootstrappedAdmin() -> db.collection("grievances")
            (effectiveRole == UserRole.BEO_1 || effectiveRole == UserRole.BEO_2) && myEmail.isNotBlank() ->
                db.collection("grievances").whereEqualTo("assignedBeoEmail", myEmail)
            else -> db.collection("grievances").whereEqualTo("userId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(Grievance::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "grievances", uid)
        )
    }

    suspend fun submitGrievance(
        profile: UserProfile,
        zoneConfig: BlockZoneConfig,
        category: GrievanceCategory,
        subject: String,
        description: String,
        priority: PriorityLevel
    ): Result<String> {
        val docId = "grv_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "grievances/$docId"
        return try {
            val uid = requireUserId()
            val zone = profile.beoZone.ifBlank { "BEO_1" }
            val assignedEmail = profile.assignedBeoEmail.ifBlank { zoneConfig.emailForZone(zone) }
            val payload = mapOf(
                "userId" to uid,
                "beoZone" to zone,
                "assignedBeoEmail" to assignedEmail,
                "teacherName" to profile.fullName.ifBlank { "Teacher" }.take(120),
                "schoolCode" to profile.schoolCode.ifBlank { "SCH001" }.take(30),
                "schoolName" to profile.schoolName.ifBlank { "School" }.take(200),
                "category" to category.name,
                "subject" to subject.trim().take(200),
                "description" to description.trim().take(3000),
                "priority" to priority.name,
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("grievances").document(docId).set(payload).await()

            createNotificationInternal(
                senderName = profile.fullName.ifBlank { "Teacher" },
                targetAudience = "BEO_ADMIN",
                beoZone = zone,
                assignedBeoEmail = assignedEmail,
                title = "Grievance: ${subject.trim().take(90)}",
                message = "${profile.schoolName} • ${description.trim().take(180)}",
                type = "GRIEVANCE",
                schoolName = profile.schoolName,
                referenceId = docId
            )
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun respondToGrievance(
        grievanceId: String,
        newStatus: GrievanceStatus,
        beoResponse: String
    ): Result<Unit> {
        val path = "grievances/$grievanceId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (beoResponse.isNotBlank()) {
                updates["beoResponse"] = beoResponse.trim().take(2000)
            }
            db.collection("grievances").document(grievanceId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- REAL-TIME NOTIFICATIONS ---

    fun observeNotifications(effectiveRole: UserRole): Flow<List<NotificationItem>> = flow {
        val uid = requireUserId()
        val myEmail = currentEmailLower()
        val stream: Flow<List<NotificationItem>> = when {
            effectiveRole == UserRole.MAIN_ADMIN && isCurrentBootstrappedAdmin() -> {
                db.collection("notifications").snapshots().map { snap ->
                    snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
            }
            (effectiveRole == UserRole.BEO_1 || effectiveRole == UserRole.BEO_2) && myEmail.isNotBlank() -> {
                val publicFlow = db.collection("notifications")
                    .whereEqualTo("targetAudience", "ALL_SCHOOLS")
                    .snapshots()
                    .map { it.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                val zoneFlow = db.collection("notifications")
                    .whereEqualTo("assignedBeoEmail", myEmail)
                    .snapshots()
                    .map { it.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                combine(publicFlow, zoneFlow) { pub, zone ->
                    (pub + zone).distinctBy { it.id }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
            }
            else -> {
                db.collection("notifications")
                    .whereEqualTo("targetAudience", "ALL_SCHOOLS")
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.createdAt?.seconds ?: 0L }
                    }
            }
        }
        emitAll(stream.logFirestoreErrors(OperationType.LIST, "notifications", uid))
    }

    suspend fun sendBroadcastNotification(
        senderName: String,
        beoZone: String,
        zoneConfig: BlockZoneConfig,
        title: String,
        message: String,
        type: String = "REMINDER"
    ): Result<Unit> {
        return try {
            createNotificationInternal(
                senderName = senderName.ifBlank { "BEO Office" },
                targetAudience = "ALL_SCHOOLS",
                beoZone = beoZone,
                assignedBeoEmail = zoneConfig.emailForZone(beoZone),
                title = title.trim(),
                message = message.trim(),
                type = type,
                schoolName = "BEO Office ($beoZone)",
                referenceId = null
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notifications")
            Result.failure(e)
        }
    }

    private suspend fun createNotificationInternal(
        senderName: String,
        targetAudience: String,
        beoZone: String,
        assignedBeoEmail: String,
        title: String,
        message: String,
        type: String,
        schoolName: String?,
        referenceId: String?
    ) {
        val uid = requireUserId()
        val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val payload = mapOf<String, Any?>(
            "userId" to uid,
            "senderName" to senderName.take(120),
            "targetAudience" to targetAudience,
            "beoZone" to beoZone.ifBlank { "ALL" },
            "assignedBeoEmail" to assignedBeoEmail.trim().lowercase().take(150),
            "title" to title.take(200),
            "message" to message.take(1500),
            "type" to type,
            "schoolName" to schoolName?.take(200),
            "referenceId" to referenceId?.take(128),
            "createdAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null } as Map<String, Any>
        db.collection("notifications").document(notifId).set(payload).await()
    }
}
