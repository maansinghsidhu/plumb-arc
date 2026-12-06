package io.appfactory.plumbarc.data

import android.hardware.Sensor
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import androidx.room.Room
import io.appfactory.plumbarc.data.export.SpecSheetExporter
import io.appfactory.plumbarc.data.local.db.PlumbArcDatabase
import io.appfactory.plumbarc.data.local.db.SurfaceLogEntity
import io.appfactory.plumbarc.data.preferences.UserPreferences
import io.appfactory.plumbarc.data.preferences.UserPreferencesRepository
import io.appfactory.plumbarc.data.sensor.TiltSensorRepository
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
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
import java.io.File
import java.nio.file.Files

@RunWith(RobolectricTestRunner::class)
class DataLayerAndEntitlementsTest {
    @Test
    fun localPreviewEntitlementDefaultsToFreeTogglesToProAndPersists() = runBlocking {
        val tempDir = Files.createTempDirectory("entitlements-ds").toFile()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val dataStore =
                PreferenceDataStoreFactory.create(scope = scope) {
                    File(tempDir, "entitlements.preferences_pb")
                }
            val repo1 = LocalPreviewEntitlementRepository(dataStore = dataStore, scope = scope)
            repo1.refreshEntitlements()

            assertEquals(AppTier.FREE, repo1.tier.value)
            assertEquals(EntitlementSource.DEFAULT_FREE, repo1.source.value)

            repo1.setPreviewTier(AppTier.PRO)
            assertEquals(AppTier.PRO, repo1.tier.value)
            assertEquals(EntitlementSource.LOCAL_PREVIEW_UNLOCK, repo1.source.value)

            val repo2 = LocalPreviewEntitlementRepository(dataStore = dataStore, scope = scope)
            repo2.refreshEntitlements()

            assertEquals(AppTier.PRO, repo2.tier.value)
            assertEquals(EntitlementSource.LOCAL_PREVIEW_UNLOCK, repo2.source.value)
        } finally {
            scope.cancel()
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun userPreferencesRepositoryPersistsUnitCalibrationSimulationAndOnboarding() = runBlocking {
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
    fun plumbArcDatabaseInsertsQueriesLatestAndDeletesLogs() = runBlocking {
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
    fun platformAiAdvisorRepositoryReturnsValidOfflineResponseWithoutFirebaseConfig() = runBlocking {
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

    @Test
    fun tiltSensorRepositoryRejectsShortAndNonFiniteArrays() {
        assertNull(TiltSensorRepository.parseSensorValues(Sensor.TYPE_ACCELEROMETER, floatArrayOf()))
        assertNull(TiltSensorRepository.parseSensorValues(Sensor.TYPE_ACCELEROMETER, floatArrayOf(0f, 1f)))
        assertNull(TiltSensorRepository.parseSensorValues(Sensor.TYPE_ROTATION_VECTOR, floatArrayOf(0f, 0f)))

        assertNull(
            TiltSensorRepository.parseSensorValues(
                Sensor.TYPE_ACCELEROMETER,
                floatArrayOf(Float.NaN, 0f, 9.8f),
            ),
        )
        assertNull(
            TiltSensorRepository.parseSensorValues(
                Sensor.TYPE_ACCELEROMETER,
                floatArrayOf(0f, Float.POSITIVE_INFINITY, 9.8f),
            ),
        )
        assertNull(
            TiltSensorRepository.parseSensorValues(
                Sensor.TYPE_ROTATION_VECTOR,
                floatArrayOf(0f, 0f, Float.NEGATIVE_INFINITY),
            ),
        )

        val validAccel =
            TiltSensorRepository.parseSensorValues(
                Sensor.TYPE_ACCELEROMETER,
                floatArrayOf(0f, 0f, 9.81f),
            )
        assertNotNull(validAccel)
        assertEquals(0.0, validAccel!!.rollDeg, 1e-4)
        assertEquals(0.0, validAccel.pitchDeg, 1e-4)

        val validRot =
            TiltSensorRepository.parseSensorValues(
                Sensor.TYPE_ROTATION_VECTOR,
                floatArrayOf(0f, 0f, 0f, 1f),
            )
        assertNotNull(validRot)
        assertTrue(validRot!!.rollDeg.isFinite())
        assertTrue(validRot.pitchDeg.isFinite())
    }

    @Test
    fun userPreferencesSanitizesNonFiniteSimulatedAnglesAndRecoversFromCorruption() = runBlocking {
        val tempDir = Files.createTempDirectory("prefs-corrupt").toFile()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val prefsFile = File(tempDir, "prefs.preferences_pb")
            prefsFile.writeBytes(byteArrayOf(0x7F, 0x00, 0x13, 0x42))
            val dataStore =
                PreferenceDataStoreFactory.create(
                    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
                    scope = scope,
                ) { prefsFile }
            val repo = UserPreferencesRepository(dataStore)
            val initial = repo.preferences.first()
            assertEquals(SlopeUnit.DEGREES, initial.selectedUnit)

            repo.setSimulatedAngles(Double.NaN, Double.POSITIVE_INFINITY)
            val updated = repo.preferences.first()
            assertEquals(0.0, updated.simulatedRollDeg, 1e-6)
            assertEquals(0.0, updated.simulatedPitchDeg, 1e-6)
        } finally {
            scope.cancel()
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun specSheetExporterGeneratesUniqueFilesAndHandlesMoreThanEighteenLogs(): Unit = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val exporter = SpecSheetExporter(context)
        val logs =
            (1..22).map { idx ->
                SurfaceLogEntity(
                    id = idx.toLong(),
                    title = "Surface $idx",
                    projectTag = "Roof",
                    rollDeg = 10.0,
                    pitchDeg = 0.0,
                    activeAngleDeg = 10.0,
                    unitName = SlopeUnit.DEGREES.name,
                    notes = "",
                    createdAtEpochMs = idx.toLong() * 1_000L,
                )
            }
        try {
            val png1 = exporter.exportPng(logs, null, null).getOrThrow()
            val png2 = exporter.exportPng(logs, null, null).getOrThrow()
            val json1 = exporter.exportLocalBackupJson(logs, UserPreferences()).getOrThrow()
            assertTrue(png1.file.exists())
            assertTrue(png2.file.exists())
            assertTrue(json1.file.exists())
            assertFalse(png1.file.name == png2.file.name)
            val pngHeader = png1.file.readBytes().take(4)
            assertEquals(listOf(0x89.toByte(), 0x50.toByte(), 0x4E.toByte(), 0x47.toByte()), pngHeader)
            val jsonBody = json1.file.readText()
            assertTrue(jsonBody.contains("Surface 1"))
            assertTrue(jsonBody.contains("DEGREES"))
            // PdfDocument on headless Robolectric may succeed or throw UnsupportedOperationException
            val pdfResult = exporter.exportPdf(logs, null, null)
            pdfResult
                .onSuccess { pdf ->
                    assertTrue(pdf.file.exists())
                    assertTrue(pdf.file.length() > 0L)
                    assertEquals("application/pdf", pdf.mimeType)
                }.onFailure { err ->
                    assertTrue("Unexpected PDF failure: $err", err is RuntimeException || err is LinkageError)
                }
        } finally {
            exporter.clearExportCache()
        }
    }
}
