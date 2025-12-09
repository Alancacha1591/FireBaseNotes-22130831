package com.example.firebasenotes.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// Esquema Oscuro (Usamos las versiones más claras de nuestros colores)
private val DarkColorScheme = darkColorScheme(
    primary = TealLight,
    onPrimary = CharcoalDark,
    secondary = OrangeSoft,
    onSecondary = CharcoalDark,
    background = CharcoalDark,
    onBackground = OffWhiteSurface,
    surface = Color(0xFF303030), // Un gris oscuro para tarjetas
    onSurface = OffWhiteSurface,
    error = ErrorRed
)

// Esquema Claro (Nuestra paleta principal)
private val LightColorScheme = lightColorScheme(
    primary = TealDeep,
    onPrimary = Color.White,
    secondary = OrangeBurnt,
    onSecondary = Color.White,
    background = CreamBackground,
    onBackground = CharcoalDark,
    surface = OffWhiteSurface,
    onSurface = CharcoalDark,
    error = ErrorRed
)

@Composable
fun FirebaseNotesTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Ponemos esto en false para forzar nuestra paleta personalizada
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            // Hacemos que la barra de estado coincida con el fondo o el primary
            window.statusBarColor = colorScheme.primary.toArgb()
            // Iconos blancos en barra de estado si el fondo es oscuro
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography, // Usamos la tipografía por defecto por ahora
        content = content
    )
}