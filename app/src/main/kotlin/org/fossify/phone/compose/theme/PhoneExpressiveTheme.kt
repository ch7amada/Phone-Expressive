package org.fossify.phone.compose.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import org.fossify.commons.extensions.areSystemAnimationsEnabled
import org.fossify.commons.extensions.isCredentialStorageAvailable
import org.fossify.phone.extensions.config
import org.fossify.phone.helpers.PhoneAppearance

@Immutable
data class PhoneSemanticColors(
    val incomingCall: Color,
    val outgoingCall: Color,
    val missedCall: Color,
    val acceptCallContainer: Color,
    val onAcceptCallContainer: Color,
    val declineCallContainer: Color,
    val onDeclineCallContainer: Color,
    val onHoldContainer: Color,
    val onHoldContent: Color,
)

private val LightPhoneSemanticColors = PhoneSemanticColors(
    incomingCall = Color(0xFF1565C0),
    outgoingCall = Color(0xFF1B7A43),
    missedCall = Color(0xFFBA1A1A),
    acceptCallContainer = Color(0xFF1B873F),
    onAcceptCallContainer = Color(0xFFFFFFFF),
    declineCallContainer = Color(0xFFDC362E),
    onDeclineCallContainer = Color(0xFFFFFFFF),
    onHoldContainer = Color(0xFFFFE082),
    onHoldContent = Color(0xFF2B2100),
)

private val DarkPhoneSemanticColors = PhoneSemanticColors(
    incomingCall = Color(0xFF90CAF9),
    outgoingCall = Color(0xFF7BD89E),
    missedCall = Color(0xFFFF897D),
    acceptCallContainer = Color(0xFF2EA44F),
    onAcceptCallContainer = Color(0xFF00210A),
    declineCallContainer = Color(0xFFF25C54),
    onDeclineCallContainer = Color(0xFF3B0806),
    onHoldContainer = Color(0xFF534300),
    onHoldContent = Color(0xFFFFE082),
)

internal fun phoneSemanticColors(darkTheme: Boolean): PhoneSemanticColors {
    return if (darkTheme) DarkPhoneSemanticColors else LightPhoneSemanticColors
}

val LocalPhoneColors = staticCompositionLocalOf { LightPhoneSemanticColors }
val LocalReducedMotion = staticCompositionLocalOf { false }
internal val LocalPhoneAppearance = compositionLocalOf { PhoneAppearance() }

internal fun connectedRowShape(
    first: Boolean,
    last: Boolean,
    outerCorner: Dp = 24.dp,
    innerCorner: Dp = 6.dp,
): RoundedCornerShape {
    val top = if (first) outerCorner else innerCorner
    val bottom = if (last) outerCorner else innerCorner
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val PhoneExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
    largeIncreased = RoundedCornerShape(28.dp),
    extraLargeIncreased = RoundedCornerShape(32.dp),
    extraExtraLarge = RoundedCornerShape(44.dp),
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val PhoneExpressiveTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 57.sp,
        lineHeight = 64.sp,
        letterSpacing = (-0.25).sp,
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 44.sp,
        lineHeight = 52.sp,
        letterSpacing = (-0.2).sp,
    ),
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.25).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.2).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.1).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.1.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.3.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp,
    ),
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PhoneExpressiveTheme(
    forceDarkSurface: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val preview = LocalInspectionMode.current
    val configuration = LocalConfiguration.current
    val systemDark = isSystemInDarkTheme()
    val config = remember(context, preview) {
        if (!preview && context.isCredentialStorageAvailable) context.config else null
    }
    var appearance by remember(config) { mutableStateOf(config?.appearance ?: PhoneAppearance()) }
    var resumeCount by remember { mutableIntStateOf(0) }

    if (config != null) {
        DisposableEffect(config) {
            val stopObserving = config.observeAppearance { appearance = it }
            onDispose(stopObserving)
        }
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
            appearance = config.appearance
            resumeCount++
        }
    }

    val effectiveDark = forceDarkSurface || appearance.mode.isDark(systemDark)
    val colorScheme = remember(context, configuration, effectiveDark, appearance.palette, resumeCount) {
        val base = context.phoneColorScheme(appearance.palette, effectiveDark)
        base.copy(surface = lerp(base.surface, base.primary, 0.04f))
    }

    val reducedMotion = !context.areSystemAnimationsEnabled
    val motionScheme = if (reducedMotion) MotionScheme.standard() else MotionScheme.expressive()
    val phoneColors = if (effectiveDark) DarkPhoneSemanticColors else LightPhoneSemanticColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !effectiveDark
                controller.isAppearanceLightNavigationBars = !effectiveDark
            }
        }
    }

    CompositionLocalProvider(
        LocalPhoneColors provides phoneColors,
        LocalReducedMotion provides reducedMotion,
        LocalPhoneAppearance provides appearance,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = motionScheme,
            shapes = PhoneExpressiveShapes,
            typography = PhoneExpressiveTypography,
            content = content,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun expressiveAvatarShape(seed: Int): Shape {
    val polygons = listOf(
        MaterialShapes.Cookie9Sided,
        MaterialShapes.Clover4Leaf,
        MaterialShapes.Sunny,
        MaterialShapes.SoftBurst,
        MaterialShapes.Cookie7Sided,
        MaterialShapes.Puffy,
    )
    return polygons[Math.floorMod(seed, polygons.size)].toShape()
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun expressiveCallBackdropShape(): Shape = MaterialShapes.SoftBurst.toShape()

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun expressiveEmptyBadgeShape(): Shape = MaterialShapes.Cookie9Sided.toShape()

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun expressiveSpeedDialBadgeShape(): Shape = MaterialShapes.Clover4Leaf.toShape()
