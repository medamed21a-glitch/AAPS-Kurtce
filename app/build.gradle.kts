import java.text.SimpleDateFormat
import java.util.Date

plugins {
    alias(libs.plugins.compose.compiler)
    id("com.android.application")
    id("com.google.gms.google-services")
    id("com.google.firebase.crashlytics")
    id("android-app-dependencies")
    id("test-app-dependencies")
    id("jacoco-app-dependencies")
    // Metro must be applied here too: createGraphFactory is a compiler intrinsic, not a library call, so
    // the module that CREATES a graph needs the plugin. Koin needed no such thing (koinApplication is
    // an ordinary function) and kotlin-inject only needed the generated create() on the classpath.
    // It must come AFTER the plugin that registers the kotlin extension, or it fails to apply.
    alias(libs.plugins.metro)
}

repositories {
    mavenCentral()
    google()
}

fun generateDate(): String {
    val stringBuilder: StringBuilder = StringBuilder()
    // showing only date prevents app to rebuild everytime
    stringBuilder.append(SimpleDateFormat("yyyy.MM.dd").format(Date()))
    return stringBuilder.toString()
}

fun isMaster(): Boolean = !Versions.appVersion.contains("-")

// The git facts come from buildSrc `Git.kt`, shared with the other shells. Read once each, because
// every read starts git.
val gitBuild = providers.gitDescribe()
val gitAllCommitted = providers.gitAllCommitted()

/**
 * Which module owns which string names, generated rather than hand written.
 *
 * Android resolves through AAPT, so this registers the `R.string` id maps and every translation
 * keeps working. The list is `StringOwnerModules.ALL`, shared with the desktop and iOS shells, so a
 * module cannot be registered on one platform and forgotten on another.
 */
val generateAppStringOwners = tasks.register<GenerateStringOwnerRegistryTask>("generateAppStringOwners") {
    owners.set(StringOwnerModules.ALL)
    packageName.set("app.aaps.di")
    objectName.set("GeneratedStringOwners")
    useResourceIds.set(true)
    outputDir.set(layout.buildDirectory.dir("generated/stringOwners"))
}

// AGP will not take a Provider through the SourceSet API, so the directory is attached per variant.
// addGeneratedSourceDirectory also wires the task dependency, which a bare srcDir would not.
androidComponents {
    onVariants { variant ->
        variant.sources.kotlin?.addGeneratedSourceDirectory(generateAppStringOwners, GenerateStringOwnerRegistryTask::outputDir)
    }
}

