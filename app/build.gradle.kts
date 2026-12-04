plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "io.github.boulea7.slidespace"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.github.boulea7.slidespace"
        minSdk = 32
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        ndk { abiFilters.add("arm64-v8a") }
        androidResources { noCompress += listOf(".bundle", ".glb", ".ktx", ".usdz") }
    }

    // Keep native arm64-v8a libraries uncompressed and 16 KB ELF page-aligned
    // (Android 16 / PICO Space Pro / Vibe Lab contract).
    packaging {
        jniLibs {
            useLegacyPackaging = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }

    testOptions {
        unitTests {
            // Pure-Kotlin domain tests run on the JVM; the real org.json artifact
            // is added as testImplementation so Android's stub org.json does not throw.
            isReturnDefaultValues = true
            // Robolectric screenshot tests need the merged manifest/resources and
            // the real Android asset pipeline on the unit-test classpath.
            isIncludeAndroidResources = true
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.annotation)
    implementation(libs.androidx.appcompat)
    implementation(platform(libs.spatial.bom))
    implementation(libs.spatial.core)
    implementation(libs.spatial.foundation)
    implementation(libs.spatial.ui.platform)
    implementation(libs.spatial.ui.foundation)
    implementation(libs.spatial.ui.design)

    // Pure-Kotlin core domain / key-router unit tests (junit + real org.json).
    testImplementation(libs.junit)
    testImplementation(libs.org.json)

    // JVM Compose screenshot pipeline for the real inner window/leaf trees
    // (app/src/test/kotlin/.../screenshot). Roborazzi hosts the real Compose
    // content under Robolectric and writes PNGs; nothing here is packaged.
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)

    // Device/instrumented tests (assembleDebugAndroidTest compiles them; the
    // Spatial container and PdfRenderer checks run on a device/emulator).
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
}

// Directory the screenshot tests write PNGs into. The recordStoreScreens task
// points it at store/screens (committed store assets); plain
// testDebugUnitTest runs keep the default under app/build/store-screens so the
// normal unit-test task never mutates tracked store images.
val storeScreensDir: String =
    (project.findProperty("storeScreensDir")?.toString()
        ?: layout.buildDirectory.dir("store-screens").get().asFile.absolutePath)

// Absolute path to the pure-Kotlin domain kernel, consumed by DomainPurityTest
// via -Dslidespace.domain.dir so the scan never depends on the working directory.
val domainDir: String =
    rootProject.file("app/src/main/kotlin/io/github/boulea7/slidespace/domain").absolutePath

tasks.withType<Test>().configureEach {
    // Robolectric's interceptors reflect on JDK internals (FileDescriptor etc.)
    // when running on JDK 21; open the modules they touch.
    jvmArgs(
        "--add-opens=java.base/java.io=ALL-UNNAMED",
        "--add-opens=java.base/java.lang=ALL-UNNAMED",
        "--add-opens=java.base/java.util=ALL-UNNAMED",
    )
    // Roborazzi only rasterizes when record mode is on; the screenshot tests
    // always capture and assert the PNG was produced.
    systemProperty("roborazzi.test.record", "true")
    systemProperty("slidespace.domain.dir", domainDir)
    if (name == "testDebugUnitTest") {
        systemProperty("store.screens.dir", storeScreensDir)
    }
}

// Convenience entry point: render only the Roborazzi screenshot tests under the
// screenshot package and write the PNGs straight into store/screens/. Usage:
//   JAVA_HOME=$HOME/.local/share/mise/installs/java/temurin-21 \
//   ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew :app:recordStoreScreens
tasks.register<Test>("recordStoreScreens") {
    group = "store"
    description = "Render the real Compose inner window/leaf trees on the JVM into store/screens/."
    val unitTest = tasks.named("testDebugUnitTest").get() as Test
    testClassesDirs = unitTest.testClassesDirs
    classpath = unitTest.classpath
    workingDir = project.projectDir
    useJUnit()
    filter {
        includeTestsMatching("io.github.boulea7.slidespace.screenshot.*")
    }
    systemProperty("store.screens.dir", rootProject.file("store/screens").absolutePath)
    jvmArgs("-Xmx2048m", "-Dfile.encoding=UTF-8")
    testLogging {
        events(
            org.gradle.api.tasks.testing.logging.TestLogEvent.PASSED,
            org.gradle.api.tasks.testing.logging.TestLogEvent.FAILED,
            org.gradle.api.tasks.testing.logging.TestLogEvent.SKIPPED,
        )
        showStandardStreams = true
    }
}

// Required by PICO Spatial BOM so upstream Compose UI artifacts do not collide
// with the Spatial UI fork shipped by com.pico.spatial.
configurations.all {
    resolutionStrategy {
        exclude("androidx.compose.ui", "ui")
        exclude("androidx.compose.ui", "ui-graphics")
        exclude("androidx.compose.ui", "ui-text")
        exclude("androidx.compose.foundation", "foundation")
    }
}
