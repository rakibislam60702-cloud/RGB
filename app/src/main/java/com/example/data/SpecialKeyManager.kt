package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.compose.runtime.Immutable
import com.example.security.InstallationIdentityManager
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.MutableData
import com.google.firebase.database.ServerValue
import com.google.firebase.database.Transaction
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import kotlin.coroutines.resume

enum class SpecialKeyStatus(val wireValue: String, val displayLabel: String) {
    UNUSED("unused", "Unused"),
    ACTIVE("active", "Active"),
    REVOKED("revoked", "Revoked"),
    BLOCKED("blocked", "Blocked");

    companion object {
        fun fromWire(raw: String?): SpecialKeyStatus =
            entries.firstOrNull { it.wireValue.equals(raw?.trim(), ignoreCase = true) }
                ?: if (raw.equals("activated", ignoreCase = true)) ACTIVE else REVOKED
    }
}

enum class SpecialKeyActivationStatus(val wireValue: String) {
    SUCCESS("SUCCESS"),
    INVALID_KEY("INVALID_KEY"),
    ALREADY_USED("ALREADY_USED"),
    REVOKED("REVOKED"),
    BLOCKED("BLOCKED"),
    LOCKED_OUT("LOCKED_OUT"),
    AUTH_ERROR("AUTH_ERROR"),
    SERVER_ERROR("SERVER_ERROR")
}

/**
 * Server-enforced brute-force attempt guard stored at `/special_key_attempts/{guardKey}`.
 * All timestamps use Firebase Realtime Database server time (`ServerValue.TIMESTAMP` / `now`).
 */
@Immutable
data class SpecialKeyAttemptRecord(
    val guardKey: String,
    val failedAttempts: Int = 0,
    val lockoutStartedAtMs: Long = 0L,
    val lastAttemptAtMs: Long = 0L,
    val lastResult: String = "none",
    val lastUid: String = "",
    val updatedAtMs: Long = 0L
) {
    fun lockedUntilMs(): Long =
        if (failedAttempts >= SpecialKeyManager.MAX_FAILED_ATTEMPTS && lockoutStartedAtMs > 0L) {
            lockoutStartedAtMs + SpecialKeyManager.LOCKOUT_DURATION_MS
        } else {
            0L
        }

    fun isLockoutActive(serverNowMs: Long): Boolean {
        val until = lockedUntilMs()
        return until > 0L && serverNowMs < until
    }

    fun isLockoutExpired(serverNowMs: Long): Boolean {
        val until = lockedUntilMs()
        return until > 0L && serverNowMs >= until
    }

    fun remainingLockoutMs(serverNowMs: Long): Long =
        (lockedUntilMs() - serverNowMs).coerceAtLeast(0L)

    fun remainingAttempts(serverNowMs: Long): Int = when {
        isLockoutExpired(serverNowMs) -> SpecialKeyManager.MAX_FAILED_ATTEMPTS
        isLockoutActive(serverNowMs) -> 0
        else -> (SpecialKeyManager.MAX_FAILED_ATTEMPTS - failedAttempts).coerceIn(0, SpecialKeyManager.MAX_FAILED_ATTEMPTS)
    }

    companion object {
        const val FIELD_GUARD_KEY = "guardKey"
        const val FIELD_FAILED_ATTEMPTS = "failedAttempts"
        const val FIELD_LOCKOUT_STARTED_AT_MS = "lockoutStartedAtMs"
        const val FIELD_LAST_ATTEMPT_AT_MS = "lastAttemptAtMs"
        const val FIELD_LAST_RESULT = "lastResult"
        const val FIELD_LAST_UID = "lastUid"
        const val FIELD_UPDATED_AT_MS = "updatedAtMs"

        const val RESULT_NONE = "none"
        const val RESULT_FAILED = "failed"
        const val RESULT_LOCKED = "locked"
        const val RESULT_RESET_EXPIRED = "reset_expired"
        const val RESULT_SUCCESS = "success"
    }
}

/**
 * Authoritative Realtime Database record at `/special_keys/{keyHash}`.
 * Contains ONLY the exact allowed fields validated by `database.rules.json`.
 */
@Immutable
data class SpecialKeyRecord(
    val keyHash: String,
    val status: SpecialKeyStatus,
    val createdAt: Long = 0L,
    val createdBy: String = "",
    val claimedByUid: String = "",
    val installationId: String = "",
    val activatedAt: Long = 0L,
    val revokedAt: Long = 0L,
    /**
     * Populated ONLY in memory at generation time so the Admin can copy it once.
     * Raw Special Keys are NEVER written to Firebase Realtime Database.
     */
    val rawKeyOnceOnly: String = ""
) {
    val isClaimedActive: Boolean
        get() = status == SpecialKeyStatus.ACTIVE && claimedByUid.isNotBlank()

    val keySuffixPreview: String
        get() = keyHash.takeLast(6).uppercase(Locale.US)

    val displayKey: String
        get() = if (rawKeyOnceOnly.isNotBlank()) {
            rawKeyOnceOnly
        } else {
            "SHA256-•••${keySuffixPreview.ifBlank { "••••••" }}"
        }

    fun toDatabaseMap(useServerTimestampForCreate: Boolean = false): Map<String, Any> = hashMapOf(
        FIELD_KEY_HASH to keyHash,
        FIELD_STATUS to status.wireValue,
        FIELD_CREATED_AT to if (useServerTimestampForCreate) ServerValue.TIMESTAMP else createdAt,
        FIELD_CREATED_BY to createdBy,
        FIELD_CLAIMED_BY_UID to claimedByUid,
        FIELD_INSTALLATION_ID to installationId,
        FIELD_ACTIVATED_AT to activatedAt,
        FIELD_REVOKED_AT to revokedAt
    )

    companion object {
        const val FIELD_KEY_HASH = "keyHash"
        const val FIELD_STATUS = "status"
        const val FIELD_CREATED_AT = "createdAt"
        const val FIELD_CREATED_BY = "createdBy"
        const val FIELD_CLAIMED_BY_UID = "claimedByUid"
        const val FIELD_INSTALLATION_ID = "installationId"
        const val FIELD_ACTIVATED_AT = "activatedAt"
        const val FIELD_REVOKED_AT = "revokedAt"
    }
}

@Immutable
data class SpecialEntitlementUiState(
    val isAdFreeActive: Boolean = false,
    val installDeviceId: String = "",
    val authUid: String = "",
    val activeKeyHashPrefix: String = "",
    val status: String = "none",
    val lastVerifiedAtMs: Long = 0L,
    val isVerifying: Boolean = false,
    val lastMessage: String? = null,
    val isAuthorizedAdmin: Boolean = false,
    val hasHardwareKeystore: Boolean = false,
    val failedAttempts: Int = 0,
    val remainingAttempts: Int = SpecialKeyManager.MAX_FAILED_ATTEMPTS,
    val maxAttempts: Int = SpecialKeyManager.MAX_FAILED_ATTEMPTS,
    val isLockedOut: Boolean = false,
    val lockedUntilServerMs: Long = 0L,
    val serverClockOffsetMs: Long = 0L,
    val isAttemptStatusLoaded: Boolean = false
)

sealed class SpecialKeyActivationResult(val status: SpecialKeyActivationStatus) {
    data class Success(
        val record: SpecialKeyRecord,
        val title: String = SpecialKeyManager.SUCCESS_TITLE,
        val message: String = SpecialKeyManager.SUCCESS_DESC,
        val alreadyActiveOnThisInstallation: Boolean = false
    ) : SpecialKeyActivationResult(SpecialKeyActivationStatus.SUCCESS)

