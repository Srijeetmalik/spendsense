package com.spendsense.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.LocalAtm
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.spendsense.app.data.Category
import com.spendsense.app.ui.theme.categoryColor

fun categoryIcon(category: Category): ImageVector = when (category) {
    Category.FOOD -> Icons.Rounded.Restaurant
    Category.GROCERIES -> Icons.Rounded.ShoppingBasket
    Category.SHOPPING -> Icons.Rounded.ShoppingBag
    Category.TRANSPORT -> Icons.Rounded.DirectionsBus
    Category.BILLS -> Icons.AutoMirrored.Rounded.ReceiptLong
    Category.ENTERTAINMENT -> Icons.Rounded.Movie
    Category.HEALTH -> Icons.Rounded.MedicalServices
    Category.TRAVEL -> Icons.Rounded.Flight
    Category.EDUCATION -> Icons.Rounded.School
    Category.INVESTMENTS -> Icons.AutoMirrored.Rounded.ShowChart
    Category.CASH -> Icons.Rounded.LocalAtm
    Category.TRANSFERS -> Icons.Rounded.SwapHoriz
    Category.INCOME -> Icons.Rounded.Payments
    Category.OTHER -> Icons.Rounded.Category
}

@Composable
fun CategoryIcon(
    category: Category,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp
) {
    val color = categoryColor(category)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = categoryIcon(category),
            contentDescription = category.label,
            tint = color,
            modifier = Modifier.size(iconSize)
        )
    }
}
