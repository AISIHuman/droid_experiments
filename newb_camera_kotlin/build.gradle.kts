// Root build file: only declares the plugin version. Each app applies it.
// AGP 9 compiles Kotlin itself, so no separate Kotlin plugin is needed.
plugins {
    id("com.android.application") version "9.1.0" apply false
}
