@file:Suppress("PackageName")
package com.gigabytedevelopersinc.app.cometOTP.Utilities

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * The selectable launcher icons.
 *
 * Each variant is an activity-alias in the manifest pointing at the main activity. Exactly one
 * alias is enabled at a time, and the launcher shows that alias's icon. The aliases are named
 * against the application's own package so they resolve for both the release and the debug
 * build.
 *
 * The Classic icon was removed, but its alias stays (see [RETIRED_CLASSIC]).
 */
object LauncherIcon {

    /** The stored preference value for each variant; also the alias suffix. */
    const val BLUE = "blue"
    const val MONO = "mono"
    const val WHITE = "white"

    const val DEFAULT = BLUE

    /**
     * The removed Classic icon. Whoever had chosen it has only this alias enabled, so an update
     * without the alias would leave the app with no launcher entry. The alias therefore stays in
     * the manifest and shows the [DEFAULT] icon: the update alone moves these users to it, with
     * nothing to run, which a force-stopped app would not. They are not switched to the default's
     * own alias either: they would see no difference, and it would turn off the alias their home
     * screen icon opens. Choosing another icon leaves this alias for good.
     */
    internal const val RETIRED_CLASSIC = "classic"

    /** The variants that can be chosen. */
    internal val CHOICES = listOf(BLUE, MONO, WHITE)

    /** Every variant with an alias in the manifest. */
    internal val ALIASES = CHOICES + RETIRED_CLASSIC

    private const val ALIAS_PREFIX = "com.gigabytedevelopersinc.app.cometOTP.Launcher."

    private fun aliasFor(context: Context, variant: String): ComponentName {
        return ComponentName(context.packageName,
            ALIAS_PREFIX + Character.toUpperCase(variant[0]) + variant.substring(1))
    }

    /** The choice a stored value stands for: a removed or unknown one is the default. */
    internal fun choiceFor(stored: String?): String {
        return if (stored != null && stored in CHOICES) stored else DEFAULT
    }

    /**
     * The variant whose alias has to be enabled, with every other one disabled, for the launcher
     * to show `variant`; null when it already does.
     */
    internal fun aliasToEnable(variant: String?, isEnabled: (String) -> Boolean): String? {
        val chosen = choiceFor(variant)
        val shown = isEnabled(chosen) || (chosen == DEFAULT && isEnabled(RETIRED_CLASSIC))
        return if (shown) null else chosen
    }

    /** The variant the launcher currently shows, falling back to the default. */
    fun current(context: Context): String {
        return CHOICES.firstOrNull { isEnabled(context, it) } ?: DEFAULT
    }

    private fun isEnabled(context: Context, variant: String): Boolean {
        return context.packageManager.getComponentEnabledSetting(aliasFor(context, variant)) ==
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
    }

    /**
     * Switches the launcher to `variant`. The chosen alias is enabled before the others are
     * turned off, so the launcher never sees a moment with no entry at all and the shortcut is not
     * dropped from the home screen.
     */
    fun apply(context: Context, variant: String?) {
        val chosen = aliasToEnable(variant) { isEnabled(context, it) } ?: return

        val pm = context.packageManager
        pm.setComponentEnabledSetting(aliasFor(context, chosen),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP)

        for (candidate in ALIASES) {
            if (candidate == chosen)
                continue

            pm.setComponentEnabledSetting(aliasFor(context, candidate),
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP)
        }
    }
}
