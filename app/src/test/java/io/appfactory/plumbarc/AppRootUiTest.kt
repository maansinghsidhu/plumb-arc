package io.appfactory.plumbarc

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import io.appfactory.plumbarc.data.export.SpecSheetExporter
import io.appfactory.plumbarc.data.local.db.PlumbArcDatabase
import io.appfactory.plumbarc.data.preferences.ThemeMode
import io.appfactory.plumbarc.data.preferences.UserPreferencesRepository
import io.appfactory.plumbarc.data.sensor.TiltSensorRepository
import io.appfactory.plumbarc.domain.model.MiterMode
import io.appfactory.plumbarc.domain.model.SlopeUnit
import io.appfactory.plumbarc.domain.model.StairRampMode
import io.appfactory.plumbarc.platform.AppTier
import io.appfactory.plumbarc.platform.LocalPreviewEntitlementRepository
import io.appfactory.plumbarc.platform.PlatformAccountAuthRepository
import io.appfactory.plumbarc.platform.PlatformAiAdvisorRepository
import io.appfactory.plumbarc.platform.PlatformCloudSyncRepository
import io.appfactory.plumbarc.ui.AppRoot
import io.appfactory.plumbarc.ui.PlumbArcAction
import io.appfactory.plumbarc.ui.PlumbArcDependencies
import io.appfactory.plumbarc.ui.PlumbArcDestination
import io.appfactory.plumbarc.ui.PlumbArcViewModel
import io.appfactory.plumbarc.ui.screens.DeleteAccountStepOneDialog
import io.appfactory.plumbarc.ui.screens.STUDIO_HUB_DELETE_ACCOUNT_URL
import io.appfactory.plumbarc.ui.screens.STUDIO_HUB_PRIVACY_URL
import io.appfactory.plumbarc.ui.screens.openExternalUrl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import java.io.File
import java.nio.file.Files

