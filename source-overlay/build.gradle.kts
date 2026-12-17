plugins {
    id("com.android.application") version "8.10.1" apply false
    // LiteRT-LM 0.20.x ships Kotlin 2.4 metadata; Kotlin 2.5 is the current stable toolchain.
    id("org.jetbrains.kotlin.android") version "2.4.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false
}
