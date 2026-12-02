package io.appfactory.plumbarc.ui

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import io.appfactory.plumbarc.data.export.SpecSheetExporter
import io.appfactory.plumbarc.data.local.db.PlumbArcDatabase
import io.appfactory.plumbarc.data.preferences.UserPreferencesRepository
import io.appfactory.plumbarc.data.sensor.TiltSensorRepository
import io.appfactory.plumbarc.platform.AccountState
import io.appfactory.plumbarc.platform.AppTier
import io.appfactory.plumbarc.platform.AuthProviderType
import io.appfactory.plumbarc.platform.DistributionInfo
import io.appfactory.plumbarc.platform.LocalPreviewEntitlementRepository
import io.appfactory.plumbarc.platform.PlatformAiAdvisorRepository
import io.appfactory.plumbarc.platform.SyncStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File
import java.nio.file.Files

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class AuthAndSubscriptionFlowTest {
    @Test
    fun emailSignInAndCreateAccountSuccessClearsErrorAndSetsSignedIn() = runViewModelTest { harness ->
        harness.fakeAuth.nextAuthError = "Invalid credentials"
        harness.viewModel.onAction(PlumbArcAction.SignInWithEmail("builder@example.com", "wrong"))
        val failed = awaitState(harness.viewModel) { it.authError != null && !it.authLoading }
        assertEquals("Invalid credentials", failed.authError)

        harness.fakeAuth.nextAuthError = null
        harness.viewModel.onAction(PlumbArcAction.SignInWithEmail("builder@example.com", "correct123"))
        val signedIn =
            awaitState(harness.viewModel) {
                it.accountState is AccountState.SignedIn && !it.authLoading && it.authError == null
            }
        assertTrue(signedIn.authSucceededEvent)
        assertEquals("builder@example.com", (signedIn.accountState as AccountState.SignedIn).email)

        harness.viewModel.onAction(PlumbArcAction.SignOut)
        awaitState(harness.viewModel) { it.accountState == AccountState.SignedOut }

        harness.fakeAuth.nextAuthError = "Email already registered"
        harness.viewModel.onAction(PlumbArcAction.CreateAccountWithEmail("new@example.com", "pass123", "Alex"))
        awaitState(harness.viewModel) { it.authError == "Email already registered" && !it.authLoading }

        harness.fakeAuth.nextAuthError = null
        harness.viewModel.onAction(PlumbArcAction.CreateAccountWithEmail("new@example.com", "pass123", "Alex"))
        val created =
            awaitState(harness.viewModel) {
                (it.accountState as? AccountState.SignedIn)?.displayName == "Alex" && it.authError == null
            }
        assertTrue(created.authSucceededEvent)
        assertEquals("Signed in as Alex.", created.statusMessage)
    }

    @Test
    fun authFailureSurfacesFriendlyErrorWithoutCrashing() = runViewModelTest { harness ->
        harness.fakeAuth.nextAuthError = "Incorrect password. Please try again."
        harness.viewModel.onAction(PlumbArcAction.SignInWithEmail("framer@example.com", "bad-pass"))

        val state = awaitState(harness.viewModel) { it.authError != null && !it.authLoading }
        assertEquals("Incorrect password. Please try again.", state.authError)
        assertEquals(AccountState.SignedOut, state.accountState)
        assertFalse(state.authSucceededEvent)
    }

    @Test
    fun signOutClearsAccountAndSyncMetadataWhilePreservingRoomLogs() = runViewModelTest { harness ->
        harness.viewModel.onAction(PlumbArcAction.SaveCurrentReading("South Rafter", "Roof", "4:12 pitch"))
        awaitState(harness.viewModel) { it.logs.size == 1 }

        harness.viewModel.onAction(PlumbArcAction.SignInWithEmail("lead@example.com", "secret123"))
        awaitState(harness.viewModel) { it.accountState is AccountState.SignedIn }

        harness.viewModel.onAction(PlumbArcAction.SyncCloudNow)
        val synced = awaitState(harness.viewModel) { it.cloudSyncState.lastSyncedAtEpochMs != null }
        assertTrue(synced.cloudSyncState.status is SyncStatus.Synced)

        harness.viewModel.onAction(PlumbArcAction.SignOut)
        val signedOut =
            awaitState(harness.viewModel) {
                it.accountState == AccountState.SignedOut && it.cloudSyncState.lastSyncedAtEpochMs == null
            }
        assertEquals(SyncStatus.Idle, signedOut.cloudSyncState.status)
        assertTrue(harness.fakeCloud.clearMetadataCalls >= 1)
        assertEquals(1, signedOut.logs.size)
        assertEquals("South Rafter", signedOut.logs.first().title)
        assertEquals(1, harness.database.surfaceLogDao().observeAll().first().size)
    }

    @Test
    fun deleteAccountReauthWithPasswordDeletesCloudDataBeforeSigningOut() = runViewModelTest { harness ->
        harness.viewModel.onAction(PlumbArcAction.SignInWithEmail("owner@example.com", "secret123"))
        awaitState(harness.viewModel) { it.accountState is AccountState.SignedIn }

        harness.fakeAuth.requireRecentLoginOnDelete = true
        harness.viewModel.onAction(PlumbArcAction.RequestDeleteAccount)

        val reauthPrompt = awaitState(harness.viewModel) { it.deleteAccountReauthRequired != null && !it.authLoading }
        assertEquals(0, harness.fakeCloud.deleteCloudDataCalls)
        assertEquals(AuthProviderType.EMAIL_PASSWORD, reauthPrompt.deleteAccountReauthRequired?.providerType)
        assertTrue(reauthPrompt.accountState is AccountState.SignedIn)

        harness.viewModel.onAction(PlumbArcAction.ReauthPasswordAndDelete("secret123"))
        val deleted =
            awaitState(harness.viewModel) {
                it.accountState == AccountState.SignedOut &&
                    it.deleteAccountReauthRequired == null &&
                    !it.authLoading
            }
        assertEquals(1, harness.fakeCloud.deleteCloudDataCalls)
        assertTrue(harness.fakeCloud.clearMetadataCalls >= 1)
        assertEquals("Cloud account and synced backups deleted. Offline mode active.", deleted.statusMessage)

        val cloudWipeIdx = harness.fakeAuth.eventLog.indexOf("deleteUserCloudData:email-uid-1")
        val authDeleteIdx = harness.fakeAuth.eventLog.indexOf("deleteAuthUser")
        assertTrue(cloudWipeIdx >= 0 && authDeleteIdx > cloudWipeIdx)
    }

    @Test
    fun deleteAccountReauthWithGoogleDeletesCloudDataBeforeSigningOut() = runViewModelTest { harness ->
        harness.viewModel.onAction(PlumbArcAction.SignIn(activity = null))
        awaitState(harness.viewModel) { it.accountState is AccountState.SignedIn }

        harness.fakeAuth.requireRecentLoginOnDelete = true
        harness.viewModel.onAction(PlumbArcAction.RequestDeleteAccount)

        val reauthPrompt = awaitState(harness.viewModel) { it.deleteAccountReauthRequired != null && !it.authLoading }
        assertEquals(0, harness.fakeCloud.deleteCloudDataCalls)
        assertEquals(AuthProviderType.GOOGLE, reauthPrompt.deleteAccountReauthRequired?.providerType)

        harness.viewModel.onAction(PlumbArcAction.ReauthGoogleAndDelete(activity = null))
        awaitState(harness.viewModel) {
            it.accountState == AccountState.SignedOut && it.deleteAccountReauthRequired == null && !it.authLoading
        }
        assertEquals(1, harness.fakeCloud.deleteCloudDataCalls)

        val cloudWipeIdx = harness.fakeAuth.eventLog.indexOf("deleteUserCloudData:google-uid-1")
        val authDeleteIdx = harness.fakeAuth.eventLog.indexOf("deleteAuthUser")
        assertTrue(cloudWipeIdx >= 0 && authDeleteIdx > cloudWipeIdx)
    }

    @Test
    fun exportLocalBackupWritesValidJsonAndClearExportCacheDeletesFiles() = runViewModelTest { harness ->
        harness.viewModel.onAction(PlumbArcAction.SaveCurrentReading("Ridge Beam", "Roof", "4:12"))
        awaitState(harness.viewModel) { it.logs.size == 1 }

        harness.viewModel.onAction(PlumbArcAction.ExportLocalBackup)
        val exportedState = awaitState(harness.viewModel) { it.latestExportResult != null }
        val exported = exportedState.latestExportResult
        assertNotNull(exported)
        assertTrue(exported!!.file.exists())
        assertEquals("application/json", exported.mimeType)

        val parsed = Json.parseToJsonElement(exported.file.readText()).jsonObject
        val logsArray = parsed["payload"]?.jsonObject?.get("logs")?.jsonArray
        assertEquals(1, logsArray?.size)
        assertEquals("Ridge Beam", logsArray?.first()?.jsonObject?.get("title")?.jsonPrimitive?.content)
        assertEquals("DEGREES", parsed["selectedUnit"]?.jsonPrimitive?.content)

        harness.viewModel.onAction(PlumbArcAction.ClearExportCache)
        val clearedState =
            awaitState(harness.viewModel) {
                it.latestExportResult == null && it.statusMessage?.contains("Cleared") == true
            }
        assertNull(clearedState.latestExportResult)
        assertFalse(exported.file.exists())
        assertTrue(harness.exportsDir.listFiles().orEmpty().isEmpty())
    }

    @Test
    fun refreshEntitlementsUpdatesStatusMessageCleanly() = runViewModelTest { harness ->
        val expectedFreeMsg =
            if (DistributionInfo.IS_FOSS) {
                "FOSS edition verified — all offline tools ready."
            } else {
                "Checked Google Play — no active subscription found."
            }
        harness.viewModel.onAction(PlumbArcAction.RefreshEntitlements)
        val freeState =
            awaitState(harness.viewModel) {
                it.statusMessage == expectedFreeMsg
            }
        assertEquals(AppTier.FREE, freeState.tier)

        harness.viewModel.onAction(PlumbArcAction.SetPreviewTier(AppTier.PRO))
        awaitState(harness.viewModel) { it.tier == AppTier.PRO }
        harness.viewModel.onAction(PlumbArcAction.ClearStatusMessage)
        awaitState(harness.viewModel) { it.statusMessage == null }

        harness.viewModel.onAction(PlumbArcAction.RefreshEntitlements)
        val proState =
            awaitState(harness.viewModel) {
                it.statusMessage == "PlumbArc Pro is active."
            }
        assertEquals(AppTier.PRO, proState.tier)
    }

    private fun runViewModelTest(block: suspend CoroutineScope.(TestHarness) -> Unit) = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val context = RuntimeEnvironment.getApplication()
        val tempDir = Files.createTempDirectory("plumbarc-auth-flow").toFile()
        val exportsDir = File(context.cacheDir, "exports").apply { deleteRecursively() }
        val dsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val prefsDataStore =
            PreferenceDataStoreFactory.create(scope = dsScope) {
                File(tempDir, "prefs.preferences_pb")
            }
        val entitlementDataStore =
            PreferenceDataStoreFactory.create(scope = dsScope) {
                File(tempDir, "entitlements.preferences_pb")
            }
        val database =
            Room
                .inMemoryDatabaseBuilder(context, PlumbArcDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        val fakeAuth = FakeAccountAuthRepository()
        val fakeCloud = FakeCloudSyncRepository(fakeAuth.eventLog)
        val viewModel =
            PlumbArcViewModel(
                PlumbArcDependencies(
                    preferencesRepository = UserPreferencesRepository(prefsDataStore),
                    entitlementRepository = LocalPreviewEntitlementRepository(entitlementDataStore, dsScope),
                    accountAuthRepository = fakeAuth,
                    cloudSyncRepository = fakeCloud,
                    aiAdvisorRepository = PlatformAiAdvisorRepository(context),
                    surfaceLogDao = database.surfaceLogDao(),
                    tiltSensorRepository = TiltSensorRepository(context),
                    specSheetExporter = SpecSheetExporter(context),
                ),
            )
        val harness = TestHarness(viewModel, fakeAuth, fakeCloud, database, exportsDir)
        val collector = launch(Dispatchers.Unconfined) { viewModel.uiState.collect {} }
        try {
            awaitState(viewModel) { it.cloudSyncState.isSupported }
            block(harness)
        } finally {
            collector.cancel()
            database.close()
            dsScope.cancel()
            exportsDir.deleteRecursively()
            tempDir.deleteRecursively()
            Dispatchers.resetMain()
        }
    }

    private suspend fun awaitState(
        viewModel: PlumbArcViewModel,
        timeoutMs: Long = 5_000,
        predicate: (PlumbArcUiState) -> Boolean,
    ): PlumbArcUiState = withTimeout(timeoutMs) { viewModel.uiState.first(predicate) }

    private class TestHarness(
        val viewModel: PlumbArcViewModel,
        val fakeAuth: FakeAccountAuthRepository,
        val fakeCloud: FakeCloudSyncRepository,
        val database: PlumbArcDatabase,
        val exportsDir: File,
    )
}
