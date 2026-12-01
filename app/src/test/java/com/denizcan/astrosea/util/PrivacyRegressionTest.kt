package com.denizcan.astrosea.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** Guards against reintroducing persistent credentials or enabling measurement before a choice. */
class PrivacyRegressionTest {
    private val main = File("src/main").let { if (it.isDirectory) it else File("app/src/main") }

    @Test fun passwordsAreNotPersistedOrPlacedInNavigationRoutes() {
        val sources = File(main, "java").walkTopDown().filter { it.extension == "kt" }.toList()
        val savedPasswordWrite = Regex("putString\\(\\s*\"(?:saved_)?password\"")
        sources.forEach { file ->
            val text = file.readText()
            assertFalse("Raw password storage in ${file.name}", savedPasswordWrite.containsMatchIn(text))
            assertFalse("Password in navigation in ${file.name}", text.contains("{password}"))
            assertFalse("Password interpolation in route in ${file.name}",
                Regex("navigate\\(\"[^\"]*\\\$password").containsMatchIn(text))
        }
    }

    @Test fun analyticsIsDisabledBeforeApplicationInitialization() {
        val xml = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File(main, "AndroidManifest.xml"))
        val nodes = xml.getElementsByTagName("meta-data")
        val required = mutableSetOf("firebase_analytics_collection_enabled",
            "google_analytics_default_allow_analytics_storage", "google_analytics_default_allow_ad_storage",
            "google_analytics_default_allow_ad_user_data", "google_analytics_default_allow_ad_personalization_signals")
        for (index in 0 until nodes.length) {
            val attributes = nodes.item(index).attributes
            val name = attributes.getNamedItem("android:name")?.nodeValue
            if (required.remove(name)) {
                assertTrue("$name must default to false", attributes.getNamedItem("android:value")?.nodeValue == "false")
            }
        }
        assertTrue("Missing privacy defaults: $required", required.isEmpty())
    }

    @Test fun optionalPermissionsDoNotMigrateWithDeviceBackups() {
        listOf("backup_rules.xml", "data_extraction_rules.xml").forEach { name ->
            val xml = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(main, "res/xml/$name"))
            val exclusions = xml.getElementsByTagName("exclude")
            val names = (0 until exclusions.length).map {
                exclusions.item(it).attributes.getNamedItem("path").nodeValue
            }
            assertTrue(names.contains("privacy_choices.xml"))
            assertTrue(names.contains("auth_prefs.xml"))
        }
    }
}
