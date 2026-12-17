plugins {
    // R8 9.3.x is required to dex the Java 25 bytecode shipped by LiteRT-LM 0.20.1.
    id("com.android.application") version "9.3.0" apply false
    id("org.jetbrains.kotlin.android") version "2.4.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false
}
