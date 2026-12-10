package com.passvault.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.passvault.app.data.Category

/** The tint a category carries wherever it appears: badge, chip, section dot. */
val Category.accent: Color
    get() = when (this) {
        Category.Social -> Color(0xFF4F7FE5)
        Category.Finance -> Color(0xFF4FBF6A)
        Category.Work -> Color(0xFF6A5FE5)
        Category.Shopping -> Color(0xFFF5933F)
        Category.Email -> Color(0xFFE85A5A)
        Category.Entertainment -> Color(0xFF9A5FE5)
        Category.Gaming -> Color(0xFF4FB4E5)
        Category.Developer -> Color(0xFF7C8B9B)
        Category.Education -> Color(0xFFDFC13A)
        Category.Travel -> Color(0xFF4FC0A9)
        Category.Health -> Color(0xFFD25FC4)
        Category.Government -> Color(0xFFB0864F)
        Category.Other -> Color(0xFF8C9A94)
    }

val Category.icon: ImageVector
    get() = when (this) {
        Category.Social -> Icons.Rounded.People
        Category.Finance -> Icons.Rounded.AccountBalance
        Category.Work -> Icons.Rounded.Work
        Category.Shopping -> Icons.Rounded.ShoppingCart
        Category.Email -> Icons.Rounded.Email
        Category.Entertainment -> Icons.Rounded.Movie
        Category.Gaming -> Icons.Rounded.SportsEsports
        Category.Developer -> Icons.Rounded.Code
        Category.Education -> Icons.Rounded.School
        Category.Travel -> Icons.Rounded.Flight
        Category.Health -> Icons.Rounded.Favorite
        Category.Government -> Icons.Rounded.Gavel
        Category.Other -> Icons.Rounded.Label
    }
