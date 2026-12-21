import com.android.build.api.artifact.ScopedArtifact
import com.android.build.api.variant.ScopedArtifacts
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    alias(libs.plugins.library)
    alias(libs.plugins.serialization)
    alias(libs.plugins.junit)
    id("jacoco")
    id("maven-publish")
}

android {
    namespace = "xyz.teamgravity.coresdkandroid"

    compileSdk {
        version = release(libs.versions.sdk.compile.major.get().toInt()) {
            minorApiLevel = libs.versions.sdk.compile.minor.get().toInt()
        }
    }

    defaultConfig {
        minSdk = libs.versions.sdk.min.get().toInt()
        consumerProguardFiles.add(file("proguard-rules.pro"))
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        testInstrumentationRunnerArguments["runnerBuilder"] = "de.mannodermaus.junit5.AndroidJUnit5Builder"

        aarMetadata {
            minCompileSdk = libs.versions.sdk.compile.major.get().toInt()
        }
    }

    buildTypes {
        debug {
            enableUnitTestCoverage = true
            enableAndroidTestCoverage = true
        }
    }

    lint {
        targetSdk = libs.versions.sdk.target.get().toInt()
    }

    testCoverage {
        jacocoVersion = libs.versions.jacoco.get()
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    testFixtures {
        enable = true
    }

    publishing {
        singleVariant("release") {
            withSourcesJar()
            withJavadocJar()
        }
    }
}

dependencies {
    // core
    implementation(libs.core)

    // activity
    implementation(libs.activity)

    // preferences
    implementation(libs.preferences)
    implementation(libs.preferences.tink)

    // update
    implementation(libs.update)

    // review
    implementation(libs.review)

    // coroutines
    implementation(libs.coroutines)
    implementation(libs.coroutines.android)
    implementation(libs.coroutines.services)
    implementation(libs.coroutines.test)

    // serialization
    implementation(libs.serialization)

    // reflect
    implementation(libs.reflect)

    // timber
    implementation(libs.timber)

    // test fixtures
    testFixturesImplementation(libs.preferences)
    testFixturesImplementation(libs.preferences.tink)
    testFixturesImplementation(libs.review)
    testFixturesImplementation(libs.coroutines)

    // test
    testImplementation(platform(libs.junit))
    compileOnly(libs.junit.api)
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.assertk)
    testImplementation(libs.turbine)

    // android test
    androidTestImplementation(platform(libs.junit))
    androidTestImplementation(libs.junit.jupiter)
    androidTestImplementation(libs.junit.android.core)
    androidTestRuntimeOnly(libs.junit.android.runner)
    androidTestImplementation(libs.test.core)
    androidTestImplementation(libs.test.runner)
    androidTestImplementation(libs.assertk)
    androidTestImplementation(libs.turbine)
}

publishing {
    publications {
        register<MavenPublication>("release") {
            groupId = "com.github.raheemadamboev"
            artifactId = "core-sdk-android"
            version = "1.0.49"

            afterEvaluate {
                from(components["release"])
            }
        }
    }
}

// Test fixtures hold the fakes of the tests. AGP would publish them as an extra test-fixtures AAR, so both of their
// variants are skipped. A renamed variant fails the lookup and stops the build instead of publishing the fakes.
afterEvaluate {
    val component = components["release"] as AdhocComponentWithVariants
    component.withVariantsFromConfiguration(configurations["releaseTestFixturesVariantReleaseApiPublication"]) { skip() }
    component.withVariantsFromConfiguration(configurations["releaseTestFixturesVariantReleaseRuntimePublication"]) { skip() }
}

junitPlatform {
    jacocoOptions {
        taskGenerationEnabled = false
    }
}

jacoco {
    toolVersion = libs.versions.jacoco.get()
}

// The coverage of the JVM tests and the device tests in one report. The classes come from the variant API, so their
// folders are not hard-coded; only the device data is found by a pattern, because its folder carries the device name.
interface CoverageClasses {

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    val jars: ListProperty<RegularFile>

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    val directories: ListProperty<Directory>
}

abstract class CombinedCoverageReport : JacocoReport(), CoverageClasses

abstract class CombinedCoverageVerification : JacocoCoverageVerification(), CoverageClasses

fun <T> T.combineCoverage() where T : JacocoReportBase, T : CoverageClasses {
    // executionData(task) only orders the report after the task, so both test tasks are dependencies as well.
    dependsOn("testDebugUnitTest", "connectedDebugAndroidTest")
    executionData(tasks.getByName("testDebugUnitTest"))
    executionData.from(layout.buildDirectory.dir("outputs/code_coverage/debugAndroidTest/connected").map { it.asFileTree.matching { include("**/*.ec") } })
    sourceDirectories.from(layout.projectDirectory.dir("src/main/java"))
    classDirectories.from(directories.map { dirs -> dirs.map { it.asFileTree.matching { exclude("**/BuildConfig.class") } } })
    classDirectories.from(jars)
}

val combinedCoverageReport = tasks.register<CombinedCoverageReport>("createDebugCombinedCoverageReport") {
    group = "reporting"
    description = "Runs the unit tests and the device tests, and writes one coverage report of both."
    combineCoverage()
    reports {
        html.required = true
        xml.required = true
    }
}

val combinedCoverageVerification = tasks.register<CombinedCoverageVerification>("verifyDebugCombinedCoverage") {
    group = "verification"
    description = "Runs the unit tests and the device tests, and fails when they cover less than 85% of the lines."
    combineCoverage()
    violationRules {
        rule {
            limit {
                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = "0.85".toBigDecimal()
            }
        }
    }
}

androidComponents {
    onVariants(selector().withBuildType("debug")) { variant ->
        variant.artifacts.forScope(ScopedArtifacts.Scope.PROJECT)
            .use(combinedCoverageReport)
            .toGet(ScopedArtifact.CLASSES, CoverageClasses::jars, CoverageClasses::directories)
        variant.artifacts.forScope(ScopedArtifacts.Scope.PROJECT)
            .use(combinedCoverageVerification)
            .toGet(ScopedArtifact.CLASSES, CoverageClasses::jars, CoverageClasses::directories)
    }
}

tasks.withType<KotlinCompile>().configureEach {
    compilerOptions {
        freeCompilerArgs.addAll(
            "-opt-in=kotlinx.coroutines.ExperimentalCoroutinesApi"
        )
    }
}