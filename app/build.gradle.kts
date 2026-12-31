plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.argisofttechnology.argialarm"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.argisofttechnology.argialarm"
        minSdk = 23
        targetSdk = 36
        versionCode = 2
        versionName = "1.0.1"
        ndk {
            // Las mismas dos arquitecturas que el resto de la suite: el guardian trae
            // biblioteca nativa y sin sus .so la instalacion se rompe en telefonos de 32 bits.
            abiFilters += listOf("armeabi-v7a", "arm64-v8a")
        }
    }

    buildTypes {
        release {
            // Sin ofuscar: el codigo nativo ya va compilado y R8 sobre JNI y los receptores
            // solo anade formas de romper algo que aqui no se puede probar en un telefono.
            isMinifyEnabled = false
        }
    }

    buildFeatures {
        buildConfig = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            it.maxHeapSize = "900m"
            it.jvmArgs("-XX:MaxMetaspaceSize=400m")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        // Los textos llevan acentos: sin esto, javac los lee mal.
        encoding = "UTF-8"
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":argi-guard"))
    implementation("androidx.core:core-ktx:1.13.1")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
}
