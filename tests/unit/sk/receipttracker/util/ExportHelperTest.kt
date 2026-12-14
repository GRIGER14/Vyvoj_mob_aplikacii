package sk.receipttracker.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import sk.receipttracker.data.model.Expense

class ExportHelperTest {

    // Verifies: AC-6.2.2 (see project.md)
    @Test
    fun buildCsvBytes_writesUtf8BomHeaderAndSanitizedRows() {
        val expenses = listOf(
            Expense(
                id = 7L,
                title = "Tesco; Express",
                amount = 18.4,
                category = "Jedlo",
                date = 1700000000000L,
                photoPath = "/data/user/0/sk.receipttracker/files/receipt_images/r1.jpg",
                latitude = 48.1486,
                longitude = 17.1077,
                note = "Nákup; večera"
            ),
            Expense(
                id = 8L,
                title = "Shell",
                amount = 55.0,
                category = "Doprava",
                date = 1700003600000L,
                photoPath = null,
                latitude = null,
                longitude = null,
                note = ""
            )
        )

        val bytes = ExportHelper.buildCsvBytes(expenses)

        // Verify UTF-8 BOM (EF BB BF)
        assertEquals(0xEF.toByte(), bytes[0])
        assertEquals(0xBB.toByte(), bytes[1])
        assertEquals(0xBF.toByte(), bytes[2])

        val content = String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        val lines = content.trimEnd('\n').lines()
        assertEquals(3, lines.size)

        assertEquals(
            "ID;Dátum;Názov;Kategória;Suma (€);GPS Šírka;GPS Dĺžka;Poznámka;Má bloček",
            lines[0]
        )

        val row1Cols = lines[1].split(';')
        assertEquals(9, row1Cols.size)
        assertEquals("7", row1Cols[0])
        assertEquals("Tesco, Express", row1Cols[2])
        assertEquals("Jedlo", row1Cols[3])
        assertEquals("18.40", row1Cols[4])
        assertEquals("48.1486", row1Cols[5])
        assertEquals("17.1077", row1Cols[6])
        assertEquals("Nákup, večera", row1Cols[7])
        assertEquals("Áno", row1Cols[8])

        val row2Cols = lines[2].split(';')
        assertEquals(9, row2Cols.size)
        assertEquals("", row2Cols[5])
        assertEquals("", row2Cols[6])
        assertEquals("Nie", row2Cols[8])
        assertTrue(lines[2].contains("55.00"))
    }
}
