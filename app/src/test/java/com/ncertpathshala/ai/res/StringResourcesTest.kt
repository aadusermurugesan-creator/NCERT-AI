package com.ncertpathshala.ai.res

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/** Reads the string files directly; unit tests run from the app module folder. */
class StringResourcesTest {
    private fun translatableStrings(folder: String): Map<String, String> {
        val document = DocumentBuilderFactory.newInstance()
            .newDocumentBuilder()
            .parse(File("src/main/res/$folder/strings.xml"))
        val nodes = document.getElementsByTagName("string")
        return (0 until nodes.length)
            .map { nodes.item(it) as Element }
            .filter { it.getAttribute("translatable") != "false" }
            .associate { it.getAttribute("name") to it.textContent }
    }

    @Test
    fun englishAndTamilDefineTheSameStrings() {
        assertEquals(translatableStrings("values").keys, translatableStrings("values-ta").keys)
    }

    @Test
    fun userFacingTextDoesNotMentionDevelopmentPhases() {
        val text = translatableStrings("values").values + translatableStrings("values-ta").values

        val offending = text.filter { it.contains("phase", ignoreCase = true) || it.contains("கட்டம்") }

        assertTrue("Internal wording: $offending", offending.isEmpty())
    }
}
