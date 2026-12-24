@file:Suppress("PackageName")
package com.gigabytedevelopersinc.app.cometOTP.Utilities

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Moving people off the removed Classic icon. Whoever had chosen it has only the Classic alias
 * enabled when the update arrives, so that alias has to go on opening the app, with the default
 * icon, whether or not the app is ever opened again.
 */
class LauncherIconTest {

    private val aliases: Map<String, Element> by lazy {
        // The unit tests run without Android's resources, in the module's directory.
        val file = File("src/main/AndroidManifest.xml")
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = document.getElementsByTagName("activity-alias")
        (0 until nodes.length).map { nodes.item(it) as Element }
            .associateBy { it.getAttribute("android:name").substringAfterLast('.').lowercase() }
    }

    private fun toEnable(variant: String?, vararg enabled: String): String? {
        return LauncherIcon.aliasToEnable(variant) { it in enabled }
    }

    @Test
    fun classicCanNoLongerBeChosen() {
        assertEquals(listOf("blue", "mono", "white"), LauncherIcon.CHOICES)
    }

    @Test
    fun aRemovedOrUnknownChoiceIsTheDefault() {
        assertEquals("blue", LauncherIcon.choiceFor("classic"))
        assertEquals("blue", LauncherIcon.choiceFor("purple"))
        assertEquals("blue", LauncherIcon.choiceFor(""))
        assertEquals("blue", LauncherIcon.choiceFor(null))
        for (choice in LauncherIcon.CHOICES)
            assertEquals(choice, LauncherIcon.choiceFor(choice))
    }

    @Test
    fun anUpdatedClassicUserIsLeftOnTheirAlias() {
        assertNull(toEnable("classic", "classic"))
        assertNull(toEnable("blue", "classic"))
    }

    @Test
    fun aClassicChoiceFromABackupBecomesTheDefault() {
        // A new phone: no alias was ever switched, so none counts as enabled yet.
        assertEquals("blue", toEnable("classic"))
        // A phone where another icon had been chosen.
        assertEquals("blue", toEnable("classic", "mono"))
    }

    @Test
    fun aClassicUserCanChooseAnotherIconAndComeBack() {
        assertEquals("mono", toEnable("mono", "classic"))
        assertEquals("white", toEnable("white", "classic"))
        assertEquals("blue", toEnable("blue", "mono"))
    }

    @Test
    fun theIconAlreadyShownIsLeftAlone() {
        for (choice in LauncherIcon.CHOICES)
            assertNull(toEnable(choice, choice))
    }

    @Test
    fun everyVariantHasAnAliasThatOpensTheApp() {
        assertEquals(LauncherIcon.ALIASES.toSet(), aliases.keys)
        for ((name, alias) in aliases) {
            val actions = alias.getElementsByTagName("action")
            val categories = alias.getElementsByTagName("category")
            assertEquals(name, 1, actions.length)
            assertEquals(name, "android.intent.action.MAIN",
                (actions.item(0) as Element).getAttribute("android:name"))
            assertEquals(name, 1, categories.length)
            assertEquals(name, "android.intent.category.LAUNCHER",
                (categories.item(0) as Element).getAttribute("android:name"))
            assertTrue(name, alias.getAttribute("android:targetActivity").endsWith(".MainActivity"))
        }
    }

    @Test
    fun onlyTheDefaultIsOnForANewInstall() {
        val on = aliases.filterValues { it.getAttribute("android:enabled") == "true" }.keys
        assertEquals(setOf(LauncherIcon.DEFAULT), on)
    }

    @Test
    fun theClassicAliasShowsTheDefaultIcon() {
        val classic = aliases.getValue(LauncherIcon.RETIRED_CLASSIC)
        val default = aliases.getValue(LauncherIcon.DEFAULT)
        for (attribute in listOf("android:icon", "android:roundIcon", "android:label")) {
            assertFalse(attribute, default.getAttribute(attribute).isEmpty())
            assertEquals(default.getAttribute(attribute), classic.getAttribute(attribute))
        }
    }
}
