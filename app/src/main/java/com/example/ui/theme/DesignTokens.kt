package com.example.ui.theme

import androidx.compose.ui.unit.dp

/**
 * Reusable spacing tokens aligned to a 4dp / 8dp grid for consistent,
 * clutter-free vertical rhythm and whitespace across BA Quest.
 */
object BAQuestSpacing {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val elementGap = 12.dp
    val md = 16.dp
    val section = 24.dp
    val lg = 32.dp
    val screenHorizontal = 16.dp
    val screenHorizontalWide = 24.dp
    val cardPadding = 16.dp
}

/**
 * Consistent corner radii tokens across cards, controls, badges, and sheets.
 */
object BAQuestRadii {
    val chip = 8.dp
    val button = 12.dp
    val card = 16.dp
    val sheet = 20.dp
    val dialog = 24.dp
    val pill = 999.dp
}

/**
 * Standardized border stroke widths for subtle structural separation.
 */
object BAQuestBorders {
    val Hairline = 1.dp
    val Focused = 1.5.dp
    val Emphasis = 2.dp
}

/**
 * Disciplined elevation levels favoring crisp tonal contrast and hairline borders.
 */
object BAQuestElevation {
    val None = 0.dp
    val Card = 0.dp
    val Subtle = 1.dp
    val Bar = 2.dp
    val Modal = 6.dp
}

/**
 * Accessibility and responsive layout sizing constraints.
 */
object BAQuestTouchTargets {
    val MinTarget = 48.dp
    val IconButtonSize = 48.dp
    val CompactButtonHeight = 48.dp
    val DrawerMinWidth = 280.dp
    val DrawerMaxWidth = 336.dp
    val MaxContentWidth = 680.dp
}