    data class InvalidKey(
        val message: String = SpecialKeyManager.ERROR_INVALID_KEY,
        val remainingAttempts: Int = SpecialKeyManager.MAX_FAILED_ATTEMPTS
    ) : SpecialKeyActivationResult(SpecialKeyActivationStatus.INVALID_KEY)

    data class AlreadyClaimedByAnother(
        val message: String = SpecialKeyManager.ERROR_ALREADY_BOUND,
        val remainingAttempts: Int = SpecialKeyManager.MAX_FAILED_ATTEMPTS
    ) : SpecialKeyActivationResult(SpecialKeyActivationStatus.ALREADY_USED)

    data class Revoked(
        val message: String = SpecialKeyManager.ERROR_REVOKED,
        val remainingAttempts: Int = SpecialKeyManager.MAX_FAILED_ATTEMPTS
    ) : SpecialKeyActivationResult(SpecialKeyActivationStatus.REVOKED)

    data class Blocked(
        val message: String = SpecialKeyManager.ERROR_BLOCKED,
        val remainingAttempts: Int = SpecialKeyManager.MAX_FAILED_ATTEMPTS
    ) : SpecialKeyActivationResult(SpecialKeyActivationStatus.BLOCKED)

    data class LockedOut(
        val remainingMs: Long,
        val lockedUntilServerMs: Long,
        val message: String = SpecialKeyManager.buildLockoutMessage(remainingMs)
    ) : SpecialKeyActivationResult(SpecialKeyActivationStatus.LOCKED_OUT)

    data class AuthError(
        val message: String = SpecialKeyManager.ERROR_AUTH
    ) : SpecialKeyActivationResult(SpecialKeyActivationStatus.AUTH_ERROR)

    data class ServerError(
        val message: String = SpecialKeyManager.ERROR_SERVER
    ) : SpecialKeyActivationResult(SpecialKeyActivationStatus.SERVER_ERROR)
}

interface SpecialKeyBackend {
    suspend fun claimKeyAtomically(
        keyHash: String,
        uid: String,
        installationId: String,
        nowMs: Long
    ): SpecialKeyActivationResult

    suspend fun fetchKeyRecord(keyHash: String): Result<SpecialKeyRecord?>

    suspend fun createKeyRecords(
        records: List<SpecialKeyRecord>,
        adminUid: String
    ): Result<List<SpecialKeyRecord>>

    suspend fun listKeysForAdmin(): Result<List<SpecialKeyRecord>>

    suspend fun updateKeyStatusForAdmin(
        keyHash: String,
        newStatus: SpecialKeyStatus,
        nowMs: Long
    ): Result<SpecialKeyRecord>

    suspend fun isAdminUidAllowed(uid: String): Boolean

    suspend fun fetchServerTimeMs(): Result<Long>

    suspend fun fetchAttemptGuardRecord(guardKey: String): Result<SpecialKeyAttemptRecord?>

    suspend fun recordFailedAttemptAtomically(
        guardKey: String,
        uid: String,
        serverNowMs: Long
    ): Result<SpecialKeyAttemptRecord>

    suspend fun resetAttemptGuardOnExpiredLockout(
        guardKey: String,
        uid: String
    ): Result<SpecialKeyAttemptRecord>

    suspend fun resetAttemptGuardOnSuccess(
        guardKey: String,
        uid: String
    ): Result<SpecialKeyAttemptRecord>

    fun observeKeyRecord(
        keyHash: String,
        onChanged: (SpecialKeyRecord?) -> Unit,
        onDeniedOrError: () -> Unit
    ): () -> Unit = { }
}

/**
 * Spark-plan Firebase Realtime Database backend for the existing database:
 * `https://rakib-ai-keyboard-default-rtdb.firebaseio.com/`
 *
 * - Zero Cloud Functions, zero Cloud Run, zero paid backend required.
 * - Security enforced by `database.rules.json` using the fixed Admin Firebase UID.
 * - Uses atomic RTDB `runTransaction()` on `/special_keys/{keyHash}` so two UIDs
 *   cannot claim the same key simultaneously.
 */