@RunWith(RobolectricTestRunner::class)
class AppRootUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var activeHarness: TestHarness? = null

    @After
    fun tearDown() {
        activeHarness?.close()
        activeHarness = null
    }

    @Test
    fun levelScreenDisplaysBrandReadoutAndVialCanvas() {
        val harness = createIsolatedHarness()
        composeRule.setContent {
            AppRoot(viewModel = harness.viewModel)
        }

        composeRule.onNodeWithText("PlumbArc").assertIsDisplayed()
        composeRule.onNodeWithTag("primary_angle_readout").assertIsDisplayed()
        composeRule.onNodeWithTag("level_vial_canvas").assertIsDisplayed()
    }

    @Test
    fun levelScreenSwitchesToRoofPitchAndTogglesTare() {
        val harness = createIsolatedHarness()
        composeRule.setContent {
            AppRoot(viewModel = harness.viewModel)
        }

        composeRule.onNodeWithTag("unit_pitch").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("0.0:12").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("btn_tare").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("tare_active_label").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("tare_active_label").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun carpentryTabUnlocksProPreviewAndDisplaysMiterResultCard() {
        val harness = createIsolatedHarness()
        composeRule.setContent {
            AppRoot(viewModel = harness.viewModel)
        }

        composeRule.onNodeWithTag("nav_carpentry").performClick()
        composeRule.onNodeWithTag("btn_unlock_pro_preview").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("miter_result_card").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("miter_result_card").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun settingsScreenOpensSubscriptionAndActivatesProPreview() {
        val harness = createIsolatedHarness()
        composeRule.setContent {
            AppRoot(viewModel = harness.viewModel)
        }

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.onNodeWithTag("btn_open_subscription").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("subscription_status_card").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("subscription_status_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("plan_card_yearly").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("btn_subscription_upgrade").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("btn_confirm_activate_preview").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("btn_confirm_activate_preview").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("PLUMBARC PRO ACTIVE").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("PLUMBARC PRO ACTIVE").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun settingsScreenOpensAuthScreenAndContinuesOffline() {
        val harness = createIsolatedHarness()
        composeRule.setContent {
            AppRoot(viewModel = harness.viewModel)
        }

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.onNodeWithTag("btn_open_auth").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("btn_auth_continue_offline").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("btn_auth_continue_offline").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Instrument Settings").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Instrument Settings").assertIsDisplayed()
    }

    @Test
    fun settingsStudioHubPrivacyAndDeleteAccountLinksLaunchExpectedUrls() {
        val harness = createIsolatedHarness()
        val app = RuntimeEnvironment.getApplication() as Application
        composeRule.setContent {
            AppRoot(viewModel = harness.viewModel)
        }

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.onNodeWithTag("btn_privacy_policy_web").performScrollTo().performClick()

        val cardPrivacyIntent = shadowOf(app).nextStartedActivity
        assertNotNull(cardPrivacyIntent)
        assertEquals(Intent.ACTION_VIEW, cardPrivacyIntent.action)
        assertEquals(Uri.parse(STUDIO_HUB_PRIVACY_URL), cardPrivacyIntent.data)

        composeRule.onNodeWithTag("btn_privacy_policy").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("btn_dialog_privacy_web").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("btn_dialog_privacy_web").performClick()

        val dialogPrivacyIntent = shadowOf(app).nextStartedActivity
        assertNotNull(dialogPrivacyIntent)
        assertEquals(Intent.ACTION_VIEW, dialogPrivacyIntent.action)
        assertEquals(Uri.parse(STUDIO_HUB_PRIVACY_URL), dialogPrivacyIntent.data)
    }

    @Test
    fun deleteAccountStepOneDialogOpensStudioHubDeleteUrlAndHandlesNoBrowser() {
        val app = RuntimeEnvironment.getApplication() as Application
        composeRule.setContent {
            DeleteAccountStepOneDialog(
                email = "builder@example.com",
                onDismiss = {},
                onContinueToFinalConfirm = {},
            )
        }

        composeRule.onNodeWithTag("btn_dialog_delete_account_web").performClick()
        val deleteIntent = shadowOf(app).nextStartedActivity
        assertNotNull(deleteIntent)
        assertEquals(Intent.ACTION_VIEW, deleteIntent.action)
        assertEquals(Uri.parse(STUDIO_HUB_DELETE_ACCOUNT_URL), deleteIntent.data)

        var errorMessage: String? = null
        val noBrowserContext =
            object : ContextWrapper(app) {
                override fun startActivity(intent: Intent?): Unit = throw ActivityNotFoundException("No browser")
            }
        openExternalUrl(noBrowserContext, STUDIO_HUB_DELETE_ACCOUNT_URL) { errorMessage = it }
        assertNotNull(errorMessage)
        assertTrue(errorMessage!!.isNotBlank())
    }

    @Test
    fun navEventTokenNavigatesBackToLevelFromCarpentryTab() {
        val harness = createIsolatedHarness()
        val routeState = mutableStateOf(PlumbArcDestination.LEVEL.route)
        val tokenState = mutableLongStateOf(1L)
        composeRule.setContent {
            AppRoot(
                initialRoute = routeState.value,
                navEventToken = tokenState.longValue,
                viewModel = harness.viewModel,
            )
        }

        composeRule.onNodeWithTag("nav_carpentry").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("btn_unlock_pro_preview").fetchSemanticsNodes().isNotEmpty()
        }

        routeState.value = PlumbArcDestination.LEVEL.route
        tokenState.longValue = 2L
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("primary_angle_readout").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("primary_angle_readout").assertIsDisplayed()
    }

    @Test
    fun viewModelRestoresSavedStateHandleInputsHoldTareAndLogTag() {
        val savedState = SavedStateHandle()
        val harness1 = createIsolatedHarness(savedState)
        harness1.viewModel.onAction(PlumbArcAction.SetMiterMode(MiterMode.SIMPLE_MITER))
        harness1.viewModel.onAction(PlumbArcAction.UpdateWallCorner(120.0))
        harness1.viewModel.onAction(PlumbArcAction.SetStairRampMode(StairRampMode.ADA_RAMP))
        harness1.viewModel.onAction(PlumbArcAction.SelectLogTag("Roof"))
        harness1.viewModel.onAction(PlumbArcAction.ToggleTare)
        harness1.viewModel.onAction(PlumbArcAction.ToggleHold)

        val harness2 = createIsolatedHarness(savedState)
        val restored = harness2.viewModel.uiState.value
        assertEquals(MiterMode.SIMPLE_MITER, restored.miterInput.mode)
        assertEquals(120.0, restored.miterInput.wallCornerDeg, 1e-6)
        assertEquals(StairRampMode.ADA_RAMP, restored.stairRampMode)
        assertEquals("Roof", restored.selectedLogTag)
        assertTrue(restored.reading.isTareActive)
        assertTrue(restored.reading.isHeld)
    }

    @Test
    fun carpentryTabExercisesMiterModesRampPlannerAndAiAdvisor() {
        val harness = createIsolatedHarness()
        composeRule.setContent {
            AppRoot(viewModel = harness.viewModel)
        }

        composeRule.onNodeWithTag("nav_carpentry").performClick()
        composeRule.onNodeWithTag("btn_unlock_pro_preview").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("miter_result_card").fetchSemanticsNodes().isNotEmpty()
        }
        harness.viewModel.onAction(PlumbArcAction.ClearStatusMessage)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("miter_mode_simple").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            harness.viewModel.uiState.value.miterInput.mode == MiterMode.SIMPLE_MITER
        }
        composeRule.onNodeWithTag("corner_preset_120").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            harness.viewModel.uiState.value.miterInput.wallCornerDeg == 120.0
        }

        composeRule.onNodeWithTag("planner_mode_ramp").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("ramp_summary_text").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("ai_question_input").performScrollTo().performTextInput("roof slope")
        composeRule.onNodeWithTag("ai_ask_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("ai_response_card").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("ai_response_card").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun logbookTabSavesFiltersExportsAndDeletesEntry() {
        val harness = createIsolatedHarness()
        harness.viewModel.onAction(PlumbArcAction.SetPreviewTier(AppTier.PRO))
        composeRule.setContent {
            AppRoot(viewModel = harness.viewModel)
        }

        composeRule.onNodeWithTag("nav_logbook").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("logbook_title_input").fetchSemanticsNodes().isNotEmpty()
        }
        harness.viewModel.onAction(PlumbArcAction.ClearStatusMessage)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("logbook_title_input").performScrollTo().performTextInput("North Rafter")
        composeRule.onNodeWithTag("logbook_save_tag_roof").performScrollTo().performClick()
        composeRule.onNodeWithTag("logbook_save_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("logbook_entry_card").fetchSemanticsNodes().isNotEmpty()
        }
        harness.viewModel.onAction(PlumbArcAction.ClearStatusMessage)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("logbook_filter_stairs").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("logbook_empty_state").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("btn_export_pdf").performScrollTo()
        composeRule.onNodeWithTag("logbook_filter_all").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("logbook_entry_card").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithTag("logbook_delete_btn").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("btn_export_png").performScrollTo().performClick()
        runCatching {
            composeRule.waitUntil(timeoutMillis = 5_000) {
                harness.viewModel.uiState.value.latestExportResult != null
            }
        }.getOrElse { err ->
            val stBefore = harness.viewModel.uiState.value
            composeRule.onNodeWithTag("btn_export_png").performSemanticsAction(SemanticsActions.OnClick)
            runCatching {
                composeRule.waitUntil(timeoutMillis = 2_000) {
                    harness.viewModel.uiState.value.latestExportResult != null ||
                        harness.viewModel.uiState.value.statusMessage != null
                }
            }
            val stAfterSem = harness.viewModel.uiState.value
            val btnNode = composeRule.onNodeWithTag("btn_export_png").fetchSemanticsNode()
            failWith(
                "Export PNG timeout: before=${stBefore.statusMessage}, " +
                    "afterSemRes=${stAfterSem.latestExportResult != null}, afterSemSt=${stAfterSem.statusMessage}, " +
                    "bounds=${btnNode.boundsInRoot}",
                err,
            )
        }
        assertTrue(harness.viewModel.uiState.value.latestExportResult!!.file.exists())
        harness.viewModel.onAction(PlumbArcAction.ClearStatusMessage)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("logbook_delete_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("logbook_empty_state").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun settingsTogglesThemeUnitsAndDialogsWorkEndToEnd() {
        val harness = createIsolatedHarness()
        composeRule.setContent {
            AppRoot(viewModel = harness.viewModel)
        }

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("settings_unit_roof_pitch").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_unit_roof_pitch").performScrollTo().performClick()
        runCatching {
            composeRule.waitUntil(timeoutMillis = 5_000) {
                harness.viewModel.uiState.value.preferences.selectedUnit == SlopeUnit.ROOF_PITCH
            }
        }.getOrElse { err ->
            val stBefore = harness.viewModel.uiState.value
            val node = composeRule.onNodeWithTag("settings_unit_roof_pitch").fetchSemanticsNode()
            composeRule.onNodeWithTag("settings_unit_roof_pitch").performSemanticsAction(SemanticsActions.OnClick)
            runCatching {
                composeRule.waitUntil(timeoutMillis = 2_000) {
                    harness.viewModel.uiState.value.preferences.selectedUnit == SlopeUnit.ROOF_PITCH
                }
            }
            val stAfterSem = harness.viewModel.uiState.value
            harness.viewModel.onAction(PlumbArcAction.SelectUnit(SlopeUnit.ROOF_PITCH))
            runCatching {
                composeRule.waitUntil(timeoutMillis = 2_000) {
                    harness.viewModel.uiState.value.preferences.selectedUnit == SlopeUnit.ROOF_PITCH
                }
            }
            val stAfterVm = harness.viewModel.uiState.value
            failWith(
                "Settings unit timeout: before=${stBefore.preferences.selectedUnit}, " +
                    "afterSem=${stAfterSem.preferences.selectedUnit}, afterVm=${stAfterVm.preferences.selectedUnit}, " +
                    "bounds=${node.boundsInRoot}",
                err,
            )
        }
        composeRule.onNodeWithTag("haptic_switch").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            !harness.viewModel.uiState.value.preferences.hapticDetentsEnabled
        }
        composeRule.onNodeWithTag("theme_dark").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            harness.viewModel.uiState.value.preferences.themeMode == ThemeMode.DARK
        }

        composeRule.onNodeWithTag("language_settings_card").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("btn_lang_cancel").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("btn_lang_cancel").performClick()

        composeRule.onNodeWithTag("btn_terms_of_service").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("btn_legal_close").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("btn_legal_close").performClick()

        val app = RuntimeEnvironment.getApplication() as Application
        composeRule.onNodeWithTag("btn_rate_app").performScrollTo().performClick()
        val rateIntent = shadowOf(app).nextStartedActivity
        assertNotNull(rateIntent)
        assertEquals(Intent.ACTION_VIEW, rateIntent.action)

        composeRule.onNodeWithTag("btn_share_app").performScrollTo().performClick()
        val shareIntent = shadowOf(app).nextStartedActivity
        assertNotNull(shareIntent)
        assertEquals(Intent.ACTION_CHOOSER, shareIntent.action)

        composeRule.onNodeWithTag("btn_send_feedback").performScrollTo().performClick()
        val feedbackIntent = shadowOf(app).nextStartedActivity
        assertNotNull(feedbackIntent)
        assertEquals(Intent.ACTION_VIEW, feedbackIntent.action)
    }

    private fun createIsolatedHarness(savedStateHandle: SavedStateHandle = SavedStateHandle()): TestHarness {
        val context = RuntimeEnvironment.getApplication()
        val tempDir = Files.createTempDirectory("plumbarc-ui-test").toFile()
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
        val viewModel =
            PlumbArcViewModel(
                PlumbArcDependencies(
                    preferencesRepository = UserPreferencesRepository(prefsDataStore),
                    entitlementRepository = LocalPreviewEntitlementRepository(entitlementDataStore, dsScope),
                    accountAuthRepository = PlatformAccountAuthRepository(context),
                    cloudSyncRepository = PlatformCloudSyncRepository(context),
                    aiAdvisorRepository = PlatformAiAdvisorRepository(context),
                    surfaceLogDao = database.surfaceLogDao(),
                    tiltSensorRepository = TiltSensorRepository(context),
                    specSheetExporter = SpecSheetExporter(context),
                ),
                savedStateHandle = savedStateHandle,
            )
        return TestHarness(
            viewModel = viewModel,
            database = database,
            scope = dsScope,
            tempDir = tempDir,
        ).also { activeHarness = it }
    }

    private class TestHarness(
        val viewModel: PlumbArcViewModel,
        private val database: PlumbArcDatabase,
        private val scope: CoroutineScope,
        private val tempDir: File,
    ) {
        fun close() {
            database.close()
            scope.cancel()
            tempDir.deleteRecursively()
        }
    }

    private fun failWith(message: String, cause: Throwable): Nothing = throw AssertionError(message, cause)
}
