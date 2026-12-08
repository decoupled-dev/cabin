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
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.roborazzi) apply false
    alias(libs.plugins.binary.compatibility.validator)
}

// ---------------------------------------------------------------- quality
// Rules and rationale: docs/quality.md. One entry point: tools/quality.sh.

/** Published library modules (samples are excluded from API and static gates). */
val libraryModules = setOf(
    "cabin-tokens", "cabin-compliance", "cabin-foundation", "cabin-views",
    "cabin-compose", "cabin-screens", "cabin-gauges",
)

apiValidation {
    // Public API dumps live in <module>/api/<module>.api (Cabin's api/current.txt).
    ignoredProjects.addAll(listOf("catalog", "kitchen-sink"))
}

subprojects {
    if (name in libraryModules) {
        apply(plugin = "io.gitlab.arturbosch.detekt")
        extensions.configure<io.gitlab.arturbosch.detekt.extensions.DetektExtension> {
            buildUponDefaultConfig = true
            config.setFrom(rootProject.file("config/detekt/detekt.yml"))
            baseline = file("detekt-baseline.xml")
            parallel = true
        }
        tasks.withType<io.gitlab.arturbosch.detekt.Detekt>().configureEach {
            exclude("**/*.generated.kt", "**/build/**")
            jvmTarget = "17"
            reports {
                html.required.set(true)
                sarif.required.set(true)
                xml.required.set(false)
                txt.required.set(false)
                md.required.set(false)
            }
        }
        tasks.withType<io.gitlab.arturbosch.detekt.DetektCreateBaselineTask>().configureEach {
            exclude("**/*.generated.kt", "**/build/**")
            jvmTarget = "17"
        }
        dependencies {
            add("detektPlugins", rootProject.libs.detekt.formatting)
        }
    }

    // Android Lint: same config for every Android module; existing issues live in
    // <module>/lint-baseline.xml so only new issues fail.
    plugins.withId("com.android.library") {
        extensions.configure<com.android.build.api.dsl.LibraryExtension> {
            lint {
                lintConfig = rootProject.file("config/lint/lint.xml")
                baseline = file("lint-baseline.xml")
                abortOnError = true
                warningsAsErrors = false
                checkDependencies = false
                sarifReport = true
                htmlReport = true
                xmlReport = false
            }
        }
    }
    plugins.withId("com.android.application") {
        extensions.configure<com.android.build.api.dsl.ApplicationExtension> {
            lint {
                lintConfig = rootProject.file("config/lint/lint.xml")
                baseline = file("lint-baseline.xml")
                abortOnError = true
                checkReleaseBuilds = false
                sarifReport = true
                htmlReport = true
                xmlReport = false
            }
        }
    }
}

// ---------------------------------------------------------------- publishing
// ADR 0010: dev.decoupled.cabin:cabin-* at one version (VERSION_NAME). Only
// the library modules publish; samples never do. Release AAR, sources jar and
// an empty javadoc jar (Maven Central requires one). Signing applies only when
// SIGNING_KEY / SIGNING_PASSWORD are set (release workflow).
//
//   ./gradlew publishAllPublicationsToLocalBuildRepository   -> build/repo
//
// Uploading build/repo to Maven Central is a separate, manual release step
// (docs/releasing.md).

subprojects {
    if (name !in libraryModules) return@subprojects
    val module = this
    apply(plugin = "maven-publish")

    plugins.withId("com.android.library") {
        extensions.configure<com.android.build.api.dsl.LibraryExtension> {
            publishing {
                singleVariant("release") { withSourcesJar() }
            }
        }
    }

    val javadocJar = tasks.register<Jar>("javadocJar") {
        archiveClassifier.set("javadoc")
        from(rootProject.file("README.md"))
    }

    // AGP adds the "release" component late; publish when it appears.
    components.matching { it.name == "release" }.configureEach {
        val component = this
        extensions.configure<PublishingExtension> {
            publications {
                create<MavenPublication>("release") {
                    from(component)
                    artifact(javadocJar)
                    groupId = providers.gradleProperty("GROUP").get()
                    artifactId = module.name
                    version = providers.gradleProperty("VERSION_NAME").get()
                    pom {
                        name.set(module.name)
                        description.set(
                            "Cabin: an AAOS design language and dual (Compose and Views) UI kit. " +
                                "Module ${module.name}.",
                        )
                        url.set("https://github.com/decoupled-dev/cabin")
                        licenses {
                            license {
                                name.set("The Apache License, Version 2.0")
                                url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                                distribution.set("repo")
                            }
                        }
                        developers {
                            developer {
                                id.set("cabin")
                                name.set("The Cabin Authors")
                                url.set("https://github.com/decoupled-dev/cabin")
                            }
                        }
                        scm {
                            url.set("https://github.com/decoupled-dev/cabin")
                            connection.set("scm:git:https://github.com/decoupled-dev/cabin.git")
                            developerConnection.set("scm:git:ssh://git@github.com/decoupled-dev/cabin.git")
                        }
                    }
                }
            }
            repositories {
                maven {
                    name = "LocalBuild"
                    url = uri(rootProject.layout.buildDirectory.dir("repo"))
                }
            }
        }

        val signingKey = providers.environmentVariable("SIGNING_KEY").orNull
        if (signingKey != null) {
            apply(plugin = "signing")
            extensions.configure<SigningExtension> {
                useInMemoryPgpKeys(signingKey, providers.environmentVariable("SIGNING_PASSWORD").orNull)
                sign(extensions.getByType<PublishingExtension>().publications["release"])
            }
        }
    }
}