class RealtimeDatabaseSpecialKeyBackend(
    private val context: Context,
    private val databaseUrl: String = FirebaseRemoteManager.DATABASE_URL,
    private val injectedDatabase: FirebaseDatabase? = null
) : SpecialKeyBackend {

    private val database: FirebaseDatabase? by lazy {
        injectedDatabase ?: runCatching {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
            FirebaseDatabase.getInstance(databaseUrl)
        }.onFailure { err ->
            Log.w(TAG, "RTDB init failed: ${err.message}")
        }.getOrNull()
    }

    private fun keysRef(): DatabaseReference? = database?.getReference(NODE_SPECIAL_KEYS)

    private fun attemptsRef(): DatabaseReference? = database?.getReference(NODE_SPECIAL_KEY_ATTEMPTS)

    override suspend fun claimKeyAtomically(
        keyHash: String,
        uid: String,
        installationId: String,
        nowMs: Long
    ): SpecialKeyActivationResult = withContext(Dispatchers.IO) {
        val ref = keysRef()?.child(keyHash)
            ?: return@withContext SpecialKeyActivationResult.ServerError()

        // Step 1: Read ONLY the single matching hash record first (never list the collection).
        // Under strict RTDB rules, reading a non-existent or foreign-claimed hash returns PERMISSION_DENIED.
        val preCheck = try {
            ref.get().await()
        } catch (err: Exception) {
            val msg = err.message.orEmpty()
            return@withContext if (msg.contains("permission", ignoreCase = true)) {
                SpecialKeyActivationResult.InvalidKey()
            } else {
                Log.w(TAG, "claimKeyAtomically preCheck failed: $msg")
                SpecialKeyActivationResult.ServerError()
            }
        }

        if (!preCheck.exists()) {
            return@withContext SpecialKeyActivationResult.InvalidKey()
        }

        val initialRecord = parseRecord(keyHash, preCheck)
        when (initialRecord.status) {
            SpecialKeyStatus.REVOKED -> return@withContext SpecialKeyActivationResult.Revoked()
            SpecialKeyStatus.BLOCKED -> return@withContext SpecialKeyActivationResult.Blocked()
            SpecialKeyStatus.ACTIVE -> {
                return@withContext if (initialRecord.claimedByUid == uid) {
                    SpecialKeyActivationResult.Success(
                        record = initialRecord,
                        alreadyActiveOnThisInstallation = true
                    )
                } else {
                    SpecialKeyActivationResult.AlreadyClaimedByAnother()
                }
            }
            SpecialKeyStatus.UNUSED -> Unit
        }

        // Step 2: Atomic RTDB transaction to prevent simultaneous claims by two UIDs.
        suspendCancellableCoroutine { cont ->
            var conflictOutcome: SpecialKeyActivationResult? = null
            ref.runTransaction(object : Transaction.Handler {
                override fun doTransaction(currentData: MutableData): Transaction.Result {
                    val map = currentData.value as? Map<*, *>
                        ?: return Transaction.abort()

                    val currentStatus = SpecialKeyStatus.fromWire(map[SpecialKeyRecord.FIELD_STATUS] as? String)
                    val currentOwner = (map[SpecialKeyRecord.FIELD_CLAIMED_BY_UID] as? String).orEmpty()

                    when (currentStatus) {
                        SpecialKeyStatus.REVOKED -> {
                            conflictOutcome = SpecialKeyActivationResult.Revoked()
                            return Transaction.abort()
                        }
                        SpecialKeyStatus.BLOCKED -> {
                            conflictOutcome = SpecialKeyActivationResult.Blocked()
                            return Transaction.abort()
                        }
                        SpecialKeyStatus.ACTIVE -> {
                            conflictOutcome = if (currentOwner == uid) {
                                SpecialKeyActivationResult.Success(
                                    record = parseMap(keyHash, map),
                                    alreadyActiveOnThisInstallation = true
                                )
                            } else {
                                SpecialKeyActivationResult.AlreadyClaimedByAnother()
                            }
                            return Transaction.abort()
                        }
                        SpecialKeyStatus.UNUSED -> {
                            // Preserve immutable fields (keyHash, createdAt, createdBy, revokedAt).
                            val updated = hashMapOf<String, Any>(
                                SpecialKeyRecord.FIELD_KEY_HASH to (map[SpecialKeyRecord.FIELD_KEY_HASH] as? String ?: keyHash),
                                SpecialKeyRecord.FIELD_STATUS to SpecialKeyStatus.ACTIVE.wireValue,
                                SpecialKeyRecord.FIELD_CREATED_AT to ((map[SpecialKeyRecord.FIELD_CREATED_AT] as? Number)?.toLong() ?: 0L),
                                SpecialKeyRecord.FIELD_CREATED_BY to (map[SpecialKeyRecord.FIELD_CREATED_BY] as? String).orEmpty(),
                                SpecialKeyRecord.FIELD_CLAIMED_BY_UID to uid,
                                SpecialKeyRecord.FIELD_INSTALLATION_ID to installationId,
                                SpecialKeyRecord.FIELD_ACTIVATED_AT to ServerValue.TIMESTAMP,
                                SpecialKeyRecord.FIELD_REVOKED_AT to ((map[SpecialKeyRecord.FIELD_REVOKED_AT] as? Number)?.toLong() ?: 0L)
                            )
                            currentData.value = updated
                            return Transaction.success(currentData)
                        }
                    }
                }

                override fun onComplete(
                    error: DatabaseError?,
                    committed: Boolean,
                    snapshot: DataSnapshot?
                ) {
                    if (!cont.isActive) return
                    when {
                        conflictOutcome != null -> cont.resume(conflictOutcome!!)
                        committed && snapshot != null && snapshot.exists() -> {
                            cont.resume(
                                SpecialKeyActivationResult.Success(
                                    record = parseRecord(keyHash, snapshot),
                                    alreadyActiveOnThisInstallation = false
                                )
                            )
                        }
                        error != null -> {
                            val isPerm = error.code == DatabaseError.PERMISSION_DENIED
                            Log.w(TAG, "claimKeyAtomically aborted: ${error.code} ${error.message}")
                            cont.resume(
                                if (isPerm) {
                                    SpecialKeyActivationResult.AlreadyClaimedByAnother()
                                } else {
                                    SpecialKeyActivationResult.ServerError()
                                }
                            )
                        }
                        else -> cont.resume(SpecialKeyActivationResult.AlreadyClaimedByAnother())
                    }
                }
            })
        }
    }

    override suspend fun fetchKeyRecord(keyHash: String): Result<SpecialKeyRecord?> =
        withContext(Dispatchers.IO) {
            val ref = keysRef()?.child(keyHash)
                ?: return@withContext Result.failure(IllegalStateException("Realtime Database unavailable."))
            runCatching {
                val snap = ref.get().await()
                if (!snap.exists()) null else parseRecord(keyHash, snap)
            }
        }

    override suspend fun createKeyRecords(
        records: List<SpecialKeyRecord>,
        adminUid: String
    ): Result<List<SpecialKeyRecord>> = withContext(Dispatchers.IO) {
        val root = keysRef()
            ?: return@withContext Result.failure(IllegalStateException("Realtime Database unavailable."))
        runCatching {
            val multiUpdate = HashMap<String, Any>(records.size)
            val createdList = ArrayList<SpecialKeyRecord>(records.size)
            for (rec in records) {
                val clean = rec.copy(
                    status = SpecialKeyStatus.UNUSED,
                    createdBy = adminUid,
                    claimedByUid = "",
                    installationId = "",
                    activatedAt = 0L,
                    revokedAt = 0L
                )
                // Raw key is NEVER included in database map!
                multiUpdate[clean.keyHash] = clean.toDatabaseMap(useServerTimestampForCreate = true)
                createdList.add(clean)
            }
            root.updateChildren(multiUpdate).await()
            createdList
        }
    }

    override suspend fun listKeysForAdmin(): Result<List<SpecialKeyRecord>> =
        withContext(Dispatchers.IO) {
            val root = keysRef()
                ?: return@withContext Result.failure(IllegalStateException("Realtime Database unavailable."))
            runCatching {
                val snap = root.get().await()
                snap.children.mapNotNull { child ->
                    val hash = child.key ?: return@mapNotNull null
                    parseRecord(hash, child)
                }.sortedByDescending { it.createdAt }
            }
        }

    override suspend fun updateKeyStatusForAdmin(
        keyHash: String,
        newStatus: SpecialKeyStatus,
        nowMs: Long
    ): Result<SpecialKeyRecord> = withContext(Dispatchers.IO) {
        val ref = keysRef()?.child(keyHash)
            ?: return@withContext Result.failure(IllegalStateException("Realtime Database unavailable."))
        runCatching {
            val snap = ref.get().await()
            if (!snap.exists()) throw IllegalStateException("Special Key not found.")
            val updates = hashMapOf<String, Any>(
                SpecialKeyRecord.FIELD_STATUS to newStatus.wireValue
            )
            if (newStatus == SpecialKeyStatus.REVOKED || newStatus == SpecialKeyStatus.BLOCKED) {
                updates[SpecialKeyRecord.FIELD_REVOKED_AT] = ServerValue.TIMESTAMP
            }
            ref.updateChildren(updates).await()
            parseRecord(keyHash, snap).copy(
                status = newStatus,
                revokedAt = if (newStatus == SpecialKeyStatus.REVOKED || newStatus == SpecialKeyStatus.BLOCKED) nowMs else 0L
            )
        }
    }

    override suspend fun isAdminUidAllowed(uid: String): Boolean = withContext(Dispatchers.IO) {
        if (uid.isBlank()) return@withContext false
        val db = database ?: return@withContext false
        runCatching {
            val snap = db.getReference(NODE_SPECIAL_KEY_ADMINS).child(uid).get().await()
            snap.getValue(Boolean::class.java) == true
        }.getOrDefault(false)
    }

    override fun observeKeyRecord(
        keyHash: String,
        onChanged: (SpecialKeyRecord?) -> Unit,
        onDeniedOrError: () -> Unit
    ): () -> Unit {
        val ref = keysRef()?.child(keyHash) ?: return {}
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists()) {
                    onChanged(null)
                } else {
                    onChanged(parseRecord(keyHash, snapshot))
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Log.w(TAG, "observeKeyRecord cancelled: ${error.code}")
                onDeniedOrError()
            }
        }
        ref.addValueEventListener(listener)
        return { runCatching { ref.removeEventListener(listener) } }
    }

    override suspend fun fetchServerTimeMs(): Result<Long> = withContext(Dispatchers.IO) {
        val db = database ?: return@withContext Result.failure(IllegalStateException("Realtime Database unavailable."))
        runCatching {
            val offsetSnap = db.getReference(".info/serverTimeOffset").get().await()
            val offsetMs = (offsetSnap.value as? Number)?.toLong()
                ?: throw IllegalStateException("Server clock offset unavailable.")
            System.currentTimeMillis() + offsetMs
        }
    }

    override suspend fun fetchAttemptGuardRecord(guardKey: String): Result<SpecialKeyAttemptRecord?> =
        withContext(Dispatchers.IO) {
            val ref = attemptsRef()?.child(guardKey)
                ?: return@withContext Result.failure(IllegalStateException("Realtime Database unavailable."))
            runCatching {
                val snap = ref.get().await()
                if (!snap.exists()) null else parseAttemptRecord(guardKey, snap)
            }
        }

    override suspend fun recordFailedAttemptAtomically(
        guardKey: String,
        uid: String,
        serverNowMs: Long
    ): Result<SpecialKeyAttemptRecord> = withContext(Dispatchers.IO) {
        val ref = attemptsRef()?.child(guardKey)
            ?: return@withContext Result.failure(IllegalStateException("Realtime Database unavailable."))

        // Prime cache with authoritative server state first so transaction sees real existing attempts.
        val existingSnap = try {
            ref.get().await()
        } catch (err: Exception) {
            return@withContext Result.failure(err)
        }
        val existingRec = if (existingSnap.exists()) parseAttemptRecord(guardKey, existingSnap) else null
        if (existingRec != null && existingRec.isLockoutActive(serverNowMs)) {
            return@withContext Result.success(existingRec)
        }

        val currentFailed = when {
            existingRec == null -> 0
            existingRec.isLockoutExpired(serverNowMs) -> 0
            else -> existingRec.failedAttempts.coerceIn(0, SpecialKeyManager.MAX_FAILED_ATTEMPTS)
        }

        val nextFailed = (currentFailed + 1).coerceAtMost(SpecialKeyManager.MAX_FAILED_ATTEMPTS)
        val isNowLocked = nextFailed >= SpecialKeyManager.MAX_FAILED_ATTEMPTS

        val payload = hashMapOf<String, Any>(
            SpecialKeyAttemptRecord.FIELD_GUARD_KEY to guardKey,
            SpecialKeyAttemptRecord.FIELD_FAILED_ATTEMPTS to nextFailed,
            SpecialKeyAttemptRecord.FIELD_LOCKOUT_STARTED_AT_MS to if (isNowLocked) ServerValue.TIMESTAMP else 0L,
            SpecialKeyAttemptRecord.FIELD_LAST_ATTEMPT_AT_MS to ServerValue.TIMESTAMP,
            SpecialKeyAttemptRecord.FIELD_LAST_RESULT to if (isNowLocked) {
                SpecialKeyAttemptRecord.RESULT_LOCKED
            } else {
                SpecialKeyAttemptRecord.RESULT_FAILED
            },
            SpecialKeyAttemptRecord.FIELD_LAST_UID to uid,
            SpecialKeyAttemptRecord.FIELD_UPDATED_AT_MS to ServerValue.TIMESTAMP
        )

        runCatching {
            ref.setValue(payload).await()
            val verifiedSnap = ref.get().await()
            if (verifiedSnap.exists()) {
                parseAttemptRecord(guardKey, verifiedSnap)
            } else {
                SpecialKeyAttemptRecord(
                    guardKey = guardKey,
                    failedAttempts = nextFailed,
                    lockoutStartedAtMs = if (isNowLocked) serverNowMs else 0L,
                    lastAttemptAtMs = serverNowMs,
                    lastResult = if (isNowLocked) SpecialKeyAttemptRecord.RESULT_LOCKED else SpecialKeyAttemptRecord.RESULT_FAILED,
                    lastUid = uid,
                    updatedAtMs = serverNowMs
                )
            }
        }
    }

    override suspend fun resetAttemptGuardOnExpiredLockout(
        guardKey: String,
        uid: String
    ): Result<SpecialKeyAttemptRecord> =
        writeAttemptReset(guardKey, uid, SpecialKeyAttemptRecord.RESULT_RESET_EXPIRED)

    override suspend fun resetAttemptGuardOnSuccess(
        guardKey: String,
        uid: String
    ): Result<SpecialKeyAttemptRecord> =
        writeAttemptReset(guardKey, uid, SpecialKeyAttemptRecord.RESULT_SUCCESS)

    private suspend fun writeAttemptReset(
        guardKey: String,
        uid: String,
        resultLabel: String
    ): Result<SpecialKeyAttemptRecord> = withContext(Dispatchers.IO) {
        val ref = attemptsRef()?.child(guardKey)
            ?: return@withContext Result.failure(IllegalStateException("Realtime Database unavailable."))
        val payload = hashMapOf<String, Any>(
            SpecialKeyAttemptRecord.FIELD_GUARD_KEY to guardKey,
            SpecialKeyAttemptRecord.FIELD_FAILED_ATTEMPTS to 0,
            SpecialKeyAttemptRecord.FIELD_LOCKOUT_STARTED_AT_MS to 0L,
            SpecialKeyAttemptRecord.FIELD_LAST_ATTEMPT_AT_MS to ServerValue.TIMESTAMP,
            SpecialKeyAttemptRecord.FIELD_LAST_RESULT to resultLabel,
            SpecialKeyAttemptRecord.FIELD_LAST_UID to uid,
            SpecialKeyAttemptRecord.FIELD_UPDATED_AT_MS to ServerValue.TIMESTAMP
        )
        runCatching {
            ref.setValue(payload).await()
            val snap = ref.get().await()
            if (snap.exists()) {
                parseAttemptRecord(guardKey, snap)
            } else {
                SpecialKeyAttemptRecord(guardKey = guardKey, failedAttempts = 0, lastResult = resultLabel, lastUid = uid)
            }
        }
    }

    private fun parseAttemptRecord(guardKey: String, snap: DataSnapshot): SpecialKeyAttemptRecord =
        SpecialKeyAttemptRecord(
            guardKey = snap.child(SpecialKeyAttemptRecord.FIELD_GUARD_KEY).getValue(String::class.java).orEmpty().ifBlank { guardKey },
            failedAttempts = ((snap.child(SpecialKeyAttemptRecord.FIELD_FAILED_ATTEMPTS).value as? Number)?.toInt() ?: 0)
                .coerceIn(0, SpecialKeyManager.MAX_FAILED_ATTEMPTS),
            lockoutStartedAtMs = (snap.child(SpecialKeyAttemptRecord.FIELD_LOCKOUT_STARTED_AT_MS).value as? Number)?.toLong() ?: 0L,
            lastAttemptAtMs = (snap.child(SpecialKeyAttemptRecord.FIELD_LAST_ATTEMPT_AT_MS).value as? Number)?.toLong() ?: 0L,
            lastResult = snap.child(SpecialKeyAttemptRecord.FIELD_LAST_RESULT).getValue(String::class.java).orEmpty().ifBlank { SpecialKeyAttemptRecord.RESULT_NONE },
            lastUid = snap.child(SpecialKeyAttemptRecord.FIELD_LAST_UID).getValue(String::class.java).orEmpty(),
            updatedAtMs = (snap.child(SpecialKeyAttemptRecord.FIELD_UPDATED_AT_MS).value as? Number)?.toLong() ?: 0L
        )

    private fun parseRecord(keyHash: String, snap: DataSnapshot): SpecialKeyRecord = SpecialKeyRecord(
        keyHash = snap.child(SpecialKeyRecord.FIELD_KEY_HASH).getValue(String::class.java).orEmpty().ifBlank { keyHash },
        status = SpecialKeyStatus.fromWire(snap.child(SpecialKeyRecord.FIELD_STATUS).getValue(String::class.java)),
        createdAt = (snap.child(SpecialKeyRecord.FIELD_CREATED_AT).value as? Number)?.toLong() ?: 0L,
        createdBy = snap.child(SpecialKeyRecord.FIELD_CREATED_BY).getValue(String::class.java).orEmpty(),
        claimedByUid = snap.child(SpecialKeyRecord.FIELD_CLAIMED_BY_UID).getValue(String::class.java).orEmpty(),
        installationId = snap.child(SpecialKeyRecord.FIELD_INSTALLATION_ID).getValue(String::class.java).orEmpty(),
        activatedAt = (snap.child(SpecialKeyRecord.FIELD_ACTIVATED_AT).value as? Number)?.toLong() ?: 0L,
        revokedAt = (snap.child(SpecialKeyRecord.FIELD_REVOKED_AT).value as? Number)?.toLong() ?: 0L
    )

    private fun parseMap(keyHash: String, map: Map<*, *>): SpecialKeyRecord = SpecialKeyRecord(
        keyHash = (map[SpecialKeyRecord.FIELD_KEY_HASH] as? String).orEmpty().ifBlank { keyHash },
        status = SpecialKeyStatus.fromWire(map[SpecialKeyRecord.FIELD_STATUS] as? String),
        createdAt = (map[SpecialKeyRecord.FIELD_CREATED_AT] as? Number)?.toLong() ?: 0L,
        createdBy = (map[SpecialKeyRecord.FIELD_CREATED_BY] as? String).orEmpty(),
        claimedByUid = (map[SpecialKeyRecord.FIELD_CLAIMED_BY_UID] as? String).orEmpty(),
        installationId = (map[SpecialKeyRecord.FIELD_INSTALLATION_ID] as? String).orEmpty(),
        activatedAt = (map[SpecialKeyRecord.FIELD_ACTIVATED_AT] as? Number)?.toLong() ?: 0L,
        revokedAt = (map[SpecialKeyRecord.FIELD_REVOKED_AT] as? Number)?.toLong() ?: 0L
    )

    companion object {
        private const val TAG = "RtdbSpecialKeyBackend"
        const val NODE_SPECIAL_KEYS = "special_keys"
        const val NODE_SPECIAL_KEY_ADMINS = "special_key_admins"
        const val NODE_SPECIAL_KEY_ATTEMPTS = "special_key_attempts"
    }
}

