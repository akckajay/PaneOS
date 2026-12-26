package com.paneos.app.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.paneos.app.R

val SelawikFontFamily = FontFamily(
    Font(resId = R.font.selawik_regular, weight = FontWeight.Normal),
    Font(resId = R.font.selawik_semibold, weight = FontWeight.SemiBold),
    Font(resId = R.font.selawik_bold, weight = FontWeight.Bold)
)

@Immutable
data class PaneTypography(
    val caption: TextStyle = TextStyle(
        fontFamily = SelawikFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    val body: TextStyle = TextStyle(
        fontFamily = SelawikFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    val bodySemibold: TextStyle = TextStyle(
        fontFamily = SelawikFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    val largeBody: TextStyle = TextStyle(
        fontFamily = SelawikFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    val subtitle: TextStyle = TextStyle(
        fontFamily = SelawikFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp
    ),
    val title: TextStyle = TextStyle(
        fontFamily = SelawikFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 36.sp
    )
)

val LocalPaneTypography = staticCompositionLocalOf { PaneTypography() }
