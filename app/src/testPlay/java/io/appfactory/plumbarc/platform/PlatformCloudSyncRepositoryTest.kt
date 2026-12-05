package io.appfactory.plumbarc.platform

import io.appfactory.plumbarc.data.local.db.SurfaceLogEntity
import io.appfactory.plumbarc.domain.model.SlopeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class PlatformCloudSyncRepositoryTest {
    @Test
    fun buildBoundedBackupPayloadCapsSerializedBytesUnderLimit() {
        val repo = PlatformCloudSyncRepository(RuntimeEnvironment.getApplication())
        val largeLogs =
            (1..400).map { idx ->
                SurfaceLogEntity(
                    id = idx.toLong(),
                    title = "Surface $idx",
                    projectTag = "Roof",
                    rollDeg = 12.5,
                    pitchDeg = 0.0,
                    activeAngleDeg = 12.5,
                    unitName = SlopeUnit.DEGREES.name,
                    notes = "N".repeat(250),
                    createdAtEpochMs = idx.toLong() * 1_000L,
                )
            }

        val bounded =
            repo.buildBoundedBackupPayload(
                logs = largeLogs,
                exportedAtEpochMs = 1_700_000_000_000L,
                maxBytes = 10_000,
            )

        val byteCount = bounded.payloadJson.toByteArray(Charsets.UTF_8).size
        assertTrue(byteCount <= 10_000)
        assertTrue(bounded.includedCount in 1 until largeLogs.size)
        assertEquals(largeLogs.size, bounded.totalCount)
    }
}
