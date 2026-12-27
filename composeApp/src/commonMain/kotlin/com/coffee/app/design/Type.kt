package com.coffee.app.design

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.coffee.app.resources.Res
import com.coffee.app.resources.fraunces_bold
import com.coffee.app.resources.fraunces_medium
import com.coffee.app.resources.fraunces_regular
import com.coffee.app.resources.fraunces_semibold
import com.coffee.app.resources.inter_bold
import com.coffee.app.resources.inter_medium
import com.coffee.app.resources.inter_regular
import com.coffee.app.resources.inter_semibold
import org.jetbrains.compose.resources.Font

@Composable
fun interFamily(): FontFamily = FontFamily(
    Font(Res.font.inter_regular, FontWeight.Normal),
    Font(Res.font.inter_medium, FontWeight.Medium),
    Font(Res.font.inter_semibold, FontWeight.SemiBold),
    Font(Res.font.inter_bold, FontWeight.Bold),
)

// Fraunces: a soft optical serif. Used only for warm display moments (greeting, quotes).
@Composable
fun frauncesFamily(): FontFamily = FontFamily(
    Font(Res.font.fraunces_regular, FontWeight.Normal),
    Font(Res.font.fraunces_medium, FontWeight.Medium),
    Font(Res.font.fraunces_semibold, FontWeight.SemiBold),
    Font(Res.font.fraunces_bold, FontWeight.Bold),
)

@Composable
fun coffeeTypography(): Typography {
    val inter = interFamily()
    val fr = frauncesFamily()
    return Typography(
        displayLarge = TextStyle(fontFamily = fr, fontWeight = FontWeight.SemiBold, fontSize = 40.sp, lineHeight = 46.sp, letterSpacing = (-0.5).sp),
        displayMedium = TextStyle(fontFamily = fr, fontWeight = FontWeight.SemiBold, fontSize = 32.sp, lineHeight = 38.sp, letterSpacing = (-0.25).sp),
        displaySmall = TextStyle(fontFamily = fr, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, lineHeight = 32.sp),

        headlineLarge = TextStyle(fontFamily = fr, fontWeight = FontWeight.Medium, fontSize = 24.sp, lineHeight = 30.sp),
        headlineMedium = TextStyle(fontFamily = inter, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
        headlineSmall = TextStyle(fontFamily = inter, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 25.sp),

        titleLarge = TextStyle(fontFamily = inter, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
        titleMedium = TextStyle(fontFamily = inter, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp, letterSpacing = 0.1.sp),
        titleSmall = TextStyle(fontFamily = inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),

        bodyLarge = TextStyle(fontFamily = inter, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
        bodyMedium = TextStyle(fontFamily = inter, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 21.sp),
        bodySmall = TextStyle(fontFamily = inter, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),

        labelLarge = TextStyle(fontFamily = inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp, letterSpacing = 0.1.sp),
        labelMedium = TextStyle(fontFamily = inter, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp),
        labelSmall = TextStyle(fontFamily = inter, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 15.sp, letterSpacing = 0.4.sp),
    )
}

// A dedicated warm style for displayed quotes (Fraunces italic-leaning, generous height).
@Composable
fun quoteTextStyle(): TextStyle = TextStyle(
    fontFamily = frauncesFamily(),
    fontWeight = FontWeight.Medium,
    fontSize = 22.sp,
    lineHeight = 32.sp,
    letterSpacing = (-0.2).sp,
)
