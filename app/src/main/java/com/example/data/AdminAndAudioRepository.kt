package com.example.data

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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class AdminAndAudioRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun currentEmailLower(): String =
        auth.currentUser?.email?.trim()?.lowercase().orEmpty()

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

    // --- ADMIN ROLE RECORD & BLOCK ZONE CONFIG ---

    fun observeOwnAdminRecord(uid: String): Flow<AdminRecord?> = flow {
        val currentUid = requireUserId()
        val path = "admins/$uid"
        emitAll(
            db.collection("admins").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(AdminRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(OperationType.GET, path, currentUid)
        )
    }

    fun observeBlockZoneConfig(): Flow<BlockZoneConfig> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("block_config")
                .whereEqualTo("visibility", "BLOCK_PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(BlockZoneConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .firstOrNull()
                        ?: BlockZoneConfig(id = "zones")
                }
                .logFirestoreErrors(OperationType.LIST, "block_config", uid)
        )
    }

    suspend fun saveBlockZoneConfig(
        beo1Name: String,
        beo1Email: String,
        beo1ZoneLabel: String,
        beo2Name: String,
        beo2Email: String,
        beo2ZoneLabel: String,
        existingSchools: List<School>
    ): Result<Unit> {
        val path = "block_config/zones"
        return try {
            val uid = requireUserId()
            val cleanB1Email = beo1Email.trim().lowercase().take(150)
            val cleanB2Email = beo2Email.trim().lowercase().take(150)
            val ref = db.collection("block_config").document("zones")
            val snap = ref.get().await()

            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "beo1Name" to beo1Name.trim().ifBlank { "BEO-1 Officer (Schools 1–50)" }.take(120),
                        "beo1Email" to cleanB1Email,
                        "beo1ZoneLabel" to beo1ZoneLabel.trim().ifBlank { "BEO-1 (பள்ளிகள் 1–50)" }.take(120),
                        "beo2Name" to beo2Name.trim().ifBlank { "BEO-2 Officer (Schools 51–100)" }.take(120),
                        "beo2Email" to cleanB2Email,
                        "beo2ZoneLabel" to beo2ZoneLabel.trim().ifBlank { "BEO-2 (பள்ளிகள் 51–100)" }.take(120),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "beo1Name" to beo1Name.trim().ifBlank { "BEO-1 Officer (Schools 1–50)" }.take(120),
                        "beo1Email" to cleanB1Email,
                        "beo1ZoneLabel" to beo1ZoneLabel.trim().ifBlank { "BEO-1 (பள்ளிகள் 1–50)" }.take(120),
                        "beo2Name" to beo2Name.trim().ifBlank { "BEO-2 Officer (Schools 51–100)" }.take(120),
                        "beo2Email" to cleanB2Email,
                        "beo2ZoneLabel" to beo2ZoneLabel.trim().ifBlank { "BEO-2 (பள்ளிகள் 51–100)" }.take(120),
                        "visibility" to "BLOCK_PUBLIC",
                        "ownerId" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Sync assignedBeoEmail on existing schools so BEO-1 & BEO-2 see their 50 schools seamlessly
            if (existingSchools.isNotEmpty()) {
                val batch = db.batch()
                existingSchools.forEach { school ->
                    val targetEmail = if (school.beoZone == "BEO_2") cleanB2Email else cleanB1Email
                    if (school.assignedBeoEmail != targetEmail && school.id.isNotBlank()) {
                        batch.update(
                            db.collection("schools").document(school.id),
                            mapOf(
                                "assignedBeoEmail" to targetEmail,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                batch.commit().await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- MANAGED USERS & APPROVAL WORKFLOW ---

    fun observeManagedUsers(effectiveRole: UserRole): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        val myEmail = currentEmailLower()
        val query = when {
            effectiveRole == UserRole.MAIN_ADMIN && auth.currentUser?.isBootstrappedBeo() == true -> {
                db.collection("users")
            }
            effectiveRole == UserRole.BEO_1 || effectiveRole == UserRole.BEO_2 -> {
                if (myEmail.isBlank()) {
                    emit(emptyList())
                    return@flow
                }
                db.collection("users").whereEqualTo("assignedBeoEmail", myEmail)
            }
            else -> {
                emit(emptyList())
                return@flow
            }
        }

        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "users", uid)
        )
    }

    suspend fun approveOrRejectUser(
        targetUser: UserProfile,
        newStatus: ApprovalStatus,
        assignRole: UserRole?,
        approverRole: UserRole,
        zoneConfig: BlockZoneConfig
    ): Result<Unit> {
        val path = "users/${targetUser.userId}"
        return try {
            val approverUid = requireUserId()
            val userRef = db.collection("users").document(targetUser.userId)

            if (approverRole == UserRole.MAIN_ADMIN) {
                val finalRole = assignRole ?: UserRole.fromRaw(targetUser.role)
                val finalZone = when (finalRole) {
                    UserRole.MAIN_ADMIN -> "ALL"
                    UserRole.BEO_1 -> "BEO_1"
                    UserRole.BEO_2 -> "BEO_2"
                    UserRole.TEACHER -> targetUser.beoZone.ifBlank { "BEO_1" }
                }
                val finalBeoEmail = when (finalZone) {
                    "BEO_1" -> zoneConfig.beo1Email.trim().lowercase()
                    "BEO_2" -> zoneConfig.beo2Email.trim().lowercase()
                    else -> ""
                }

                userRef.update(
                    mapOf(
                        "role" to finalRole.name,
                        "approvalStatus" to newStatus.name,
                        "beoZone" to finalZone,
                        "assignedBeoEmail" to finalBeoEmail,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                // If promoting to BEO_1, BEO_2, or MAIN_ADMIN and APPROVED, write /admins/{targetUid}
                val adminRef = db.collection("admins").document(targetUser.userId)
                if (newStatus == ApprovalStatus.APPROVED && finalRole.isAdmin) {
                    // Fetch target user's private email if available
                    val privSnap = runCatching {
                        userRef.collection("private").document("info").get().await()
                    }.getOrNull()
                    val userEmail = privSnap?.getString("email")?.trim()?.lowercase()
                        ?.ifBlank { "${targetUser.schoolCode.lowercase()}@kalviconnect.local" }
                        ?: "${targetUser.schoolCode.lowercase()}@kalviconnect.local"

                    val existingAdmin = adminRef.get().await()
                    if (existingAdmin.exists()) {
                        adminRef.update(
                            mapOf(
                                "email" to userEmail.take(150),
                                "role" to finalRole.name,
                                "beoZone" to finalZone,
                                "grantedBy" to approverUid
                            )
                        ).await()
                    } else {
                        adminRef.set(
                            mapOf(
                                "userId" to targetUser.userId,
                                "email" to userEmail.take(150),
                                "role" to finalRole.name,
                                "beoZone" to finalZone,
                                "grantedBy" to approverUid,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                } else if (finalRole == UserRole.TEACHER || newStatus == ApprovalStatus.REJECTED) {
                    runCatching {
                        val existingAdmin = adminRef.get().await()
                        if (existingAdmin.exists()) {
                            adminRef.delete().await()
                        }
                    }
                }
            } else {
                // BEO_1 or BEO_2 approving/rejecting a TEACHER in their own 50-school zone
                userRef.update(
                    mapOf(
                        "approvalStatus" to newStatus.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSchoolPermanentNo(
        school: School,
        newPermanentNo: String,
        newBeoZone: String,
        zoneConfig: BlockZoneConfig
    ): Result<Unit> {
        val path = "schools/${school.id}"
        return try {
            requireUserId()
            val cleanNo = newPermanentNo.trim().uppercase().take(40)
            require(cleanNo.length >= 2) { "Permanent school number must be at least 2 characters" }
            val assignedEmail = zoneConfig.emailForZone(newBeoZone)
            db.collection("schools").document(school.id).update(
                mapOf(
                    "permanentSchoolNo" to cleanNo,
                    "beoZone" to newBeoZone,
                    "assignedBeoEmail" to assignedEmail,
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

    // --- FREE 4-HOUR AUDIO MEET WITH ADMIN CONTROLS ---

    fun observeAudioMeets(): Flow<List<AudioMeetRoom>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("audio_meets")
                .whereEqualTo("audience", "ALL_SCHOOLS")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AudioMeetRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "audio_meets", uid)
        )
    }

    fun observeAudioParticipants(): Flow<List<AudioMeetParticipant>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("audio_meet_participants")
                .whereEqualTo("audience", "ALL_SCHOOLS")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AudioMeetParticipant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<AudioMeetParticipant> { it.handRaised }
                                .thenBy { it.fullName }
                        )
                }
                .logFirestoreErrors(OperationType.LIST, "audio_meet_participants", uid)
        )
    }

    suspend fun createAudioMeet(
        hostName: String,
        hostRole: UserRole,
        beoZone: String,
        title: String,
        agenda: String,
        maxDurationMinutes: Long,
        customJoinUrl: String,
        zoneConfig: BlockZoneConfig
    ): Result<String> {
        val docId = "audio_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "audio_meets/$docId"
        return try {
            val uid = requireUserId()
            require(title.trim().length >= 2) { "Meeting title is required" }
            val codeSuffix = UUID.randomUUID().toString().replace("-", "").take(8).uppercase()
            val roomCode = "KALVI-${beoZone.replace("_", "")}-$codeSuffix".take(40)
            // Free, no-account WebRTC audio-only discussion bridge (up to 4 hours)
            val resolvedJoinUrl = customJoinUrl.trim().takeIf { it.startsWith("http") }?.take(500)
                ?: "https://meet.ffmuc.net/KalviConnect_$roomCode#config.startAudioOnly=true&config.startWithVideoMuted=true&config.prejoinPageEnabled=false"

            val payload = mapOf(
                "hostId" to uid,
                "hostName" to hostName.trim().ifBlank { "BEO Office" }.take(120),
                "hostRole" to if (hostRole.isAdmin) hostRole.name else "MAIN_ADMIN",
                "beoZone" to beoZone,
                "title" to title.trim().take(200),
                "agenda" to agenda.trim().ifBlank { title.trim() }.take(2000),
                "roomCode" to roomCode,
                "joinUrl" to resolvedJoinUrl,
                "maxDurationMinutes" to maxDurationMinutes.coerceIn(15L, 240L),
                "status" to "LIVE",
                "allMuted" to false,
                "roomLocked" to false,
                "allowUnmute" to true,
                "audience" to "ALL_SCHOOLS",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("audio_meets").document(docId).set(payload).await()

            // Immediately notify all teachers / zone schools about the live 4-hour audio meet
            val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            db.collection("notifications").document(notifId).set(
                mapOf(
                    "userId" to uid,
                    "senderName" to hostName.trim().ifBlank { "BEO Office" }.take(120),
                    "targetAudience" to "ALL_SCHOOLS",
                    "beoZone" to beoZone,
                    "assignedBeoEmail" to zoneConfig.emailForZone(beoZone),
                    "title" to "Live Audio Meet (${maxDurationMinutes / 60}h): ${title.trim().take(120)}",
                    "message" to "Room $roomCode • ${agenda.trim().take(180)}",
                    "type" to "AUDIO_MEET",
                    "schoolName" to hostName.trim().take(120),
                    "referenceId" to docId,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAudioMeetControls(
        meetId: String,
        allMuted: Boolean,
        roomLocked: Boolean,
        allowUnmute: Boolean,
        status: String
    ): Result<Unit> {
        val path = "audio_meets/$meetId"
        return try {
            requireUserId()
            db.collection("audio_meets").document(meetId).update(
                mapOf(
                    "allMuted" to allMuted,
                    "roomLocked" to roomLocked,
                    "allowUnmute" to allowUnmute,
                    "status" to status,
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

    suspend fun joinAudioMeet(
        meet: AudioMeetRoom,
        profile: UserProfile,
        effectiveRole: UserRole
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docId = "${meet.id}_${uid}".replace(Regex("[^a-zA-Z0-9_-]"), "").take(128)
        val path = "audio_meet_participants/$docId"
        return try {
            val ref = db.collection("audio_meet_participants").document(docId)
            val snap = ref.get().await()
            val startMuted = meet.allMuted && !effectiveRole.isAdmin
            if (snap.exists()) {
                val existingKicked = snap.getBoolean("kicked") == true
                if (existingKicked && !effectiveRole.isAdmin) {
                    return Result.failure(IllegalStateException("Removed from this room by Admin"))
                }
                ref.update(
                    mapOf(
                        "muted" to startMuted,
                        "handRaised" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "meetId" to meet.id,
                        "userId" to uid,
                        "fullName" to profile.fullName.ifBlank { "Participant" }.take(120),
                        "schoolCode" to profile.schoolCode.ifBlank { "OFFICE" }.take(30),
                        "schoolName" to profile.schoolName.ifBlank { "Block Office" }.take(200),
                        "role" to effectiveRole.name,
                        "muted" to startMuted,
                        "handRaised" to false,
                        "kicked" to false,
                        "audience" to "ALL_SCHOOLS",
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

    suspend fun leaveAudioMeet(meetId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docId = "${meetId}_${uid}".replace(Regex("[^a-zA-Z0-9_-]"), "").take(128)
        val path = "audio_meet_participants/$docId"
        return try {
            db.collection("audio_meet_participants").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSelfAudioState(
        participantId: String,
        muted: Boolean,
        handRaised: Boolean
    ): Result<Unit> {
        val path = "audio_meet_participants/$participantId"
        return try {
            requireUserId()
            db.collection("audio_meet_participants").document(participantId).update(
                mapOf(
                    "muted" to muted,
                    "handRaised" to handRaised,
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

    suspend fun adminControlParticipant(
        participantId: String,
        muted: Boolean,
        handRaised: Boolean,
        kicked: Boolean
    ): Result<Unit> {
        val path = "audio_meet_participants/$participantId"
        return try {
            requireUserId()
            db.collection("audio_meet_participants").document(participantId).update(
                mapOf(
                    "muted" to muted,
                    "handRaised" to handRaised,
                    "kicked" to kicked,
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
}
