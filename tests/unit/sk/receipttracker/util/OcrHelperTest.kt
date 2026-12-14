package sk.receipttracker.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OcrHelperTest {

    // Verifies: AC-2.1.2, AC-2.1.3, AC-2.1.4 (see project.md)
    @Test
    fun parseVisionText_detectsKnownStoreTotalKeywordAndDate() {
        val rawReceipt = """
            LIDL Slovenská republika, v.o.s.
            IČO: 35793783
            Rožok obyčajný       0,45
            Mlieko 1,5%          1,19
            SPOLU               14,65 EUR
            Dátum: 14.12.2026
        """.trimIndent()

        val result = OcrHelper.parseVisionText(rawReceipt)
        assertEquals("Lidl", result.detectedStore)
        assertEquals(14.65, result.detectedAmount ?: 0.0, 0.001)
        assertEquals("14.12.2026", result.detectedDate)
    }

    // Verifies: AC-2.1.2, AC-2.1.3, AC-2.1.4 (see project.md)
    @Test
    fun parseVisionText_skipsMetadataLinesForUnknownStoreAndUsesMaxFallbackPrice() {
        val rawReceipt = """
            DOKLAD O PLATBE
            DIČ: 2020123456
            Kaviareň Pod Hradom
            Espresso             2.20
            Cheesecake           4.90
            12/12/2026
        """.trimIndent()

        val result = OcrHelper.parseVisionText(rawReceipt)
        assertEquals("Kaviareň Pod Hradom", result.detectedStore)
        assertEquals(4.90, result.detectedAmount ?: 0.0, 0.001)
        assertEquals("12/12/2026", result.detectedDate)
    }

    // Verifies: AC-2.1.2, AC-2.1.3 (see project.md)
    @Test
    fun parseVisionText_handlesVariousTotalKeywordsAndEmptyText() {
        val uhradaReceipt = """
            Slovnaft a.s.
            Natural 95           48.20
            K ÚHRADE: 48.20
        """.trimIndent()
        val uhradaResult = OcrHelper.parseVisionText(uhradaReceipt)
        assertEquals("Slovnaft", uhradaResult.detectedStore)
        assertEquals(48.20, uhradaResult.detectedAmount ?: 0.0, 0.001)

        val emptyResult = OcrHelper.parseVisionText("   \n   ")
        assertNull(emptyResult.detectedStore)
        assertNull(emptyResult.detectedAmount)
        assertNull(emptyResult.detectedDate)
    }
}
