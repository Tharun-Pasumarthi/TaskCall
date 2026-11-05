package com.taskcall.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Primary Branding - Modern Deep Space Blue & Vibrant Teal
val PrimaryLight = Color(0xFF0284C7)
val OnPrimaryLight = Color(0xFFFFFFFF)
val PrimaryContainerLight = Color(0xFFE0F2FE)
val OnPrimaryContainerLight = Color(0xFF0369A1)

val SecondaryLight = Color(0xFF6366F1)
val OnSecondaryLight = Color(0xFFFFFFFF)
val SecondaryContainerLight = Color(0xFFEEF2FF)
val OnSecondaryContainerLight = Color(0xFF4338CA)

val TertiaryLight = Color(0xFF8B5CF6)
val OnTertiaryLight = Color(0xFFFFFFFF)
val TertiaryContainerLight = Color(0xFFF3E8FF)
val OnTertiaryContainerLight = Color(0xFF6D28D9)

val BackgroundLight = Color(0xFFF8FAFC)
val OnBackgroundLight = Color(0xFF0F172A)
val SurfaceLight = Color(0xFFFFFFFF)
val OnSurfaceLight = Color(0xFF0F172A)
val SurfaceVariantLight = Color(0xFFF1F5F9)
val OnSurfaceVariantLight = Color(0xFF475569)
val OutlineLight = Color(0xFF94A3B8)

// Dark Theme Colors - Cyber Midnight & Deep Slate
val PrimaryDark = Color(0xFF38BDF8)
val OnPrimaryDark = Color(0xFF082F49)
val PrimaryContainerDark = Color(0xFF0369A1)
val OnPrimaryContainerDark = Color(0xFFE0F2FE)

val SecondaryDark = Color(0xFF818CF8)
val OnSecondaryDark = Color(0xFF1E1B4B)
val SecondaryContainerDark = Color(0xFF3730A3)
val OnSecondaryContainerDark = Color(0xFFEEF2FF)

val TertiaryDark = Color(0xFFA78BFA)
val OnTertiaryDark = Color(0xFF2E1065)
val TertiaryContainerDark = Color(0xFF5B21B6)
val OnTertiaryContainerDark = Color(0xFFF5F3FF)

val BackgroundDark = Color(0xFF090D16)
val OnBackgroundDark = Color(0xFFF8FAFC)
val SurfaceDark = Color(0xFF131B2E)
val OnSurfaceDark = Color(0xFFF8FAFC)
val SurfaceVariantDark = Color(0xFF1E293B)
val OnSurfaceVariantDark = Color(0xFF94A3B8)
val OutlineDark = Color(0xFF475569)

// Stitch / Call Action Accents
val CallAcceptGreen = Color(0xFF10B981)
val CallAcceptGlow = Color(0xFF34D399)
val CallAcceptDark = Color(0xFF064E3B)

val CallDeclineRed = Color(0xFFEF4444)
val CallDeclineGlow = Color(0xFFF87171)
val CallDeclineDark = Color(0xFF7F1D1D)

val CallSnoozeAmber = Color(0xFFF59E0B)
val CallSnoozeGlow = Color(0xFFFBBF24)
val CallSnoozeDark = Color(0xFF78350F)

// Priority Accents
val PriorityLow = Color(0xFF10B981)
val PriorityMedium = Color(0xFF38BDF8)
val PriorityHigh = Color(0xFFF59E0B)
val PriorityUrgent = Color(0xFFEF4444)

// Category Accent Colors
val CategoryPersonal = Color(0xFF38BDF8)
val CategoryWork = Color(0xFF818CF8)
val CategoryStudy = Color(0xFFA78BFA)
val CategoryHealth = Color(0xFF34D399)
val CategoryShopping = Color(0xFFF472B6)
val CategoryOther = Color(0xFFFBBF24)

// Premium Gradient Brushes
val GradientCallBackground = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF080D1A),
        Color(0xFF0E172E),
        Color(0xFF1E1B4B)
    )
)

val GradientCardPrimary = Brush.horizontalGradient(
    colors = listOf(
        Color(0xFF0284C7),
        Color(0xFF38BDF8)
    )
)

val GradientCardUrgent = Brush.horizontalGradient(
    colors = listOf(
        Color(0xFFB91C1C),
        Color(0xFFEF4444)
    )
)

val GradientSuccess = Brush.horizontalGradient(
    colors = listOf(
        Color(0xFF059669),
        Color(0xFF10B981)
    )
)
