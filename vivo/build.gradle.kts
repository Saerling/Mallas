@file:OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
// La interfaz de la app corriendo en un navegador: compila los mismos archivos de app/ (los copia prep.py) para verla y opinar.
plugins { kotlin("multiplatform") version "2.1.21"; id("org.jetbrains.compose") version "1.8.2"; kotlin("plugin.compose") version "2.1.21" }
kotlin {
    wasmJs { outputModuleName = "mallas"; browser(); binaries.executable() }
    sourceSets { val wasmJsMain by getting { kotlin.srcDir("shims"); kotlin.srcDir("gen"); dependencies { implementation(compose.runtime); implementation(compose.foundation); implementation(compose.animation); implementation(compose.ui) } } }
}
