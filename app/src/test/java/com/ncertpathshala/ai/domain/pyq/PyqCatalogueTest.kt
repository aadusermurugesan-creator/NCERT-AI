package com.ncertpathshala.ai.domain.pyq

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PyqCatalogueTest {
    private val research = File("../docs/pyq/pyq_catalogue.csv").readText()

    @Test
    fun theBundledCatalogueIsTheResearchFile() {
        assertEquals(research, File("src/main/assets/pyq/pyq_catalogue.csv").readText())
    }

    @Test
    fun everyRowIsReadAndHasAnOfficialAddress() {
        val links = parsePyqCatalogue(research)

        assertEquals(parseCsv(research).size - 1, links.size)
        assertEquals(links.size, links.map { it.id }.toSet().size)
        assertTrue(links.all { it.url.startsWith("https://") })
    }

    @Test
    fun quotedFieldsKeepCommasAndQuotes() {
        assertEquals(listOf(listOf("a", "b, \"c\"", "")), parseCsv("a,\"b, \"\"c\"\"\",\r\n"))
    }

    @Test
    fun unofficialAddressesAreRejected() {
        assertFalse(isOfficialLink("http://upsc.gov.in/a.pdf", "UPSC"))
        assertFalse(isOfficialLink("https://upsc.gov.in.example.com/a.pdf", "UPSC"))
        assertFalse(isOfficialLink("https://drive.google.com/file/d/x", "UPSC"))
        assertTrue(isOfficialLink("https://drive.google.com/file/d/x", "CBSE (CTET)"))
    }
}