class SpecialKeyManager(
    context: Context,
    private val backend: SpecialKeyBackend = RealtimeDatabaseSpecialKeyBackend(context.applicationContext ?: context),
    private val identityManager: InstallationIdentityManager = InstallationIdentityManager(context.applicationContext ?: context),
    private val nowProvider: () -> Long = { System.currentTimeMillis() },
    private val currentAuthUidProvider: () -> String? = {
        runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()
    },
    private val isCurrentUserAnonymousProvider: () -> Boolean = {
        runCatching { FirebaseAuth.getInstance().currentUser?.isAnonymous == true }.getOrDefault(false)
    },
    private val ensureAnonymousAuthProvider: suspend () -> String? = {
        runCatching {
            val auth = FirebaseAuth.getInstance()
            auth.currentUser?.uid ?: auth.signInAnonymously().await().user?.uid
        }.onFailure { err ->
            Log.w(TAG, "Anonymous sign-in failed: ${err.message}")
        }.getOrNull()
    }
) {
    private val appContext: Context = context.applicationContext ?: context
    // Stores ONLY the activated key's SHA-256 hash as a lookup reference — never an editable VIP boolean!
    private val lookupPrefs: SharedPreferences =
        appContext.getSharedPreferences(LOOKUP_PREFS_NAME, Context.MODE_PRIVATE)

    val installDeviceId: String
        get() = identityManager.installationId

    val deviceGuardKey: String
        get() = identityManager.deviceGuardKey

    @Volatile
    private var liveVerifiedRecord: SpecialKeyRecord? = null

    @Volatile
    private var liveVerifiedAtMs: Long = 0L

    @Volatile
    private var liveAttemptRecord: SpecialKeyAttemptRecord? = null

    @Volatile
    private var lastServerNowMs: Long = 0L

    @Volatile
    private var lastServerClockOffsetMs: Long = 0L

    @Volatile
    private var attemptStatusLoaded: Boolean = false

    @Volatile
    private var verifiedAdminUid: String? = null

    private var activeListenerDetach: (() -> Unit)? = null
    private var observedKeyHash: String? = null

    private val _entitlementState = MutableStateFlow(buildUiState())
    val entitlementState: StateFlow<SpecialEntitlementUiState> = _entitlementState.asStateFlow()

    /**
     * Authoritative entitlement check derived strictly from the Realtime Database key record.
     * - Never trusts a local `isVIP=true` boolean.
     * - Requires `status == ACTIVE` and `claimedByUid == currentUid`.
     */
    fun isAdFreeActiveNow(nowMs: Long = nowProvider()): Boolean {
        val record = liveVerifiedRecord ?: return false
        val currentUid = currentAuthUidProvider().orEmpty()
        if (currentUid.isBlank()) return false
        return record.status == SpecialKeyStatus.ACTIVE && record.claimedByUid == currentUid
    }

    fun getSavedLookupKeyHash(): String =
        lookupPrefs.getString(KEY_LOOKUP_HASH, null)?.trim()?.lowercase(Locale.US).orEmpty()

    fun isAuthorizedAdmin(uid: String? = currentAuthUidProvider()): Boolean {
        if (uid.isNullOrBlank()) return false
        if (isCurrentUserAnonymousProvider()) return false
        return verifiedAdminUid == uid
    }

    suspend fun ensureAnonymousSession(): String? {
        val existing = currentAuthUidProvider()
        if (!existing.isNullOrBlank()) return existing
        val created = ensureAnonymousAuthProvider()
        _entitlementState.value = buildUiState()
        return created
    }

    suspend fun refreshAdminAuthorization(forceRefresh: Boolean = false): Boolean {
        val uid = currentAuthUidProvider().orEmpty()
        if (uid.isBlank() || isCurrentUserAnonymousProvider()) {
            verifiedAdminUid = null
            _entitlementState.value = buildUiState(isAdmin = false)
            return false
        }
        val allowed = runCatching { backend.isAdminUidAllowed(uid) }.getOrDefault(false)
        verifiedAdminUid = if (allowed) uid else null
        _entitlementState.value = buildUiState(isAdmin = allowed)
        return allowed
    }

    /**
     * Fetches the authoritative server clock offset and `/special_key_attempts/{deviceGuardKey}`
     * record from Firebase Realtime Database.
     * Automatically restores 2 attempts when a 24-hour lockout has expired according to server time.
     * Never writes client-only counters or falls back to untrusted device clock.
     */
    suspend fun refreshAttemptGuardStatus(): SpecialEntitlementUiState {
        val uid = ensureAnonymousSession().orEmpty()
        if (uid.isBlank()) {
            val state = buildUiState()
            _entitlementState.value = state
            return state
        }

        val serverNow = backend.fetchServerTimeMs().getOrElse {
            val state = buildUiState()
            _entitlementState.value = state
            return state
        }
        updateServerClock(serverNow)

        val recordResult = backend.fetchAttemptGuardRecord(deviceGuardKey)
        recordResult.onSuccess { fetched ->
            attemptStatusLoaded = true
            liveAttemptRecord = if (fetched != null && fetched.isLockoutExpired(serverNow)) {
                backend.resetAttemptGuardOnExpiredLockout(deviceGuardKey, uid).getOrDefault(
                    fetched.copy(
                        failedAttempts = 0,
                        lockoutStartedAtMs = 0L,
                        lastResult = SpecialKeyAttemptRecord.RESULT_RESET_EXPIRED
                    )
                )
            } else {
                fetched
            }
        }
        val updated = buildUiState()
        _entitlementState.value = updated
        return updated
    }

    suspend fun activateKey(rawKey: String): SpecialKeyActivationResult {
        val normalized = normalizeKey(rawKey)
        if (normalized.isBlank()) {
            val invalid = SpecialKeyActivationResult.InvalidKey(
                message = ERROR_INVALID_KEY,
                remainingAttempts = currentRemainingAttempts()
            )
            _entitlementState.value = buildUiState(lastMessage = invalid.message)
            return invalid
        }

        // Automatically establish Firebase Anonymous Auth for ordinary keyboard users.
        // Auth errors NEVER count as failed attempts.
        val uid = ensureAnonymousSession().orEmpty()
        if (uid.isBlank()) {
            val authErr = SpecialKeyActivationResult.AuthError()
            _entitlementState.value = buildUiState(lastMessage = authErr.message)
            return authErr
        }

        _entitlementState.value = _entitlementState.value.copy(isVerifying = true, lastMessage = null)

        // Step 1: Fetch authoritative server timestamp (network error NEVER counts as a failed attempt).
        val serverNowMs = backend.fetchServerTimeMs().getOrElse {
            val err = SpecialKeyActivationResult.ServerError()
            _entitlementState.value = buildUiState(lastMessage = err.message)
            return err
        }
        updateServerClock(serverNowMs)

        // Step 2: Check server-stored attempt guard keyed by stable hashed ANDROID_ID (survives clear data/restart).
        val guardRecord = backend.fetchAttemptGuardRecord(deviceGuardKey).getOrElse {
            val err = SpecialKeyActivationResult.ServerError()
            _entitlementState.value = buildUiState(lastMessage = err.message)
            return err
        }
        attemptStatusLoaded = true
        liveAttemptRecord = guardRecord

        if (guardRecord != null && guardRecord.isLockoutActive(serverNowMs)) {
            val remainingMs = guardRecord.remainingLockoutMs(serverNowMs)
            val locked = SpecialKeyActivationResult.LockedOut(
                remainingMs = remainingMs,
                lockedUntilServerMs = guardRecord.lockedUntilMs()
            )
            _entitlementState.value = buildUiState(lastMessage = locked.message)
            return locked
        }

        if (guardRecord != null && guardRecord.isLockoutExpired(serverNowMs)) {
            val resetRec = backend.resetAttemptGuardOnExpiredLockout(deviceGuardKey, uid).getOrElse {
                val err = SpecialKeyActivationResult.ServerError()
                _entitlementState.value = buildUiState(lastMessage = err.message)
                return err
            }
            liveAttemptRecord = resetRec
        }

        // Step 3: Non-empty malformed key counts as a failed attempt on the server.
        if (normalized.length < MIN_KEY_LENGTH) {
            return handleFailedAttemptOnServer(
                uid = uid,
                serverNowMs = serverNowMs,
                baseErrorFactory = { remaining, msg ->
                    SpecialKeyActivationResult.InvalidKey(message = msg, remainingAttempts = remaining)
                },
                baseMessage = ERROR_INVALID_KEY
            )
        }

        val keyHash = sha256Hex(normalized)
        val result = backend.claimKeyAtomically(
            keyHash = keyHash,
            uid = uid,
            installationId = installDeviceId,
            nowMs = serverNowMs
        )

        return when (result) {
            is SpecialKeyActivationResult.Success -> {
                saveLookupHash(keyHash)
                liveVerifiedRecord = result.record
                liveVerifiedAtMs = serverNowMs
                attachRealtimeObserver(keyHash)
                // Clear failed attempt count on verified activation (Lifetime VIP granted).
                liveAttemptRecord = backend.resetAttemptGuardOnSuccess(deviceGuardKey, uid).getOrNull()
                    ?: SpecialKeyAttemptRecord(
                        guardKey = deviceGuardKey,
                        failedAttempts = 0,
                        lockoutStartedAtMs = 0L,
                        lastAttemptAtMs = serverNowMs,
                        lastResult = SpecialKeyAttemptRecord.RESULT_SUCCESS,
                        lastUid = uid,
                        updatedAtMs = serverNowMs
                    )
                _entitlementState.value = buildUiState(
                    lastMessage = "${result.title} ${result.message}"
                )
                result
            }
            is SpecialKeyActivationResult.Revoked -> {
                clearVerificationState(SpecialKeyStatus.REVOKED.wireValue)
                handleFailedAttemptOnServer(
                    uid = uid,
                    serverNowMs = serverNowMs,
                    baseErrorFactory = { remaining, msg ->
                        SpecialKeyActivationResult.Revoked(message = msg, remainingAttempts = remaining)
                    },
                    baseMessage = result.message
                )
            }
            is SpecialKeyActivationResult.Blocked -> {
                clearVerificationState(SpecialKeyStatus.BLOCKED.wireValue)
                handleFailedAttemptOnServer(
                    uid = uid,
                    serverNowMs = serverNowMs,
                    baseErrorFactory = { remaining, msg ->
                        SpecialKeyActivationResult.Blocked(message = msg, remainingAttempts = remaining)
                    },
                    baseMessage = result.message
                )
            }
            is SpecialKeyActivationResult.AlreadyClaimedByAnother -> {
                handleFailedAttemptOnServer(
                    uid = uid,
                    serverNowMs = serverNowMs,
                    baseErrorFactory = { remaining, msg ->
                        SpecialKeyActivationResult.AlreadyClaimedByAnother(message = msg, remainingAttempts = remaining)
                    },
                    baseMessage = result.message
                )
            }
            is SpecialKeyActivationResult.InvalidKey -> {
                handleFailedAttemptOnServer(
                    uid = uid,
                    serverNowMs = serverNowMs,
                    baseErrorFactory = { remaining, msg ->
                        SpecialKeyActivationResult.InvalidKey(message = msg, remainingAttempts = remaining)
                    },
                    baseMessage = result.message
                )
            }
            is SpecialKeyActivationResult.LockedOut -> {
                _entitlementState.value = buildUiState(lastMessage = result.message)
                result
            }
            is SpecialKeyActivationResult.AuthError -> {
                // Auth failures NEVER count toward the 2-attempt limit.
                _entitlementState.value = buildUiState(lastMessage = result.message)
                result
            }
            is SpecialKeyActivationResult.ServerError -> {
                // Network/server errors NEVER count toward the 2-attempt limit.
                _entitlementState.value = buildUiState(lastMessage = result.message)
                result
            }
        }
    }

    private suspend fun handleFailedAttemptOnServer(
        uid: String,
        serverNowMs: Long,
        baseErrorFactory: (remaining: Int, fullMessage: String) -> SpecialKeyActivationResult,
        baseMessage: String
    ): SpecialKeyActivationResult {
        val updatedGuard = backend.recordFailedAttemptAtomically(
            guardKey = deviceGuardKey,
            uid = uid,
            serverNowMs = serverNowMs
        ).getOrElse {
            // If persisting the failure failed due to a network issue, do not lock the user falsely.
            val err = SpecialKeyActivationResult.ServerError()
            _entitlementState.value = buildUiState(lastMessage = err.message)
            return err
        }

        attemptStatusLoaded = true
        liveAttemptRecord = updatedGuard

        return if (updatedGuard.isLockoutActive(serverNowMs)) {
            val remainingMs = updatedGuard.remainingLockoutMs(serverNowMs)
            val locked = SpecialKeyActivationResult.LockedOut(
                remainingMs = remainingMs,
                lockedUntilServerMs = updatedGuard.lockedUntilMs(),
                message = "$baseMessage ${buildLockoutMessage(remainingMs)}"
            )
            _entitlementState.value = buildUiState(lastMessage = locked.message)
            locked
        } else {
            val remaining = updatedGuard.remainingAttempts(serverNowMs)
            val msg = if (remaining == 1) {
                "$baseMessage 1 attempt remaining before a 24-hour lockout."
            } else {
                "$baseMessage $remaining attempts remaining before a 24-hour lockout."
            }
            val failure = baseErrorFactory(remaining, msg)
            _entitlementState.value = buildUiState(lastMessage = msg)
            failure
        }
    }

    private fun updateServerClock(serverNowMs: Long) {
        lastServerNowMs = serverNowMs
        lastServerClockOffsetMs = serverNowMs - nowProvider()
    }

    private fun currentServerNowEstimate(): Long = nowProvider() + lastServerClockOffsetMs

    private fun currentRemainingAttempts(): Int {
        val rec = liveAttemptRecord ?: return MAX_FAILED_ATTEMPTS
        val refNow = if (lastServerNowMs > 0L) currentServerNowEstimate() else return MAX_FAILED_ATTEMPTS
        return rec.remainingAttempts(refNow)
    }

    /**
     * Always rechecks the trusted Realtime Database `/special_keys/{keyHash}` record
     * before granting ad-free access.
     */
    suspend fun refreshEntitlementFromServer(): SpecialEntitlementUiState {
        val savedHash = getSavedLookupKeyHash()
        val existingUid = currentAuthUidProvider().orEmpty()
        val adminAllowed = isAuthorizedAdmin(existingUid)

        if (savedHash.length != 64) {
            liveVerifiedRecord = null
            val state = buildUiState(isAdmin = adminAllowed)
            _entitlementState.value = state
            return state
        }

        val uid = existingUid.ifBlank { ensureAnonymousSession().orEmpty() }
        if (uid.isBlank()) {
            liveVerifiedRecord = null
            val state = buildUiState(isAdmin = false)
            _entitlementState.value = state
            return state
        }

        _entitlementState.value = _entitlementState.value.copy(isVerifying = true)
        val nowMs = nowProvider()
        val fetchResult = backend.fetchKeyRecord(savedHash)
        fetchResult.onSuccess { record ->
            if (record != null && record.status == SpecialKeyStatus.ACTIVE && record.claimedByUid == uid) {
                liveVerifiedRecord = record
                liveVerifiedAtMs = nowMs
                attachRealtimeObserver(savedHash)
            } else {
                // Revoked, blocked, deleted, or bound to another UID -> revoke ad-free immediately.
                clearVerificationState(record?.status?.wireValue ?: "none")
            }
        }.onFailure { err ->
            val msg = err.message.orEmpty()
            if (msg.contains("permission", ignoreCase = true)) {
                clearVerificationState("revoked")
            }
        }
        val updated = buildUiState(isAdmin = adminAllowed)
        _entitlementState.value = updated
        return updated
    }

    suspend fun generateKeysForAdmin(count: Int, note: String = ""): Result<List<SpecialKeyRecord>> {
        val uid = currentAuthUidProvider().orEmpty()
        if (!ensureAdminAuthorized(uid)) {
            return Result.failure(SecurityException("Authorized Admin account required."))
        }
        val safeCount = count.coerceIn(1, MAX_BATCH_SIZE)
        val nowMs = nowProvider()
        val uniqueRawKeys = LinkedHashSet<String>(safeCount)
        while (uniqueRawKeys.size < safeCount) {
            uniqueRawKeys.add(generateRandomSpecialKey())
        }
        val records = uniqueRawKeys.map { raw ->
            SpecialKeyRecord(
                keyHash = sha256Hex(normalizeKey(raw)),
                status = SpecialKeyStatus.UNUSED,
                createdAt = nowMs,
                createdBy = uid,
                claimedByUid = "",
                installationId = "",
                activatedAt = 0L,
                revokedAt = 0L,
                rawKeyOnceOnly = raw
            )
        }
        return backend.createKeyRecords(records = records, adminUid = uid)
    }

    suspend fun listKeysForAdmin(
        statusFilter: String = "all",
        search: String = ""
    ): Result<List<SpecialKeyRecord>> {
        val uid = currentAuthUidProvider().orEmpty()
        if (!ensureAdminAuthorized(uid)) {
            return Result.failure(SecurityException("Authorized Admin account required."))
        }
        return backend.listKeysForAdmin().map { all ->
            val q = search.trim().lowercase(Locale.US)
            all.filter { rec ->
                val statusOk = statusFilter.equals("all", ignoreCase = true) ||
                    rec.status.wireValue.equals(statusFilter, ignoreCase = true)
                val searchOk = q.isEmpty() ||
                    rec.keyHash.contains(q) ||
                    rec.installationId.lowercase(Locale.US).contains(q) ||
                    rec.claimedByUid.lowercase(Locale.US).contains(q) ||
                    rec.status.wireValue.contains(q)
                statusOk && searchOk
            }
        }
    }

    suspend fun revokeOrBlockKeyForAdmin(
        keyHash: String,
        newStatus: SpecialKeyStatus
    ): Result<SpecialKeyRecord> {
        val uid = currentAuthUidProvider().orEmpty()
        if (!ensureAdminAuthorized(uid)) {
            return Result.failure(SecurityException("Authorized Admin account required."))
        }
        if (newStatus != SpecialKeyStatus.REVOKED && newStatus != SpecialKeyStatus.BLOCKED) {
            return Result.failure(IllegalArgumentException("Only REVOKED or BLOCKED status transitions are permitted."))
        }
        return backend.updateKeyStatusForAdmin(keyHash = keyHash, newStatus = newStatus, nowMs = nowProvider())
    }

    suspend fun replaceKeyForAdmin(
        oldKeyHash: String,
        note: String = ""
    ): Result<SpecialKeyRecord> {
        val uid = currentAuthUidProvider().orEmpty()
        if (!ensureAdminAuthorized(uid)) {
            return Result.failure(SecurityException("Authorized Admin account required."))
        }
        backend.updateKeyStatusForAdmin(
            keyHash = oldKeyHash,
            newStatus = SpecialKeyStatus.REVOKED,
            nowMs = nowProvider()
        ).getOrElse { return Result.failure(it) }
        return generateKeysForAdmin(count = 1, note = note).map { it.first() }
    }

    private suspend fun ensureAdminAuthorized(uid: String): Boolean {
        if (uid.isBlank() || isCurrentUserAnonymousProvider()) return false
        if (verifiedAdminUid == uid) return true
        return refreshAdminAuthorization(forceRefresh = false)
    }

    private fun attachRealtimeObserver(keyHash: String) {
        if (observedKeyHash == keyHash && activeListenerDetach != null) return
        detachRealtimeObserver()
        observedKeyHash = keyHash
        activeListenerDetach = backend.observeKeyRecord(
            keyHash = keyHash,
            onChanged = { record ->
                val uid = currentAuthUidProvider().orEmpty()
                if (record != null && record.status == SpecialKeyStatus.ACTIVE && record.claimedByUid == uid) {
                    liveVerifiedRecord = record
                    liveVerifiedAtMs = nowProvider()
                    _entitlementState.value = buildUiState()
                } else {
                    clearVerificationState(record?.status?.wireValue ?: "revoked")
                }
            },
            onDeniedOrError = {
                clearVerificationState("revoked")
            }
        )
    }

    fun detachRealtimeObserver() {
        runCatching { activeListenerDetach?.invoke() }
        activeListenerDetach = null
        observedKeyHash = null
    }

    private fun saveLookupHash(keyHash: String) {
        lookupPrefs.edit().putString(KEY_LOOKUP_HASH, keyHash).apply()
    }

    fun clearVerificationState(status: String = "none") {
        detachRealtimeObserver()
        liveVerifiedRecord = null
        liveVerifiedAtMs = 0L
        if (status != "active") {
            lookupPrefs.edit().remove(KEY_LOOKUP_HASH).apply()
        }
        _entitlementState.value = buildUiState(overrideStatus = status)
    }

    fun refreshLocalStateSnapshot() {
        _entitlementState.value = buildUiState()
    }

    private fun buildUiState(
        lastMessage: String? = null,
        isAdmin: Boolean = isAuthorizedAdmin(),
        overrideStatus: String? = null
    ): SpecialEntitlementUiState {
        val active = isAdFreeActiveNow()
        val status = overrideStatus ?: if (active) SpecialKeyStatus.ACTIVE.wireValue else {
            liveVerifiedRecord?.status?.wireValue ?: "none"
        }
        val attemptRec = liveAttemptRecord
        val refServerNow = if (lastServerNowMs > 0L) currentServerNowEstimate() else 0L
        val lockedOut = if (attemptRec != null && refServerNow > 0L) {
            attemptRec.isLockoutActive(refServerNow)
        } else {
            false
        }
        val expired = attemptRec != null && refServerNow > 0L && attemptRec.isLockoutExpired(refServerNow)
        val failed = when {
            attemptRec == null -> 0
            expired -> 0
            else -> attemptRec.failedAttempts.coerceIn(0, MAX_FAILED_ATTEMPTS)
        }
        val remaining = when {
            attemptRec == null -> MAX_FAILED_ATTEMPTS
            expired -> MAX_FAILED_ATTEMPTS
            lockedOut -> 0
            else -> (MAX_FAILED_ATTEMPTS - failed).coerceIn(0, MAX_FAILED_ATTEMPTS)
        }
        val lockedUntilMs = if (lockedOut && attemptRec != null) attemptRec.lockedUntilMs() else 0L

        return SpecialEntitlementUiState(
            isAdFreeActive = active,
            installDeviceId = installDeviceId,
            authUid = currentAuthUidProvider().orEmpty(),
            activeKeyHashPrefix = if (active) getSavedLookupKeyHash().takeLast(6).uppercase(Locale.US) else "",
            status = status,
            lastVerifiedAtMs = liveVerifiedAtMs,
            isVerifying = false,
            lastMessage = lastMessage,
            isAuthorizedAdmin = isAdmin,
            hasHardwareKeystore = identityManager.hasHardwareBackedKey(),
            failedAttempts = failed,
            remainingAttempts = remaining,
            maxAttempts = MAX_FAILED_ATTEMPTS,
            isLockedOut = lockedOut,
            lockedUntilServerMs = lockedUntilMs,
            serverClockOffsetMs = lastServerClockOffsetMs,
            isAttemptStatusLoaded = attemptStatusLoaded
        )
    }

    companion object {
        private const val TAG = "SpecialKeyManager"
        const val MAX_BATCH_SIZE = 50
        const val MAX_FAILED_ATTEMPTS = 2
        const val LOCKOUT_DURATION_MS = 24L * 60L * 60L * 1000L // 24 hours
        private const val MIN_KEY_LENGTH = 8
        private const val KEY_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789" // 32 chars (5 bits/char)

        // Exact required UI strings
        const val TITLE_SPECIAL_KEY_ACCESS = "Special Key Access"
        const val DESC_SPECIAL_KEY_ACCESS = "Enter your invitation key to activate ad-free access."
        const val PLACEHOLDER_ENTER_KEY = "Enter your Special Key"
        const val BTN_ACTIVATE_KEY = "Activate Special Key"
        const val LOADING_VERIFYING_KEY = "Verifying your key..."
        const val SUCCESS_TITLE = "Special Access Activated!"
        const val SUCCESS_DESC = "Your keyboard is now ad-free."
        const val ERROR_INVALID_KEY = "This Special Key is not valid."
        const val ERROR_ALREADY_BOUND = "This key has already been activated on another installation."
        const val ERROR_REVOKED = "This Special Key has been revoked."
        const val ERROR_BLOCKED = "This Special Key has been blocked."
        const val ERROR_AUTH = "Could not start anonymous verification session. Ensure Anonymous Auth is enabled in Firebase Console."
        const val ERROR_SERVER = "Unable to verify Special Key right now. Check your internet connection."
        const val ADMIN_SECTION_TITLE = "Special Key Maker"

        const val FREE_BANNER_TITLE = "ZARA KEYBOARD – FREE FOR EVERYONE"
        const val FREE_BANNER_SUBTITLE = "Enjoy your favourite keyboard features with ad-supported access."
        const val FREE_BANNER_DEVELOPER = "Rakib Official Developer"

        fun formatLockoutRemaining(remainingMs: Long): String {
            val safeSeconds = (remainingMs.coerceAtLeast(0L) + 999L) / 1000L
            val hours = safeSeconds / 3600L
            val minutes = (safeSeconds % 3600L) / 60L
            val seconds = safeSeconds % 60L
            return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        }

        fun buildLockoutMessage(remainingMs: Long): String =
            "Too many failed attempts. Special Key activation is locked for 24 hours. Try again in ${formatLockoutRemaining(remainingMs)}."

        private const val LOOKUP_PREFS_NAME = "special_key_lookup_ref_v1"
        private const val KEY_LOOKUP_HASH = "active_key_hash"

        private val secureRandom = SecureRandom()

        /**
         * Generates a unique Special Key with >= 128 bits of cryptographic entropy.
         * 16 random bytes (128 bits) -> 26 unambiguous Base32 characters.
         */
        fun generateRandomSpecialKey(): String {
            val bytes = ByteArray(16)
            secureRandom.nextBytes(bytes)
            val hex = bytes.joinToString("") { "%02x".format(it) }
            var value = java.math.BigInteger(hex, 16)
            val thirtyOne = java.math.BigInteger.valueOf(31L)
            val chars = CharArray(26)
            for (i in 0 until 26) {
                chars[i] = KEY_ALPHABET[value.and(thirtyOne).toInt()]
                value = value.shiftRight(5)
            }
            val raw = String(chars)
            return "ZARA-${raw.substring(0, 5)}-${raw.substring(5, 10)}-${raw.substring(10, 15)}-${raw.substring(15, 20)}-${raw.substring(20, 26)}"
        }

        fun normalizeKey(raw: String): String =
            raw.trim().uppercase(Locale.US).replace(Regex("\\s+"), "")

        fun sha256Hex(input: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
            return digest.digest(input.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
        }

        @Volatile
        private var instance: SpecialKeyManager? = null

        fun getInstance(context: Context): SpecialKeyManager {
            val safe = context.applicationContext ?: context
            return instance ?: synchronized(this) {
                instance ?: SpecialKeyManager(safe).also { instance = it }
            }
        }
    }
}
