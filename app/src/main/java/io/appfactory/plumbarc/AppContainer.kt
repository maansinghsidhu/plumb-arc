package io.appfactory.plumbarc

import android.content.Context
import io.appfactory.plumbarc.data.export.SpecSheetExporter
import io.appfactory.plumbarc.data.local.db.PlumbArcDatabase
import io.appfactory.plumbarc.data.local.db.SurfaceLogDao
import io.appfactory.plumbarc.data.preferences.UserPreferencesRepository
import io.appfactory.plumbarc.data.sensor.TiltSensorRepository
import io.appfactory.plumbarc.platform.AccountAuthRepository
import io.appfactory.plumbarc.platform.AiAdvisorRepository
import io.appfactory.plumbarc.platform.CloudSyncRepository
import io.appfactory.plumbarc.platform.EntitlementRepository
import io.appfactory.plumbarc.platform.InAppReviewHelper
import io.appfactory.plumbarc.platform.LocalPreviewEntitlementRepository
import io.appfactory.plumbarc.platform.PlatformAccountAuthRepository
import io.appfactory.plumbarc.platform.PlatformAiAdvisorRepository
import io.appfactory.plumbarc.platform.PlatformCloudSyncRepository
import io.appfactory.plumbarc.platform.PlatformInAppReviewHelper

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: PlumbArcDatabase by lazy { PlumbArcDatabase.create(appContext) }
    val surfaceLogDao: SurfaceLogDao by lazy { database.surfaceLogDao() }
    val preferencesRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(appContext) }
    val entitlementRepository: EntitlementRepository by lazy { LocalPreviewEntitlementRepository(appContext) }
    val accountAuthRepository: AccountAuthRepository by lazy { PlatformAccountAuthRepository(appContext) }
    val cloudSyncRepository: CloudSyncRepository by lazy { PlatformCloudSyncRepository(appContext) }
    val aiAdvisorRepository: AiAdvisorRepository by lazy { PlatformAiAdvisorRepository(appContext) }
    val inAppReviewHelper: InAppReviewHelper by lazy { PlatformInAppReviewHelper() }
    val tiltSensorRepository: TiltSensorRepository by lazy { TiltSensorRepository(appContext) }
    val specSheetExporter: SpecSheetExporter by lazy { SpecSheetExporter(appContext) }

    companion object {
        @Volatile
        private var instance: AppContainer? = null

        fun getInstance(context: Context): AppContainer = instance ?: synchronized(this) {
            instance ?: AppContainer(context).also { instance = it }
        }
    }
}
