package io.appfactory.plumbarc

import android.content.Context
import android.view.View
import androidx.test.core.app.ApplicationProvider
import io.appfactory.plumbarc.platform.AppLocaleManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [31])
class LocalizationTest {
    private val appContext: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun supportedLocalesContainAllThirteenLanguages() {
        val tags = AppLocaleManager.supportedLocales.map { it.languageTag }
        assertEquals(
            listOf("en", "es", "pt-BR", "fr", "de", "it", "ja", "ko", "zh-CN", "hi", "id", "tr", "ar"),
            tags,
        )
    }

    @Test
    fun normalizeSupportedTagHandlesLegacyIndonesianAndRegionFallbacks() {
        assertEquals("id", AppLocaleManager.normalizeSupportedTag("in"))
        assertEquals("id", AppLocaleManager.normalizeSupportedTag("in-ID"))
        assertEquals("pt-BR", AppLocaleManager.normalizeSupportedTag("pt"))
        assertEquals("zh-CN", AppLocaleManager.normalizeSupportedTag("zh_Hans_CN"))
        assertEquals("ar", AppLocaleManager.normalizeSupportedTag("ar-SA"))
        assertEquals("", AppLocaleManager.normalizeSupportedTag("xx-UNKNOWN"))
    }

    @Test
    fun arabicLocaleEnablesRtlLayoutDirectionAndLoadsTranslatedStrings() {
        val enContext = AppLocaleManager.createLocalizedContext(appContext, "en")
        val arContext = AppLocaleManager.createLocalizedContext(appContext, "ar")

        assertEquals(View.LAYOUT_DIRECTION_RTL, arContext.resources.configuration.layoutDirection)
        val enSettings = enContext.getString(R.string.nav_settings)
        val arSettings = arContext.getString(R.string.nav_settings)
        assertTrue(arSettings.isNotBlank())
        assertNotEquals(enSettings, arSettings)
    }

    @Test
    fun allTwelveTargetLocalesResolveCoreStringsWithoutFormatErrors() {
        val enSettings = AppLocaleManager.createLocalizedContext(appContext, "en").getString(R.string.nav_settings)
        for (locale in AppLocaleManager.supportedLocales.filter { it.languageTag != "en" }) {
            val localized = AppLocaleManager.createLocalizedContext(appContext, locale.languageTag)
            val appName = localized.getString(R.string.app_name)
            val settingsTitle = localized.getString(R.string.nav_settings)
            val langTitle = localized.getString(R.string.settings_language_title)
            assertFalse("Blank app_name for ${locale.languageTag}", appName.isBlank())
            assertFalse("Blank nav_settings for ${locale.languageTag}", settingsTitle.isBlank())
            assertFalse("Blank settings_language_title for ${locale.languageTag}", langTitle.isBlank())
            assertNotEquals("Untranslated nav_settings for ${locale.languageTag}", enSettings, settingsTitle)

            // Verify formatted strings with positional arguments resolve cleanly without format exceptions
            val miterSimple = localized.getString(R.string.miter_saw_label_simple, 45.0)
            val miterCompound = localized.getString(R.string.miter_saw_label_compound, 31.6, 33.9)
            val stairNote = localized.getString(R.string.note_stair_riser_pass, 7.5)
            val stairVerdict = localized.getString(R.string.advisor_stair_verdict_pass, 14, 36.2)
            val rampStep = localized.getString(R.string.advisor_ramp_step1, 288.0, 24.0, 12.0, 4.76, 8.33)
            val exportStatus = localized.getString(R.string.status_export_pdf, "spec.pdf", 3)
            listOf(miterSimple, miterCompound, stairNote, stairVerdict, rampStep, exportStatus).forEach { resolved ->
                assertFalse("Blank formatted string for ${locale.languageTag}", resolved.isBlank())
                assertFalse("Unresolved placeholder in ${locale.languageTag}: $resolved", resolved.contains("%1" + "$"))
            }
            assertTrue(exportStatus.contains("spec.pdf"))
        }
    }
}
