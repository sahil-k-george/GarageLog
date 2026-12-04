package com.sahil.vehicletracker

import com.sahil.vehicletracker.ui.screens.legal.LegalContent
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LegalContentTest {

    @Test
    fun legalDocuments_arePopulatedAndCoverRequiredTopics() {
        assertTrue(LegalContent.termsSections.size >= 8)
        assertTrue(LegalContent.privacySections.size >= 8)
        assertTrue(LegalContent.disclaimerSections.size >= 4)
        assertTrue(LegalContent.creditsSections.size >= 3)

        val privacyCombined = LegalContent.privacySections.joinToString("\n") { "${it.heading} ${it.body}" }
        assertTrue(privacyCombined.contains("Wikimedia Commons"))
        assertTrue(privacyCombined.contains("POST_NOTIFICATIONS"))
        assertFalse(privacyCombined.contains("collects no data", ignoreCase = true))

        val disclaimerCombined = LegalContent.disclaimerSections.joinToString("\n") { "${it.heading} ${it.body}" }
        assertTrue(disclaimerCombined.contains("roadworthiness", ignoreCase = true))
        assertTrue(disclaimerCombined.contains("manufacturer", ignoreCase = true))
    }

    @Test
    fun openSourceLibraries_matchProjectDependencies() {
        assertTrue(LegalContent.openSourceLibraries.isNotEmpty())
        assertTrue(LegalContent.openSourceLibraries.any { it.name.contains("Room") && it.version == "2.7.0" })
        assertTrue(LegalContent.openSourceLibraries.any { it.name.contains("Kotlin") && it.version == "2.2.10" })
    }
}
