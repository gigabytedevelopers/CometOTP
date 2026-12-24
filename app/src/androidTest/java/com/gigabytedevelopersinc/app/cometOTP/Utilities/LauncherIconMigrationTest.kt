@file:Suppress("PackageName", "DEPRECATION")
package com.gigabytedevelopersinc.app.cometOTP.Utilities

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.preference.PreferenceManager
import androidx.core.content.edit
import androidx.test.platform.app.InstrumentationRegistry
import com.gigabytedevelopersinc.app.cometOTP.R
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/**
 * The removed Classic icon against the real package manager and preferences, which the unit tests
 * (LauncherIconTest) do not have. The alias states and the stored choice are put back afterwards.
 */
class LauncherIconMigrationTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val pm: PackageManager = context.packageManager
    private val prefs: SharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)
    private val key: String = context.getString(R.string.settings_key_launcher_icon)

    private val statesBefore = HashMap<String, Int>()
    private var choiceBefore: String? = null

    @Before
    fun remember() {
        for (variant in LauncherIcon.ALIASES)
            statesBefore[variant] = pm.getComponentEnabledSetting(alias(variant))
        choiceBefore = prefs.getString(key, null)
    }

    @After
    fun putBack() {
        for ((variant, state) in statesBefore)
            pm.setComponentEnabledSetting(alias(variant), state, PackageManager.DONT_KILL_APP)
        prefs.edit(commit = true) { putString(key, choiceBefore) }
    }

    private fun alias(variant: String): ComponentName {
        return ComponentName(context.packageName, "com.gigabytedevelopersinc.app.cometOTP.Launcher." +
            variant.replaceFirstChar { it.uppercaseChar() })
    }

    /** What a version that still had the icon left behind after switching to `variant`. */
    private fun chosenInAnOlderVersion(variant: String) {
        prefs.edit(commit = true) { putString(key, variant) }
        for (other in LauncherIcon.ALIASES) {
            pm.setComponentEnabledSetting(alias(other),
                if (other == variant) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP)
        }
    }

    /** The entries a launcher lists for the app. */
    private fun launcherEntries(): List<String> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(context.packageName)
        return pm.queryIntentActivities(intent, 0).map { it.activityInfo.name.substringAfterLast('.').lowercase() }
    }

    @Test
    fun aClassicUserKeepsTheirEntryWithTheDefaultIcon() {
        chosenInAnOlderVersion("classic")

        assertEquals(listOf("classic"), launcherEntries())
        assertEquals(pm.getActivityInfo(alias("blue"), PackageManager.MATCH_DISABLED_COMPONENTS).iconResource,
            pm.getActivityInfo(alias("classic"), 0).iconResource)

        // Opening the app stores the default as the choice and leaves the launcher as it is.
        val settings = Settings(context)
        assertEquals("blue", settings.launcherIcon)
        assertEquals("blue", prefs.getString(key, null))
        LauncherIcon.apply(context, settings.launcherIcon)
        assertEquals(listOf("classic"), launcherEntries())
        assertEquals("blue", LauncherIcon.current(context))
    }

    @Test
    fun aClassicUserCanChooseAnotherIconAndComeBack() {
        chosenInAnOlderVersion("classic")

        LauncherIcon.apply(context, "white")
        assertEquals(listOf("white"), launcherEntries())
        LauncherIcon.apply(context, "blue")
        assertEquals(listOf("blue"), launcherEntries())
    }

    @Test
    fun aClassicChoiceFromABackupBecomesTheDefault() {
        // Restored on a phone where nothing was switched: Android does not back up alias states.
        for (variant in LauncherIcon.ALIASES)
            pm.setComponentEnabledSetting(alias(variant),
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT, PackageManager.DONT_KILL_APP)
        prefs.edit(commit = true) { putString(key, "classic") }

        LauncherIcon.apply(context, Settings(context).launcherIcon)

        assertEquals("blue", prefs.getString(key, null))
        assertEquals(listOf("blue"), launcherEntries())
    }

    @Test
    fun otherChoicesAreKept() {
        chosenInAnOlderVersion("mono")

        val settings = Settings(context)
        LauncherIcon.apply(context, settings.launcherIcon)

        assertEquals("mono", settings.launcherIcon)
        assertEquals(listOf("mono"), launcherEntries())
    }
}
