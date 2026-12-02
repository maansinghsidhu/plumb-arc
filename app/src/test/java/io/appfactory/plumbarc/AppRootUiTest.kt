package io.appfactory.plumbarc

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import io.appfactory.plumbarc.data.export.SpecSheetExporter
import io.appfactory.plumbarc.data.local.db.PlumbArcDatabase
import io.appfactory.plumbarc.data.preferences.UserPreferencesRepository
import io.appfactory.plumbarc.data.sensor.TiltSensorRepository
import io.appfactory.plumbarc.platform.LocalPreviewEntitlementRepository
import io.appfactory.plumbarc.platform.PlatformAccountAuthRepository
import io.appfactory.plumbarc.platform.PlatformAiAdvisorRepository
import io.appfactory.plumbarc.platform.PlatformCloudSyncRepository
import io.appfactory.plumbarc.ui.AppRoot
import io.appfactory.plumbarc.ui.PlumbArcDependencies
import io.appfactory.plumbarc.ui.PlumbArcViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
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

    private fun createIsolatedHarness(): TestHarness {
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
}