android {
    namespace = "app.aaps"

    defaultConfig {
        minSdk = Versions.minSdk
        targetSdk = Versions.targetSdk

        buildConfigField("String", "VERSION", "\"$version\"")
        buildConfigField("String", "BUILDVERSION", "\"$gitBuild-${generateDate()}\"")
        buildConfigField("String", "REMOTE", "\"${providers.gitRemoteUrl()}\"")
        buildConfigField("String", "HEAD", "\"$gitBuild\"")
        buildConfigField("String", "COMMITTED", "\"$gitAllCommitted\"")

        // Runner for instrumentation tests in this module.
        testInstrumentationRunner = "app.aaps.runners.AapsTestRunner"
    }

    flavorDimensions += "standard"
    productFlavors {
        create("full") {
            isDefault = true
            applicationId = "info.nightscout.androidaps"
            dimension = "standard"
            resValue("string", "app_name", "AAPS Kurdî")
            versionName = Versions.appVersion
            manifestPlaceholders["appIcon"] = "@mipmap/ic_launcher"
            manifestPlaceholders["appIconRound"] = "@mipmap/ic_launcher_round"
        }
        create("pumpcontrol") {
            applicationId = "info.nightscout.aapspumpcontrol"
            dimension = "standard"
            resValue("string", "app_name", "Pumpcontrol")
            versionName = Versions.appVersion + "-pumpcontrol"
            manifestPlaceholders["appIcon"] = "@mipmap/ic_pumpcontrol"
            manifestPlaceholders["appIconRound"] = "@null"
        }
        create("aapsclient") {
            applicationId = "info.nightscout.aapsclient"
            dimension = "standard"
            resValue("string", "app_name", "AAPSClient")
            versionName = Versions.appVersion + "-aapsclient"
            manifestPlaceholders["appIcon"] = "@mipmap/ic_yellowowl"
            manifestPlaceholders["appIconRound"] = "@mipmap/ic_yellowowl"
        }
        create("aapsclient2") {
            applicationId = "info.nightscout.aapsclient2"
            dimension = "standard"
            resValue("string", "app_name", "AAPSClient2")
            versionName = Versions.appVersion + "-aapsclient2"
            manifestPlaceholders["appIcon"] = "@mipmap/ic_blueowl"
            manifestPlaceholders["appIconRound"] = "@mipmap/ic_blueowl"
        }
        create("aapsclient3") {
            applicationId = "info.nightscout.aapsclient3"
            dimension = "standard"
            resValue("string", "app_name", "AAPSClient3")
            versionName = Versions.appVersion + "-aapsclient3"
            manifestPlaceholders["appIcon"] = "@mipmap/ic_greenowl"
            manifestPlaceholders["appIconRound"] = "@mipmap/ic_greenowl"
        }
    }

    useLibrary("org.apache.http.legacy")

    buildFeatures {
        buildConfig = true
        compose = true
        resValues = true
    }

    sourceSets {
        getByName("aapsclient2") { kotlin.directories.add("src/aapsclient/kotlin") }
        getByName("aapsclient3") { kotlin.directories.add("src/aapsclient/kotlin") }

        val pumpTestSources = mapOf(
            ":pump:carelevo" to "src/androidTestPumps/carelevo/kotlin",
            ":pump:dana:common" to "src/androidTestPumps/dana/common/kotlin",
            ":pump:dana:danar" to "src/androidTestPumps/dana/danar/kotlin",
            ":pump:dana:danars" to "src/androidTestPumps/dana/danars/kotlin",
            ":pump:diaconn" to "src/androidTestPumps/diaconn/kotlin",
            ":pump:equil" to "src/androidTestPumps/equil/kotlin"
        )
        listOf("androidTestFull", "androidTestPumpcontrol").forEach { name ->
            findByName(name)?.let { set ->
                pumpTestSources.forEach { (path, dir) ->
                    if (rootProject.findProject(path) != null) set.kotlin.directories.add(dir)
                }
            }
        }
    }
}

dependencies {
    implementation(project(":shared:impl"))
    implementation(project(":core:data"))
    implementation(project(":core:objects"))
    implementation(project(":core:interfaces"))
    implementation(project(":core:keys"))
    implementation(project(":core:nssdk"))
    implementation(project(":core:utils"))
    implementation(project(":core:ui"))
    implementation(project(":ui"))
    implementation(project(":appshell"))
    implementation(project(":implementation"))
    implementation(project(":database:impl"))
    implementation(project(":database:persistence"))
    implementation(project(":pump:virtual"))
    implementation(project(":workflow"))

    val pumpExclusions = setOf(":pump:virtual")
    rootProject.subprojects
        .filter { it.path.startsWith(":pump:") && it.path !in pumpExclusions && it.buildFile.exists() }
        .forEach {
            "fullImplementation"(project(it.path))
            "pumpcontrolImplementation"(project(it.path))
        }

    implementation(libs.androidx.core)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.lifecycle.process)

    testImplementation(project(":shared:tests"))
    androidTestImplementation(project(":shared:tests"))
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.androidx.test.uiautomator)
    androidTestImplementation(libs.androidx.work.testing)
    androidTestImplementation(libs.org.skyscreamer.jsonassert)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.org.mozilla.rhino)

    debugImplementation(libs.com.squareup.leakcanary.android)

    // MainApp
    implementation(libs.com.uber.rxdogtag2.rxdogtag)
    // Remote config
    api(libs.com.google.firebase.config)
    // Navigation Compose
    api(libs.jetbrains.androidx.compose.navigation)
}

println("-------------------")
println("isMaster: ${isMaster()}")
val gitAvailable = providers.gitAvailable()
println("gitAvailable: $gitAvailable")
println("allCommitted: $gitAllCommitted")
println("-------------------")

if (!gitAvailable) {
    throw GradleException("GIT system is not available. On Windows try to run Android Studio as an Administrator. Check if GIT is installed and Studio have permissions to use it")
}
if (isMaster() && !gitAllCommitted) {
    throw GradleException("There are uncommitted changes. Clone sources again as described in wiki and do not allow gradle update")
}
