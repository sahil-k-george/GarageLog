package com.sahil.vehicletracker

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sahil.vehicletracker.data.remote.WikimediaCommonsImageProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WikimediaCommonsImageProviderTest {

    @Test
    fun parseCandidates_filtersValidImagesAndStripsHtmlAttribution() {
        val sampleJson = """
            {
              "query": {
                "pages": {
                  "101": {
                    "title": "File:2022_Honda_Civic_Sedan.jpg",
                    "imageinfo": [
                      {
                        "mime": "image/jpeg",
                        "thumburl": "https://upload.wikimedia.org/wikipedia/commons/thumb/a/ab/Civic.jpg/800px-Civic.jpg",
                        "extmetadata": {
                          "Artist": { "value": "<a href=\"https://example.com\">Jane Doe</a>" },
                          "LicenseShortName": { "value": "CC BY-SA 4.0" }
                        }
                      }
                    ]
                  },
                  "102": {
                    "title": "File:Manual.pdf",
                    "imageinfo": [
                      {
                        "mime": "application/pdf",
                        "thumburl": "https://upload.wikimedia.org/manual.pdf"
                      }
                    ]
                  }
                }
              }
            }
        """.trimIndent()

        val provider = WikimediaCommonsImageProvider()
        val candidates = provider.parseCandidates(sampleJson)

        assertEquals(1, candidates.size)
        val first = candidates.first()
        assertEquals("2022_Honda_Civic_Sedan", first.title)
        assertEquals("image/jpeg", first.mimeType)
        assertTrue(first.attribution.contains("Jane Doe"))
        assertTrue(first.attribution.contains("CC BY-SA 4.0"))
    }

    @Test
    fun parseCandidates_handlesEmptyQueryGracefully() {
        val provider = WikimediaCommonsImageProvider()
        val candidates = provider.parseCandidates("""{"batchcomplete":""}""")
        assertTrue(candidates.isEmpty())
    }
}
