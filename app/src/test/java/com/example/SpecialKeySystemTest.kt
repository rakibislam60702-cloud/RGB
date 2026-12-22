package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.FinalProductionKeyboardSuite
import com.example.data.KeyboardMonetizationEngine
import com.example.data.MonetizationKeys
import com.example.data.SectionCategory
import com.example.data.SpecialKeyActivationResult
import com.example.data.SpecialKeyAttemptRecord
import com.example.data.SpecialKeyBackend
import com.example.data.SpecialKeyManager
import com.example.data.SpecialKeyRecord
import com.example.data.SpecialKeyStatus
import com.example.model.TouchTypingEffect
import com.example.security.InstallationIdentityManager
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SpecialKeySystemTest {

    private lateinit var context: Context
    private lateinit var fakeBackend: InMemoryRtdbSpecialKeyBackend
    private var fakeNowMs: Long = 1_760_000_000_000L

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        android.provider.Settings.Secure.putString(
            context.contentResolver,
            android.provider.Settings.Secure.ANDROID_ID,
            "a1b2c3d4e5f60718"
        )
        context.getSharedPreferences("special_key_install_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("special_key_lookup_ref_v1", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("kb_final_monetization_v3", Context.MODE_PRIVATE).edit().clear().commit()
        fakeNowMs = 1_760_000_000_000L
        fakeBackend = InMemoryRtdbSpecialKeyBackend(adminUid = ADMIN_UID, serverNowProvider = { fakeNowMs })
    }

    private fun createManager(
        uid: String? = "anon_uid_1",
        isAnonymous: Boolean = true
    ): SpecialKeyManager {
        return SpecialKeyManager(
            context = context,
            backend = fakeBackend,
            identityManager = InstallationIdentityManager(context),
            nowProvider = { fakeNowMs },
            currentAuthUidProvider = { uid },
            isCurrentUserAnonymousProvider = { isAnonymous },
            ensureAnonymousAuthProvider = { uid ?: "anon_auto_created_uid" }
        )
    }

    @Test
    fun test01_adminCanGenerateKey_with128BitEntropy_andNoRawKeyStored() = runBlocking {
        val adminMgr = createManager(uid = ADMIN_UID, isAnonymous = false)
        val generated = adminMgr.generateKeysForAdmin(count = 5).getOrThrow()

        assertEquals(5, generated.size)
        assertEquals(5, generated.map { it.rawKeyOnceOnly }.toSet().size)

        generated.forEach { rec ->
            assertTrue(rec.rawKeyOnceOnly.startsWith("ZARA-"))
            assertEquals(64, rec.keyHash.length)
            assertEquals(SpecialKeyStatus.UNUSED, rec.status)
            assertEquals(rec.keyHash, SpecialKeyManager.sha256Hex(SpecialKeyManager.normalizeKey(rec.rawKeyOnceOnly)))
            // Stored DB record NEVER contains rawKey!
            val stored = fakeBackend.db[rec.keyHash]!!
            assertEquals("", stored.rawKeyOnceOnly)
            assertEquals(SpecialKeyStatus.UNUSED, stored.status)
        }
    }

    @Test
    fun test02_nonAdminCannotGenerateListRevokeOrBlockKeys() = runBlocking {
        val anonUser = createManager(uid = "anon_user", isAnonymous = true)
        assertTrue(anonUser.generateKeysForAdmin(1).isFailure)
        assertTrue(anonUser.listKeysForAdmin().isFailure)
        assertTrue(anonUser.revokeOrBlockKeyForAdmin("a".repeat(64), SpecialKeyStatus.REVOKED).isFailure)
        assertTrue(anonUser.revokeOrBlockKeyForAdmin("a".repeat(64), SpecialKeyStatus.BLOCKED).isFailure)

        val nonAdminSignedIn = createManager(uid = "other_google_uid", isAnonymous = false)
        assertTrue(nonAdminSignedIn.generateKeysForAdmin(1).isFailure)
    }

    @Test
    fun test03_validKeyActivates_andStoresOnlyLookupHashLocally() = runBlocking {
        val adminMgr = createManager(uid = ADMIN_UID, isAnonymous = false)
        val rawKey = adminMgr.generateKeysForAdmin(1).getOrThrow().first().rawKeyOnceOnly

        val userMgr = createManager(uid = "anon_u1", isAnonymous = true)
        val result = userMgr.activateKey(rawKey)
        assertTrue(result is SpecialKeyActivationResult.Success)
        val success = result as SpecialKeyActivationResult.Success
        assertEquals("Special Access Activated!", success.title)
        assertEquals("Your keyboard is now ad-free.", success.message)
        assertTrue(userMgr.isAdFreeActiveNow())

        // Only SHA-256 lookup hash saved locally (no raw key, no bare isVIP flag)
        val expectedHash = SpecialKeyManager.sha256Hex(SpecialKeyManager.normalizeKey(rawKey))
        assertEquals(expectedHash, userMgr.getSavedLookupKeyHash())
        assertNotEquals(rawKey, userMgr.getSavedLookupKeyHash())
    }

    @Test
    fun test04_invalidKeyIsRejected() = runBlocking {
        val userMgr = createManager(uid = "anon_invalid", isAnonymous = true)
        val res = userMgr.activateKey("ZARA-INVALID-KEY-00000-00000")
        assertTrue(res is SpecialKeyActivationResult.InvalidKey)
        val invalid = res as SpecialKeyActivationResult.InvalidKey
        assertTrue(invalid.message.startsWith("This Special Key is not valid."))
        assertEquals(1, invalid.remainingAttempts)
        assertFalse(userMgr.isAdFreeActiveNow())
    }

    @Test
    fun test05_sameKeyCannotActivateOnAnotherUid() = runBlocking {
        val adminMgr = createManager(uid = ADMIN_UID, isAnonymous = false)
        val rawKey = adminMgr.generateKeysForAdmin(1).getOrThrow().first().rawKeyOnceOnly

        val user1 = createManager(uid = "anon_u1", isAnonymous = true)
        assertTrue(user1.activateKey(rawKey) is SpecialKeyActivationResult.Success)

        val user2 = createManager(uid = "anon_u2", isAnonymous = true)
        val second = user2.activateKey(rawKey)
        assertTrue(second is SpecialKeyActivationResult.AlreadyClaimedByAnother)
        assertTrue(
            (second as SpecialKeyActivationResult.AlreadyClaimedByAnother).message
                .startsWith("This key has already been activated on another installation.")
        )
        assertFalse(user2.isAdFreeActiveNow())
    }

    @Test
    fun test06_simultaneousClaimsCannotBothSucceed() = runBlocking {
        val adminMgr = createManager(uid = ADMIN_UID, isAnonymous = false)
        val rawKey = adminMgr.generateKeysForAdmin(1).getOrThrow().first().rawKeyOnceOnly
        val keyHash = SpecialKeyManager.sha256Hex(SpecialKeyManager.normalizeKey(rawKey))

        val results = listOf(
            async { fakeBackend.claimKeyAtomically(keyHash, "uid_race_1", "ZK-1111111111111111", fakeNowMs) },
            async { fakeBackend.claimKeyAtomically(keyHash, "uid_race_2", "ZK-2222222222222222", fakeNowMs) }
        ).awaitAll()

        assertEquals(1, results.count { it is SpecialKeyActivationResult.Success })
        assertEquals(1, results.count { it is SpecialKeyActivationResult.AlreadyClaimedByAnother })
    }

    @Test
    fun test07_sameUidCanRecoverExistingActivation() = runBlocking {
        val adminMgr = createManager(uid = ADMIN_UID, isAnonymous = false)
        val rawKey = adminMgr.generateKeysForAdmin(1).getOrThrow().first().rawKeyOnceOnly

        val userMgr = createManager(uid = "anon_recover", isAnonymous = true)
        val first = userMgr.activateKey(rawKey) as SpecialKeyActivationResult.Success
        val second = userMgr.activateKey(rawKey) as SpecialKeyActivationResult.Success

        assertFalse(first.alreadyActiveOnThisInstallation)
        assertTrue(second.alreadyActiveOnThisInstallation)
        assertTrue(userMgr.isAdFreeActiveNow())
    }

    @Test
    fun test08_revokedKeyLosesVipAccessOnNextRefresh() = runBlocking {
        val adminMgr = createManager(uid = ADMIN_UID, isAnonymous = false)
        val keyRec = adminMgr.generateKeysForAdmin(1).getOrThrow().first()

        val userMgr = createManager(uid = "anon_rev", isAnonymous = true)
        assertTrue(userMgr.activateKey(keyRec.rawKeyOnceOnly) is SpecialKeyActivationResult.Success)
        assertTrue(userMgr.isAdFreeActiveNow())

        adminMgr.revokeOrBlockKeyForAdmin(keyRec.keyHash, SpecialKeyStatus.REVOKED).getOrThrow()
        val refreshed = userMgr.refreshEntitlementFromServer()
        assertFalse(refreshed.isAdFreeActive)
        assertFalse(userMgr.isAdFreeActiveNow())
        assertEquals("", userMgr.getSavedLookupKeyHash())
    }

    @Test
    fun test09_blockedKeyCannotActivate() = runBlocking {
        val adminMgr = createManager(uid = ADMIN_UID, isAnonymous = false)
        val keyRec = adminMgr.generateKeysForAdmin(1).getOrThrow().first()

        adminMgr.revokeOrBlockKeyForAdmin(keyRec.keyHash, SpecialKeyStatus.BLOCKED).getOrThrow()
        val userMgr = createManager(uid = "anon_blk", isAnonymous = true)
        val res = userMgr.activateKey(keyRec.rawKeyOnceOnly)
        assertTrue(res is SpecialKeyActivationResult.Blocked)
        assertTrue((res as SpecialKeyActivationResult.Blocked).message.startsWith("This Special Key has been blocked."))
        assertFalse(userMgr.isAdFreeActiveNow())
    }

    @Test
    fun test10_normalUsersStillSeeAds_andKeep2AdEffectsAnd15DayThemes() {
        val userMgr = createManager(uid = "anon_normal", isAnonymous = true)
        val engine = KeyboardMonetizationEngine(context)

        assertFalse(userMgr.isAdFreeActiveNow())
        assertTrue(FinalProductionKeyboardSuite.shouldShowAd("THEME", isVip = false))

        val fxKey = MonetizationKeys.touchEffectKey(TouchTypingEffect.specialEffects.first())
        val fxState = engine.getItemClaimState(fxKey, SectionCategory.SPECIAL_EFFECT, false, isVip = false, now = fakeNowMs)
        assertFalse(fxState.isUnlocked)
        assertEquals(2, fxState.requiredAds)

        val themeKey = MonetizationKeys.studioThemeKey(1)
        val themeState = engine.getItemClaimState(themeKey, SectionCategory.THEME, false, isVip = false, now = fakeNowMs)
        assertFalse(themeState.isUnlocked)
        assertEquals("1 Ad • 15d", themeState.statusChipText)
    }

    @Test
    fun test11_specialKeyUsersSeeNoAds_andUnlockAllEffectsAndThemes() = runBlocking {
        val adminMgr = createManager(uid = ADMIN_UID, isAnonymous = false)
        val rawKey = adminMgr.generateKeysForAdmin(1).getOrThrow().first().rawKeyOnceOnly

        val userMgr = createManager(uid = "anon_vip", isAnonymous = true)
        assertTrue(userMgr.activateKey(rawKey) is SpecialKeyActivationResult.Success)
        assertTrue(userMgr.isAdFreeActiveNow())

        assertFalse(FinalProductionKeyboardSuite.shouldShowAd("THEME", isVip = true))
        val engine = KeyboardMonetizationEngine(context)
        val fxKey = MonetizationKeys.touchEffectKey(TouchTypingEffect.specialEffects.first())
        val themeKey = MonetizationKeys.studioThemeKey(1)
        assertTrue(engine.getItemClaimState(fxKey, SectionCategory.SPECIAL_EFFECT, false, isVip = true, now = fakeNowMs).isUnlocked)
        assertTrue(engine.getItemClaimState(themeKey, SectionCategory.THEME, false, isVip = true, now = fakeNowMs).isUnlocked)
    }

    @Test
    fun test12_appRestartPreservesValidActivation_afterRtdbVerification() = runBlocking {
        val adminMgr = createManager(uid = ADMIN_UID, isAnonymous = false)
        val rawKey = adminMgr.generateKeysForAdmin(1).getOrThrow().first().rawKeyOnceOnly

        val firstSession = createManager(uid = "anon_persist", isAnonymous = true)
        assertTrue(firstSession.activateKey(rawKey) is SpecialKeyActivationResult.Success)
        assertTrue(firstSession.isAdFreeActiveNow())

        // Simulate app restart with fresh manager (no in-memory verified record yet)
        val restarted = createManager(uid = "anon_persist", isAnonymous = true)
        assertFalse(restarted.isAdFreeActiveNow()) // Never trusts bare local flag before DB verification!

        val state = restarted.refreshEntitlementFromServer()
        assertTrue(state.isAdFreeActive)
        assertTrue(restarted.isAdFreeActiveNow())
    }

    @Test
    fun test13_twoFailedAttempts_trigger24HourServerLockout_andBlockFurtherProbing() = runBlocking {
        val adminMgr = createManager(uid = ADMIN_UID, isAnonymous = false)
        val validKey = adminMgr.generateKeysForAdmin(1).getOrThrow().first().rawKeyOnceOnly

        val userMgr = createManager(uid = "anon_lock", isAnonymous = true)
        val firstFail = userMgr.activateKey("ZARA-WRONG-11111-11111")
        assertTrue(firstFail is SpecialKeyActivationResult.InvalidKey)
        assertEquals(1, (firstFail as SpecialKeyActivationResult.InvalidKey).remainingAttempts)
        assertFalse(userMgr.entitlementState.value.isLockedOut)

        val secondFail = userMgr.activateKey("ZARA-WRONG-22222-22222")
        assertTrue(secondFail is SpecialKeyActivationResult.LockedOut)
        assertTrue(userMgr.entitlementState.value.isLockedOut)
        assertEquals(0, userMgr.entitlementState.value.remainingAttempts)

        // Even entering a VALID key during the 24h lockout must be rejected before probing /special_keys!
        val claimsBefore = fakeBackend.claimCallCount
        val blockedAttempt = userMgr.activateKey(validKey)
        assertTrue(blockedAttempt is SpecialKeyActivationResult.LockedOut)
        assertEquals(claimsBefore, fakeBackend.claimCallCount)
        assertFalse(userMgr.isAdFreeActiveNow())
    }

    @Test
    fun test14_networkErrors_doNotCountAsFailedAttempts() = runBlocking {
        val userMgr = createManager(uid = "anon_net", isAnonymous = true)
        fakeBackend.simulateNetworkError = true

        val r1 = userMgr.activateKey("ZARA-ANYKEY-00000-00000")
        val r2 = userMgr.activateKey("ZARA-ANYKEY-11111-11111")
        val r3 = userMgr.activateKey("ZARA-ANYKEY-22222-22222")

        assertTrue(r1 is SpecialKeyActivationResult.ServerError)
        assertTrue(r2 is SpecialKeyActivationResult.ServerError)
        assertTrue(r3 is SpecialKeyActivationResult.ServerError)
        assertFalse(userMgr.entitlementState.value.isLockedOut)
        assertEquals(2, userMgr.entitlementState.value.remainingAttempts)
        assertEquals(null, fakeBackend.attemptDb[userMgr.deviceGuardKey])
    }

    @Test
    fun test15_after24HoursServerTime_automaticallyRestores2Attempts() = runBlocking {
        val adminMgr = createManager(uid = ADMIN_UID, isAnonymous = false)
        val validKey = adminMgr.generateKeysForAdmin(1).getOrThrow().first().rawKeyOnceOnly

        val userMgr = createManager(uid = "anon_expire", isAnonymous = true)
        assertTrue(userMgr.activateKey("ZARA-WRONG-11111-11111") is SpecialKeyActivationResult.InvalidKey)
        assertTrue(userMgr.activateKey("ZARA-WRONG-22222-22222") is SpecialKeyActivationResult.LockedOut)

        // Advance server clock by 23h 59m 59s -> STILL locked.
        fakeNowMs += SpecialKeyManager.LOCKOUT_DURATION_MS - 1_000L
        assertTrue(userMgr.activateKey(validKey) is SpecialKeyActivationResult.LockedOut)

        // Advance server clock 1 more second (full 24h) -> auto-restores 2 attempts & valid key grants Lifetime VIP!
        fakeNowMs += 1_000L
        val refreshed = userMgr.refreshAttemptGuardStatus()
        assertFalse(refreshed.isLockedOut)
        assertEquals(2, refreshed.remainingAttempts)

        val success = userMgr.activateKey(validKey)
        assertTrue(success is SpecialKeyActivationResult.Success)
        assertTrue(userMgr.isAdFreeActiveNow())
    }

    @Test
    fun test16_deviceClockManipulation_cannotBypass24HourLockout() = runBlocking {
        val serverTimeMs = 1_760_000_000_000L
        var manipulatedDeviceClockMs = serverTimeMs
        fakeBackend.serverNowProvider = { serverTimeMs }

        val userMgr = SpecialKeyManager(
            context = context,
            backend = fakeBackend,
            identityManager = InstallationIdentityManager(context),
            nowProvider = { manipulatedDeviceClockMs },
            currentAuthUidProvider = { "anon_clock" },
            isCurrentUserAnonymousProvider = { true },
            ensureAnonymousAuthProvider = { "anon_clock" }
        )

        assertTrue(userMgr.activateKey("ZARA-WRONG-11111-11111") is SpecialKeyActivationResult.InvalidKey)
        assertTrue(userMgr.activateKey("ZARA-WRONG-22222-22222") is SpecialKeyActivationResult.LockedOut)

        // User jumps device clock forward by 7 days!
        manipulatedDeviceClockMs = serverTimeMs + (7L * 24L * 60L * 60L * 1000L)
        val afterClockJump = userMgr.activateKey("ZARA-WRONG-33333-33333")
        assertTrue(afterClockJump is SpecialKeyActivationResult.LockedOut)
        assertTrue(userMgr.entitlementState.value.isLockedOut)
    }

    @Test
    fun test17_appRestartAndClearingAppData_doNotResetServerLockout() = runBlocking {
        val firstInstall = createManager(uid = "anon_before_clear", isAnonymous = true)
        assertTrue(firstInstall.activateKey("ZARA-WRONG-11111-11111") is SpecialKeyActivationResult.InvalidKey)
        assertTrue(firstInstall.activateKey("ZARA-WRONG-22222-22222") is SpecialKeyActivationResult.LockedOut)

        // Simulate clearing app data: wipe all SharedPreferences and rotate Anonymous UID.
        context.getSharedPreferences("special_key_install_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("special_key_lookup_ref_v1", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("kb_final_monetization_v3", Context.MODE_PRIVATE).edit().clear().commit()

        val afterClearData = createManager(uid = "anon_after_clear_new_uid", isAnonymous = true)
        assertEquals(firstInstall.deviceGuardKey, afterClearData.deviceGuardKey)
        val guardState = afterClearData.refreshAttemptGuardStatus()
        assertTrue(guardState.isLockedOut)
        assertEquals(0, guardState.remainingAttempts)
        assertTrue(afterClearData.activateKey("ZARA-ANYKEY-99999-99999") is SpecialKeyActivationResult.LockedOut)
    }

    @Test
    fun test18_successfulActivationAfterOneFailure_resetsCounterAndGrantsLifetimeVip() = runBlocking {
        val adminMgr = createManager(uid = ADMIN_UID, isAnonymous = false)
        val validKey = adminMgr.generateKeysForAdmin(1).getOrThrow().first().rawKeyOnceOnly

        val userMgr = createManager(uid = "anon_recover_attempt", isAnonymous = true)
        val fail1 = userMgr.activateKey("ZARA-WRONG-11111-11111")
        assertTrue(fail1 is SpecialKeyActivationResult.InvalidKey)
        assertEquals(1, userMgr.entitlementState.value.remainingAttempts)

        val success = userMgr.activateKey(validKey)
        assertTrue(success is SpecialKeyActivationResult.Success)
        assertTrue(userMgr.isAdFreeActiveNow())
        assertEquals(2, userMgr.entitlementState.value.remainingAttempts)
        assertEquals(0, userMgr.entitlementState.value.failedAttempts)
        assertFalse(FinalProductionKeyboardSuite.shouldShowAd("THEME", isVip = userMgr.isAdFreeActiveNow()))
    }

    companion object {
        private const val ADMIN_UID = "authorized_admin_uid_123"
    }

    private class InMemoryRtdbSpecialKeyBackend(
        private val adminUid: String,
        var serverNowProvider: () -> Long
    ) : SpecialKeyBackend {
        private val lock = Any()
        val db = linkedMapOf<String, SpecialKeyRecord>()
        val attemptDb = linkedMapOf<String, SpecialKeyAttemptRecord>()
        var simulateNetworkError: Boolean = false
        var claimCallCount: Int = 0

        override suspend fun claimKeyAtomically(
            keyHash: String,
            uid: String,
            installationId: String,
            nowMs: Long
        ): SpecialKeyActivationResult = synchronized(lock) {
            claimCallCount++
            if (simulateNetworkError) return SpecialKeyActivationResult.ServerError()
            val existing = db[keyHash] ?: return SpecialKeyActivationResult.InvalidKey()
            return when (existing.status) {
                SpecialKeyStatus.REVOKED -> SpecialKeyActivationResult.Revoked()
                SpecialKeyStatus.BLOCKED -> SpecialKeyActivationResult.Blocked()
                SpecialKeyStatus.ACTIVE -> {
                    if (existing.claimedByUid == uid) {
                        SpecialKeyActivationResult.Success(existing, alreadyActiveOnThisInstallation = true)
                    } else {
                        SpecialKeyActivationResult.AlreadyClaimedByAnother()
                    }
                }
                SpecialKeyStatus.UNUSED -> {
                    val claimed = existing.copy(
                        status = SpecialKeyStatus.ACTIVE,
                        claimedByUid = uid,
                        installationId = installationId,
                        activatedAt = nowMs
                    )
                    db[keyHash] = claimed
                    SpecialKeyActivationResult.Success(claimed, alreadyActiveOnThisInstallation = false)
                }
            }
        }

        override suspend fun fetchKeyRecord(keyHash: String): Result<SpecialKeyRecord?> =
            synchronized(lock) { Result.success(db[keyHash]) }

        override suspend fun createKeyRecords(
            records: List<SpecialKeyRecord>,
            adminUid: String
        ): Result<List<SpecialKeyRecord>> = synchronized(lock) {
            if (adminUid != this.adminUid) return Result.failure(SecurityException("Forbidden"))
            records.forEach { rec ->
                db[rec.keyHash] = rec.copy(rawKeyOnceOnly = "", createdBy = adminUid, status = SpecialKeyStatus.UNUSED)
            }
            Result.success(records)
        }

        override suspend fun listKeysForAdmin(): Result<List<SpecialKeyRecord>> =
            synchronized(lock) { Result.success(db.values.toList()) }

        override suspend fun updateKeyStatusForAdmin(
            keyHash: String,
            newStatus: SpecialKeyStatus,
            nowMs: Long
        ): Result<SpecialKeyRecord> = synchronized(lock) {
            val existing = db[keyHash] ?: return Result.failure(IllegalStateException("Not found"))
            val updated = existing.copy(
                status = newStatus,
                revokedAt = if (newStatus == SpecialKeyStatus.REVOKED || newStatus == SpecialKeyStatus.BLOCKED) nowMs else 0L
            )
            db[keyHash] = updated
            Result.success(updated)
        }

        override suspend fun isAdminUidAllowed(uid: String): Boolean = uid == adminUid

        override suspend fun fetchServerTimeMs(): Result<Long> =
            if (simulateNetworkError) Result.failure(java.io.IOException("Network unavailable"))
            else Result.success(serverNowProvider())

        override suspend fun fetchAttemptGuardRecord(guardKey: String): Result<SpecialKeyAttemptRecord?> =
            synchronized(lock) {
                if (simulateNetworkError) Result.failure(java.io.IOException("Network unavailable"))
                else Result.success(attemptDb[guardKey])
            }

        override suspend fun recordFailedAttemptAtomically(
            guardKey: String,
            uid: String,
            serverNowMs: Long
        ): Result<SpecialKeyAttemptRecord> = synchronized(lock) {
            if (simulateNetworkError) return Result.failure(java.io.IOException("Network unavailable"))
            val now = serverNowProvider()
            val existing = attemptDb[guardKey]
            val currentFailed = when {
                existing == null -> 0
                existing.isLockoutExpired(now) -> 0
                existing.isLockoutActive(now) -> return Result.success(existing)
                else -> existing.failedAttempts
            }
            val nextFailed = (currentFailed + 1).coerceAtMost(SpecialKeyManager.MAX_FAILED_ATTEMPTS)
            val locked = nextFailed >= SpecialKeyManager.MAX_FAILED_ATTEMPTS
            val updated = SpecialKeyAttemptRecord(
                guardKey = guardKey,
                failedAttempts = nextFailed,
                lockoutStartedAtMs = if (locked) now else 0L,
                lastAttemptAtMs = now,
                lastResult = if (locked) SpecialKeyAttemptRecord.RESULT_LOCKED else SpecialKeyAttemptRecord.RESULT_FAILED,
                lastUid = uid,
                updatedAtMs = now
            )
            attemptDb[guardKey] = updated
            Result.success(updated)
        }

        override suspend fun resetAttemptGuardOnExpiredLockout(
            guardKey: String,
            uid: String
        ): Result<SpecialKeyAttemptRecord> = synchronized(lock) {
            if (simulateNetworkError) return Result.failure(java.io.IOException("Network unavailable"))
            val now = serverNowProvider()
            val updated = SpecialKeyAttemptRecord(
                guardKey = guardKey,
                failedAttempts = 0,
                lockoutStartedAtMs = 0L,
                lastAttemptAtMs = now,
                lastResult = SpecialKeyAttemptRecord.RESULT_RESET_EXPIRED,
                lastUid = uid,
                updatedAtMs = now
            )
            attemptDb[guardKey] = updated
            Result.success(updated)
        }

        override suspend fun resetAttemptGuardOnSuccess(
            guardKey: String,
            uid: String
        ): Result<SpecialKeyAttemptRecord> = synchronized(lock) {
            if (simulateNetworkError) return Result.failure(java.io.IOException("Network unavailable"))
            val now = serverNowProvider()
            val updated = SpecialKeyAttemptRecord(
                guardKey = guardKey,
                failedAttempts = 0,
                lockoutStartedAtMs = 0L,
                lastAttemptAtMs = now,
                lastResult = SpecialKeyAttemptRecord.RESULT_SUCCESS,
                lastUid = uid,
                updatedAtMs = now
            )
            attemptDb[guardKey] = updated
            Result.success(updated)
        }
    }
}
