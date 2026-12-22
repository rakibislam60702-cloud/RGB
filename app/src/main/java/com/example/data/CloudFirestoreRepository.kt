package com.example.data

import android.content.Context
import android.os.Build
import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.example.R
import com.example.model.KeyboardSettings
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.tasks.await
import kotlin.math.roundToInt

@Keep
@IgnoreExtraProperties
@Immutable
data class GlobalAdConfig(
    val aiFeatureAds: Int = 3,
    val romanceBengaliAds: Int = 3,
    val touchEffectAds: Int = 1,
    val markedAnimationAds: Int = 1,
    val aiFeatureDays: Int = 15,
    val romanceBengaliDays: Int = 15,
    val touchEffectDays: Int = 15,
    val markedAnimationDays: Int = 15,
    val adSupportEnabled: Boolean = true
)

@Keep
@IgnoreExtraProperties
@Immutable
data class UserCloudProfile(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val rkId: String = "",
    val deviceName: String = "",
    val appVersion: String = "1.0",
    val totalAdsWatched: Int = 0,
    val adVerifiedStatus: String = "verified",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
@Immutable
data class FeatureUnlockRecord(
    val userId: String = "",
    val categoryId: String = "",
    val adsWatched: Int = 0,
    val adsRequired: Int = 1,
    val durationDays: Int = 15,
    val unlockStatus: String = "LOCKED",
    val unlockedAtMs: Long = 0L,
    val expiresAtMs: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
@Immutable
data class CloudKeyboardPreferences(
    val userId: String = "",
    val activeLanguageId: String = "en",
    val effectId: String = "",
    val touchEffectId: String = "",
    val paletteId: String = "",
    val showKeyBorders: Boolean = true,
    val soundProfileId: String = "",
    val soundVolumePercent: Int = 75,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

sealed interface FirestoreResource<out T> {
    data object Loading : FirestoreResource<Nothing>
    data class Success<T>(val data: T) : FirestoreResource<T>
    data class Error(val message: String) : FirestoreResource<Nothing>
}

class CloudFirestoreRepository private constructor(context: Context) {

    private val appContext: Context = context.applicationContext ?: context
    private val databaseId: String = runCatching {
        appContext.getString(R.string.firestore_database_id)
    }.getOrDefault("(default)")

    private val db: FirebaseFirestore? by lazy {
        runCatching {
            FirebaseFirestore.getInstance(databaseId)
        }.getOrNull()
    }

    private val activeListeners = mutableSetOf<ListenerRegistration>()

    private fun requireUid(): String? = runCatching {
        FirebaseAuth.getInstance().currentUser?.uid?.takeIf { it.isNotBlank() }
    }.getOrNull()

    fun detachAllListeners() {
        synchronized(activeListeners) {
            activeListeners.forEach { runCatching { it.remove() } }
            activeListeners.clear()
        }
    }

    suspend fun fetchGlobalAdConfig(): Result<GlobalAdConfig> {
        val uid = requireUid() ?: return Result.failure(IllegalStateException("Not authenticated"))
        val firestore = db ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val path = "$COLLECTION_APP_CONTROL/$DOC_GLOBAL_CONFIG"
        return try {
            val snap = firestore.collection(COLLECTION_APP_CONTROL)
                .document(DOC_GLOBAL_CONFIG)
                .get()
                .await()
            val config = if (snap.exists()) {
                val data = snap.data.orEmpty()
                GlobalAdConfig(
                    aiFeatureAds = (data["aiFeatureAds"] as? Number)?.toInt()?.coerceIn(1, 20) ?: 3,
                    romanceBengaliAds = (data["romanceBengaliAds"] as? Number)?.toInt()?.coerceIn(1, 20) ?: 3,
                    touchEffectAds = (data["touchEffectAds"] as? Number)?.toInt()?.coerceIn(1, 20) ?: 1,
                    markedAnimationAds = (data["markedAnimationAds"] as? Number)?.toInt()?.coerceIn(1, 20) ?: 1,
                    aiFeatureDays = (data["aiFeatureDays"] as? Number)?.toInt()?.coerceIn(1, 365) ?: 15,
                    romanceBengaliDays = (data["romanceBengaliDays"] as? Number)?.toInt()?.coerceIn(1, 365) ?: 15,
                    touchEffectDays = (data["touchEffectDays"] as? Number)?.toInt()?.coerceIn(1, 365) ?: 15,
                    markedAnimationDays = (data["markedAnimationDays"] as? Number)?.toInt()?.coerceIn(1, 365) ?: 15,
                    adSupportEnabled = (data["adSupportEnabled"] as? Boolean) ?: true
                )
            } else {
                GlobalAdConfig()
            }
            Result.success(config)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "$path (uid=$uid)")
            Result.failure(e)
        }
    }

    suspend fun upsertUserProfile(
        user: FirebaseUser,
        rkId: String,
        appVersion: String,
        totalAdsWatchedDelta: Int = 0
    ): Result<UserCloudProfile> {
        val uid = requireUid()
        if (uid == null || uid != user.uid) {
            return Result.failure(IllegalStateException("User not authenticated"))
        }
        val firestore = db ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val path = "$COLLECTION_USERS/$uid"
        val docRef = firestore.collection(COLLECTION_USERS).document(uid)
        return try {
            val existing = docRef.get().await()
            val cleanDeviceName = FirebaseRemoteManager.buildCleanDeviceName(Build.MANUFACTURER, Build.MODEL)
                .take(120)
            val safeDisplayName = user.displayName.orEmpty().trim().ifBlank { "Zara Keyboard User" }.take(120)
            val safeEmail = user.email.orEmpty().trim().take(160)
            val safePhotoUrl = user.photoUrl?.toString().orEmpty().trim().take(512)
            val safeRkId = rkId.trim().ifBlank { "RK-00000000" }.take(64)
            val safeAppVer = appVersion.trim().ifBlank { "1.0" }.take(32)

            if (existing.exists()) {
                val prevAds = (existing.data?.get("totalAdsWatched") as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
                val nextAds = (prevAds + totalAdsWatchedDelta).coerceIn(0, 100_000)
                val updates = mapOf<String, Any>(
                    "displayName" to safeDisplayName,
                    "email" to safeEmail,
                    "photoUrl" to safePhotoUrl,
                    "rkId" to safeRkId,
                    "deviceName" to cleanDeviceName,
                    "appVersion" to safeAppVer,
                    "totalAdsWatched" to nextAds,
                    "adVerifiedStatus" to "verified",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
                val refreshed = docRef.get().await()
                Result.success(parseUserProfile(refreshed, uid))
            } else {
                val initialAds = totalAdsWatchedDelta.coerceIn(0, 100_000)
                val payload = mapOf<String, Any>(
                    "uid" to uid,
                    "displayName" to safeDisplayName,
                    "email" to safeEmail,
                    "photoUrl" to safePhotoUrl,
                    "rkId" to safeRkId,
                    "deviceName" to cleanDeviceName,
                    "appVersion" to safeAppVer,
                    "totalAdsWatched" to initialAds,
                    "adVerifiedStatus" to "verified",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                val refreshed = docRef.get().await()
                Result.success(parseUserProfile(refreshed, uid))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val op = OperationType.WRITE
            handleFirestoreError(e, op, path)
            Result.failure(e)
        }
    }

    fun observeFeatureUnlocks(uid: String): Flow<FirestoreResource<List<FeatureUnlockRecord>>> {
        val firestore = db
        if (uid.isBlank() || firestore == null || requireUid() != uid) {
            return callbackFlow {
                trySend(FirestoreResource.Error("Sign in with Google to observe cloud feature unlocks."))
                awaitClose {}
            }
        }
        val path = "$COLLECTION_USERS/$uid/$SUBCOLLECTION_FEATURE_UNLOCKS"
        return callbackFlow<FirestoreResource<List<FeatureUnlockRecord>>> {
            trySend(FirestoreResource.Loading)
            val registration = firestore.collection(COLLECTION_USERS)
                .document(uid)
                .collection(SUBCOLLECTION_FEATURE_UNLOCKS)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        handleFirestoreError(error, OperationType.LIST, path)
                        trySend(
                            FirestoreResource.Error(
                                resolveFirestoreUserMessage(error, "Failed to sync feature unlocks.")
                            )
                        )
                        return@addSnapshotListener
                    }
                    val records = snapshot?.documents?.mapNotNull { doc ->
                        parseFeatureUnlock(doc, uid)
                    }.orEmpty()
                    trySend(FirestoreResource.Success(records))
                }
            synchronized(activeListeners) { activeListeners.add(registration) }
            awaitClose {
                runCatching { registration.remove() }
                synchronized(activeListeners) { activeListeners.remove(registration) }
            }
        }.catch { error ->
            val fsEx = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (error is CancellationException && fsEx == null) throw error
            handleFirestoreError(fsEx ?: error, OperationType.LIST, path)
            emit(
                FirestoreResource.Error(
                    resolveFirestoreUserMessage(fsEx ?: error, "Unable to observe cloud unlocks.")
                )
            )
        }
    }

    suspend fun recordRewardedAdWatch(
        category: FeatureCategory,
        adsRequired: Int,
        durationDays: Int
    ): Result<FeatureUnlockRecord> {
        val uid = requireUid() ?: return Result.failure(IllegalStateException("Not authenticated"))
        val firestore = db ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val safeAdsRequired = adsRequired.coerceIn(1, 20)
        val safeDurationDays = durationDays.coerceIn(1, 365)
        val path = "$COLLECTION_USERS/$uid/$SUBCOLLECTION_FEATURE_UNLOCKS/${category.name}"
        val docRef = firestore.collection(COLLECTION_USERS)
            .document(uid)
            .collection(SUBCOLLECTION_FEATURE_UNLOCKS)
            .document(category.name)

        return try {
            val existing = docRef.get().await()
            val nowMs = System.currentTimeMillis()
            val prevWatched = if (existing.exists()) {
                (existing.data?.get("adsWatched") as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
            } else {
                0
            }
            val nextWatched = (prevWatched + 1).coerceIn(1, 1000)
            val isUnlockedNow = nextWatched >= safeAdsRequired
            val nextStatus = if (isUnlockedNow) "UNLOCKED" else "IN_PROGRESS"
            val unlockedAtMs = if (isUnlockedNow) nowMs else {
                (existing.data?.get("unlockedAtMs") as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
            }
            val expiresAtMs = if (isUnlockedNow) {
                nowMs + safeDurationDays.toLong() * 86_400_000L
            } else {
                (existing.data?.get("expiresAtMs") as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
            }

            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "adsWatched" to nextWatched,
                        "adsRequired" to safeAdsRequired,
                        "durationDays" to safeDurationDays,
                        "unlockStatus" to nextStatus,
                        "unlockedAtMs" to unlockedAtMs,
                        "expiresAtMs" to expiresAtMs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "categoryId" to category.name,
                        "adsWatched" to nextWatched,
                        "adsRequired" to safeAdsRequired,
                        "durationDays" to safeDurationDays,
                        "unlockStatus" to nextStatus,
                        "unlockedAtMs" to unlockedAtMs,
                        "expiresAtMs" to expiresAtMs,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val refreshed = docRef.get().await()
            Result.success(
                parseFeatureUnlock(refreshed, uid) ?: FeatureUnlockRecord(
                    userId = uid,
                    categoryId = category.name,
                    adsWatched = nextWatched,
                    adsRequired = safeAdsRequired,
                    durationDays = safeDurationDays,
                    unlockStatus = nextStatus,
                    unlockedAtMs = unlockedAtMs,
                    expiresAtMs = expiresAtMs
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCloudKeyboardPreferences(settings: KeyboardSettings): Result<Unit> {
        val uid = requireUid() ?: return Result.failure(IllegalStateException("Not authenticated"))
        val firestore = db ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val path = "$COLLECTION_USERS/$uid/$SUBCOLLECTION_KEYBOARD_PREFS/$DOC_CLOUD_SETTINGS"
        val docRef = firestore.collection(COLLECTION_USERS)
            .document(uid)
            .collection(SUBCOLLECTION_KEYBOARD_PREFS)
            .document(DOC_CLOUD_SETTINGS)

        return try {
            val existing = docRef.get().await()
            val langId = settings.activeLanguageId.trim().ifBlank { "en" }.take(32)
            val effectId = settings.effect.id.trim().ifBlank { "normal_default" }.take(64)
            val touchId = settings.touchEffect.id.trim().ifBlank { "none" }.take(64)
            val paletteId = settings.palette.name.trim().ifBlank { "VICE_CITY_NEON" }.take(64)
            val soundId = settings.switchSound.name.trim().ifBlank { com.example.model.SwitchSoundProfile.DEFAULT_PROFILE.name }.take(64)
            val vol = settings.soundVolumePercent.roundToInt().coerceIn(0, 100)

            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "activeLanguageId" to langId,
                        "effectId" to effectId,
                        "touchEffectId" to touchId,
                        "paletteId" to paletteId,
                        "showKeyBorders" to settings.showKeyBorders,
                        "soundProfileId" to soundId,
                        "soundVolumePercent" to vol,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "activeLanguageId" to langId,
                        "effectId" to effectId,
                        "touchEffectId" to touchId,
                        "paletteId" to paletteId,
                        "showKeyBorders" to settings.showKeyBorders,
                        "soundProfileId" to soundId,
                        "soundVolumePercent" to vol,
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

    private fun parseUserProfile(doc: DocumentSnapshot, fallbackUid: String): UserCloudProfile {
        val data = doc.data.orEmpty()
        return UserCloudProfile(
            uid = (data["uid"] as? String).orEmpty().ifBlank { fallbackUid },
            displayName = (data["displayName"] as? String).orEmpty(),
            email = (data["email"] as? String).orEmpty(),
            photoUrl = (data["photoUrl"] as? String).orEmpty(),
            rkId = (data["rkId"] as? String).orEmpty(),
            deviceName = (data["deviceName"] as? String).orEmpty(),
            appVersion = (data["appVersion"] as? String).orEmpty().ifBlank { "1.0" },
            totalAdsWatched = (data["totalAdsWatched"] as? Number)?.toInt() ?: 0,
            adVerifiedStatus = (data["adVerifiedStatus"] as? String).orEmpty().ifBlank { "verified" },
            createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    private fun parseFeatureUnlock(doc: DocumentSnapshot, fallbackUid: String): FeatureUnlockRecord? {
        if (!doc.exists()) return null
        val data = doc.data.orEmpty()
        return FeatureUnlockRecord(
            userId = (data["userId"] as? String).orEmpty().ifBlank { fallbackUid },
            categoryId = (data["categoryId"] as? String).orEmpty().ifBlank { doc.id },
            adsWatched = (data["adsWatched"] as? Number)?.toInt() ?: 0,
            adsRequired = (data["adsRequired"] as? Number)?.toInt() ?: 1,
            durationDays = (data["durationDays"] as? Number)?.toInt() ?: 15,
            unlockStatus = (data["unlockStatus"] as? String).orEmpty().ifBlank { "LOCKED" },
            unlockedAtMs = (data["unlockedAtMs"] as? Number)?.toLong() ?: 0L,
            expiresAtMs = (data["expiresAtMs"] as? Number)?.toLong() ?: 0L,
            createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    companion object {
        private const val COLLECTION_APP_CONTROL = "app_control"
        private const val DOC_GLOBAL_CONFIG = "global_config"
        private const val COLLECTION_USERS = "users"
        private const val SUBCOLLECTION_FEATURE_UNLOCKS = "feature_unlocks"
        private const val SUBCOLLECTION_KEYBOARD_PREFS = "keyboard_preferences"
        private const val DOC_CLOUD_SETTINGS = "cloud_settings"

        @Volatile
        private var instance: CloudFirestoreRepository? = null

        fun getInstance(context: Context): CloudFirestoreRepository {
            val safeContext = context.applicationContext ?: context
            return instance ?: synchronized(this) {
                instance ?: CloudFirestoreRepository(safeContext).also { instance = it }
            }
        }
    }
}
