package io.appfactory.plumbarc.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import io.appfactory.plumbarc.data.local.db.PlumbArcDatabase
import io.appfactory.plumbarc.data.local.db.SurfaceLogEntity
import io.appfactory.plumbarc.data.preferences.UserPreferencesRepository
import io.appfactory.plumbarc.domain.engine.CarpentryMathEngine
import io.appfactory.plumbarc.domain.model.AdvisorQueryType
import io.appfactory.plumbarc.domain.model.AdvisorRequest
import io.appfactory.plumbarc.domain.model.CalibrationOffset
import io.appfactory.plumbarc.domain.model.MiterInput
import io.appfactory.plumbarc.domain.model.SlopeUnit
import io.appfactory.plumbarc.platform.AppTier
import io.appfactory.plumbarc.platform.EntitlementSource
import io.appfactory.plumbarc.platform.LocalPreviewEntitlementRepository
import io.appfactory.plumbarc.platform.PlatformAiAdvisorRepository
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class DataLayerAndEntitlementsTest {
    @Test
    fun localPreviewEntitlementDefaultsToFreeTogglesToProAndPersists() =
        runBlocking {
            val tempDir = Files.createTempDirectory("entitlements-ds").toFile()
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            try {
                val dataStore =
                    PreferenceDataStoreFactory.create(scope = scope) {
                        File(tempDir, "entitlements.preferences_pb")
                    }
                val repo1 = LocalPreviewEntitlementRepository(dataStore = dataStore, scope = scope)
                scope.coroutineContext[Job]?.children?.forEach { it.join() }

                assertEquals(AppTier.FREE, repo1.tier.value)
                assertEquals(EntitlementSource.DEFAULT_FREE, repo1.source.value)

                repo1.setPreviewTier(AppTier.PRO)
                assertEquals(AppTier.PRO, repo1.tier.value)
                assertEquals(EntitlementSource.LOCAL_PREVIEW_UNLOCK, repo1.source.value)

                val repo2 = LocalPreviewEntitlementRepository(dataStore = dataStore, scope = scope)
                scope.coroutineContext[Job]?.children?.forEach { it.join() }

                assertEquals(AppTier.PRO, repo2.tier.value)
                assertEquals(EntitlementSource.LOCAL_PREVIEW_UNLOCK, repo2.source.value)
            } finally {
                scope.cancel()
                tempDir.deleteRecursively()
            }
        }

    @Test
    fun userPreferencesRepositoryPersistsUnitCalibrationSimulationAndOnboarding() =
        runBlocking {
            val tempDir = Files.createTempDirectory("prefs-ds").toFile()
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            try {
                val dataStore =
                    PreferenceDataStoreFactory.create(scope = scope) {
                        File(tempDir, "prefs.preferences_pb")
                    }
                val repo = UserPreferencesRepository(dataStore)

                repo.setSelectedUnit(SlopeUnit.ROOF_PITCH)
                repo.setCalibration(
                    CalibrationOffset(
                        rollOffsetDeg = 1.25,
                        pitchOffsetDeg = -0.75,
                        isTwoPointCalibrated = true,
                    ),
                )
                repo.setSimulationMode(true)
                repo.setSimulatedAngles(rollDeg = 18.4, pitchDeg = -5.2)
                repo.dismissOnboarding()

                val prefs = repo.preferences.first()
                assertEquals(SlopeUnit.ROOF_PITCH, prefs.selectedUnit)
                assertEquals(1.25, prefs.calibration.rollOffsetDeg, 1e-6)
                assertEquals(-0.75, prefs.calibration.pitchOffsetDeg, 1e-6)
                assertTrue(prefs.calibration.isTwoPointCalibrated)
                assertTrue(prefs.simulationModeEnabled)
                assertEquals(18.4, prefs.simulatedRollDeg, 1e-6)
                assertEquals(-5.2, prefs.simulatedPitchDeg, 1e-6)
                assertTrue(prefs.onboardingDismissed)
            } finally {
                scope.cancel()
                tempDir.deleteRecursively()
            }
        }

    @Test
    fun plumbArcDatabaseInsertsQueriesLatestAndDeletesLogs() =
        runBlocking {
            val db =
                Room
                    .inMemoryDatabaseBuilder(
                        RuntimeEnvironment.getApplication(),
                        PlumbArcDatabase::class.java,
                    ).allowMainThreadQueries()
                    .build()
            try {
                val dao = db.surfaceLogDao()
                val firstId =
                    dao.insert(
                        SurfaceLogEntity(
                            title = "Rafter South",
                            projectTag = "Roof",
                            rollDeg = 18.4,
                            pitchDeg = 0.2,
                            activeAngleDeg = 18.4,
                            unitName = SlopeUnit.ROOF_PITCH.name,
                            notes = "4:12 pitch",
                            createdAtEpochMs = 1_000L,
                        ),
                    )
                val secondId =
                    dao.insert(
                        SurfaceLogEntity(
                            title = "Patio Drain",
                            projectTag = "Deck",
                            rollDeg = 1.1,
                            pitchDeg = 0.0,
                            activeAngleDeg = 1.1,
                            unitName = SlopeUnit.PERCENT_GRADE.name,
                            notes = "2% drainage",
                            createdAtEpochMs = 2_000L,
                        ),
                    )

                val allLogs = dao.observeAll().first()
                assertEquals(2, allLogs.size)
                assertEquals(secondId, allLogs.first().id)

                val latest = dao.getLatest()
                assertNotNull(latest)
                assertEquals("Patio Drain", latest?.title)

                dao.deleteById(secondId)
                val remaining = dao.observeAll().first()
                assertEquals(1, remaining.size)
                assertEquals(firstId, remaining.first().id)

                dao.deleteById(firstId)
                assertNull(dao.getLatest())
            } finally {
                db.close()
            }
        }

    @Test
    fun platformAiAdvisorRepositoryReturnsValidOfflineResponseWithoutFirebaseConfig() =
        runBlocking {
            val repo = PlatformAiAdvisorRepository(RuntimeEnvironment.getApplication())
            val request =
                AdvisorRequest(
                    queryType = AdvisorQueryType.CROWN_MITER_SETUP,
                    summaryContext = "90° wall corner, 38° spring",
                    miterResult = CarpentryMathEngine.calculateMiter(MiterInput()),
                )

            val response = repo.advise(request)

            assertTrue(response.headline.isNotBlank())
            assertTrue(response.verdict.isNotBlank())
            assertTrue(response.steps.isNotEmpty())
            assertTrue(response.engineLabel.isNotBlank())
            assertFalse(response.isLiveGemini)
        }
}
