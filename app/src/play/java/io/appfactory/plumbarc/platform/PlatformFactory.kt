package io.appfactory.plumbarc.platform

import android.content.Context

object PlatformFactory {
    fun createEntitlementRepository(context: Context): EntitlementRepository =
        PlatformEntitlementRepository(context)
}
