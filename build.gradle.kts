plugins {
    id("com.android.application") version "8.13.2" apply false
    id("org.jetbrains.kotlin.android") version "2.2.21" apply false
}

// Lee argi-license.properties y deja las constantes y el encabezado C++ de la licencia.
// Lo necesita el guardian de la suite: sin la pimienta y la llave publica, la respuesta del
// lanzador no se puede comprobar.
apply(from = "argi-config.gradle.kts")
