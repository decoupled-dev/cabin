/*
 * Copyright (C) 2026 The Cabin Authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "dev.decoupled.cabin.catalog"
    compileSdk = libs.versions.androidCompileSdk.get().toInt()

    defaultConfig {
        applicationId = "dev.decoupled.cabin.catalog"
        minSdk = libs.versions.androidMinSdk.get().toInt()
        targetSdk = libs.versions.androidTargetSdk.get().toInt()
        versionCode = 1
        versionName = "0.1.0-alpha"
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.isReturnDefaultValues = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    // Thin sample: depends on product modules; product modules must never depend back.
    implementation(project(":cabin-compose"))
    implementation(project(":cabin-screens"))
    implementation(project(":cabin-views"))
    implementation(project(":cabin-gauges"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.runtime)
    implementation(libs.androidx.compose.ui.tooling.preview)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.compose.ui.test.manifest)
    testImplementation(libs.roborazzi)
    // An app module only merges the test activity into the debug manifest.
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

// Kit goldens (docs/quality.md): one image per catalog row, every look in both
// schemes, Compose beside Views. Record with
// ./gradlew :catalog:recordRoborazziDebug, gate with verifyRoborazziDebug.
// Goldens are test inputs: a changed or deleted golden must re-run the test.
tasks.withType<Test>().configureEach {
    inputs.dir("src/test/screenshots").withPropertyName("roborazziGoldens").optional()
    maxHeapSize = "3g"
    System.getProperty("cabin.kit.only")?.let { systemProperty("cabin.kit.only", it) }
}
// Goldens are a debug gate: the release variant has no test activity to host them.
tasks.matching { it.name == "testReleaseUnitTest" }.configureEach {
    (this as Test).filter.excludeTestsMatching("*KitGoldensTest")
}
