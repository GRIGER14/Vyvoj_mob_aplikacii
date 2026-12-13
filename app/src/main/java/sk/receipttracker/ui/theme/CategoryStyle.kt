package sk.receipttracker.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import kotlin.math.abs

data class CategoryVisual(
    val color: Color,
    val containerColor: Color,
    val icon: ImageVector
)

object CategoryStyle {
    private val fallbackColors = listOf(
        Color(0xFF0D9488),
        Color(0xFF2563EB),
        Color(0xFFD97706),
        Color(0xFFDB2777),
        Color(0xFF7C3AED),
        Color(0xFF059669),
        Color(0xFFEA580C),
        Color(0xFF4F46E5)
    )

    fun get(category: String): CategoryVisual {
        val normalized = category.trim().lowercase()
        return when (normalized) {
            "jedlo" -> CategoryVisual(
                color = Color(0xFF059669),
                containerColor = Color(0xFFD1FAE5),
                icon = Icons.Rounded.Restaurant
            )
            "doprava" -> CategoryVisual(
                color = Color(0xFF2563EB),
                containerColor = Color(0xFFDBEAFE),
                icon = Icons.Rounded.DirectionsCar
            )
            "bývanie", "byvanie" -> CategoryVisual(
                color = Color(0xFFD97706),
                containerColor = Color(0xFFFEF3C7),
                icon = Icons.Rounded.Home
            )
            "zábava", "zabava" -> CategoryVisual(
                color = Color(0xFF9333EA),
                containerColor = Color(0xFFF3E8FF),
                icon = Icons.Rounded.ConfirmationNumber
            )
            "zdravie" -> CategoryVisual(
                color = Color(0xFFDC2626),
                containerColor = Color(0xFFFEE2E2),
                icon = Icons.Rounded.MedicalServices
            )
            "nákupy", "nakupy" -> CategoryVisual(
                color = Color(0xFFDB2777),
                containerColor = Color(0xFFFCE7F3),
                icon = Icons.Rounded.ShoppingBag
            )
            "iné", "ine" -> CategoryVisual(
                color = Color(0xFF475569),
                containerColor = Color(0xFFE2E8F0),
                icon = Icons.Rounded.MoreHoriz
            )
            else -> {
                val color = fallbackColors[abs(normalized.hashCode()) % fallbackColors.size]
                CategoryVisual(
                    color = color,
                    containerColor = color.copy(alpha = 0.14f),
                    icon = Icons.Rounded.Category
                )
            }
        }
    }
}
