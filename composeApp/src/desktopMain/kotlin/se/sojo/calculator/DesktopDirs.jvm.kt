package se.sojo.calculator

import java.io.File

/**
 * Per-user desktop storage for SOJO apps, grouped under one vendor folder
 * that follows each platform's convention:
 *
 * - Windows: `%LOCALAPPDATA%\SOJO.se\Calculator\`
 * - macOS: `~/Library/Application Support/SOJO.se/Calculator/`
 * - Linux: `$XDG_DATA_HOME/sojo.se/calculator/` for history and
 *   `$XDG_CONFIG_HOME/sojo.se/calculator/` for settings, defaulting to
 *   `~/.local/share` and `~/.config`.
 */
internal object DesktopDirs {
    private val osName = System.getProperty("os.name").orEmpty().lowercase()
    private val home = File(System.getProperty("user.home"))

    private fun env(name: String): String? =
        System.getenv(name)?.takeIf { it.isNotBlank() }

    private fun base(variable: String, fallback: String): File =
        File(env(variable) ?: File(home, fallback).path)

    val dataDir: File by lazy {
        when {
            osName.contains("win") ->
                File(base("LOCALAPPDATA", "AppData/Local"), "SOJO.se/Calculator")
            osName.contains("mac") ->
                File(home, "Library/Application Support/SOJO.se/Calculator")
            else ->
                File(base("XDG_DATA_HOME", ".local/share"), "sojo.se/calculator")
        }
    }

    val configDir: File by lazy {
        when {
            osName.contains("win") || osName.contains("mac") -> dataDir
            else -> File(base("XDG_CONFIG_HOME", ".config"), "sojo.se/calculator")
        }
    }

    /** Old location used before 1.0.2; read once and migrated. */
    val legacyDir: File
        get() = File(home, ".sojo-calculator")
}
