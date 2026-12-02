package com.example.ui.components

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Material 3 adaptive width classes derived dynamically from container constraints
 * (BoxWithConstraints), ensuring clean adaptation across phones, foldables, multi-window,
 * and tablets.
 */
enum class AppWindowWidthClass {
    COMPACT,
    MEDIUM,
    EXPANDED;

    val isTabletOrExpanded: Boolean
        get() = this == EXPANDED

    val isAtLeastMedium: Boolean
        get() = this == MEDIUM || this == EXPANDED
}

fun widthClassFor(maxWidth: Dp): AppWindowWidthClass = when {
    maxWidth < 600.dp -> AppWindowWidthClass.COMPACT
    maxWidth < 840.dp -> AppWindowWidthClass.MEDIUM
    else -> AppWindowWidthClass.EXPANDED
}

fun horizontalScreenPadding(widthClass: AppWindowWidthClass): Dp = when (widthClass) {
    AppWindowWidthClass.COMPACT -> 16.dp
    AppWindowWidthClass.MEDIUM -> 24.dp
    AppWindowWidthClass.EXPANDED -> 24.dp
}
