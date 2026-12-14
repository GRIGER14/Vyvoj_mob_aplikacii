package sk.receipttracker.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Restaurant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import sk.receipttracker.ui.theme.CategoryStyle

class AuthAndThemeTest {

    // Verifies: AC-7.1.3 (see project.md)
    @Test
    fun createGoogleUserFromEmail_normalizesIdAndBuildsDisplayName() {
        val derived = GoogleAuthHelper.createGoogleUserFromEmail("  Janko.Hrasko@Gmail.com ")
        assertEquals("google_janko.hrasko@gmail.com", derived.id)
        assertEquals("Janko.Hrasko@Gmail.com", derived.email)
        assertEquals("Janko.Hrasko", derived.displayName)
        assertNull(derived.photoUrl)

        val customNamed = GoogleAuthHelper.createGoogleUserFromEmail("user@test.sk", "  Marek  ")
        assertEquals("google_user@test.sk", customNamed.id)
        assertEquals("Marek", customNamed.displayName)
    }

    // Verifies: AC-1.1.2 (see project.md)
    @Test
    fun categoryStyle_mapsDefaultAndCustomCategoriesDeterministically() {
        val food = CategoryStyle.get("  Jedlo ")
        assertEquals(Icons.Rounded.Restaurant, food.icon)

        val transport = CategoryStyle.get("doprava")
        assertEquals(Icons.Rounded.DirectionsCar, transport.icon)

        val custom1 = CategoryStyle.get("Káva")
        val custom2 = CategoryStyle.get("  káva ")
        assertEquals(Icons.Rounded.Category, custom1.icon)
        assertEquals(custom1.color, custom2.color)
    }
}
