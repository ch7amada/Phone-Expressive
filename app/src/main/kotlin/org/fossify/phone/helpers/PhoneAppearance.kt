package org.fossify.phone.helpers

enum class PhoneThemeMode {
    System, Dark, Light;

    fun isDark(systemDark: Boolean): Boolean = when (this) {
        System -> systemDark
        Dark -> true
        Light -> false
    }
}

enum class PhonePalette {
    System, Indigo, Teal, Violet, Plum,
}

data class PhoneAppearance(
    val mode: PhoneThemeMode = PhoneThemeMode.System,
    val palette: PhonePalette = PhonePalette.System,
)
