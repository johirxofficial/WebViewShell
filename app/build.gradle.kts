import java.util.Properties

// ---------------------------------------------------------------------------
//  Everything the app looks like and does comes from app-config.properties.
//  This script validates that file and generates Android resources from it,
//  so a typo produces a readable error instead of a cryptic aapt/Gradle
//  stack trace.
// ---------------------------------------------------------------------------

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val appConfigFile = rootProject.file("app-config.properties")
if (!appConfigFile.isFile) {
    throw GradleException("app-config.properties was not found in the project root.")
}

val appConfig = Properties().apply {
    // UTF-8 reader: app names and other values can use any language.
    appConfigFile.reader(Charsets.UTF_8).use { load(it) }
}

fun failConfig(message: String): Nothing =
    throw GradleException("app-config.properties -> $message")

/** Reads a key, falling back when it is missing or blank. */
fun cfg(key: String, fallback: String): String =
    appConfig.getProperty(key)?.trim()?.takeIf { it.isNotEmpty() } ?: fallback

fun cfgColor(key: String, fallback: String): String {
    val value = cfg(key, fallback)
    if (!value.matches(Regex("^#([0-9a-fA-F]{3}|[0-9a-fA-F]{6}|[0-9a-fA-F]{8})$"))) {
        failConfig("$key = \"$value\" is not a colour. Use #RGB, #RRGGBB or #AARRGGBB (keep the #).")
    }
    return value
}

fun cfgBool(key: String, fallback: String): String {
    val value = cfg(key, fallback).lowercase()
    if (value != "true" && value != "false") {
        failConfig("$key = \"$value\" must be true or false.")
    }
    return value
}

/**
 * Escapes a value so it can be written as an Android <string> resource.
 * XML special characters are escaped first, then Android string escapes
 * (apostrophes, quotes, backslashes, leading @/?) are applied.
 */
fun androidString(value: String): String {
    val escaped = buildString {
        for (ch in value) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '\\' -> append("\\\\")
                '\'' -> append("\\'")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\t' -> append("\\t")
                else -> if (ch.code < 0x20 || ch.code == 0x7F) {
                    append("\\u").append(ch.code.toString(16).padStart(4, '0'))
                } else {
                    append(ch)
                }
            }
        }
    }
    return if (escaped.startsWith("@") || escaped.startsWith("?")) "\\$escaped" else escaped
}

// ---- identity --------------------------------------------------------------

val appNameValue = cfg("app_name", "WebViewShell")
if (appNameValue.any { it.isISOControl() }) {
    failConfig("app_name must be a single line of text.")
}

val appIdValue = cfg("app_id", "com.webviewshell")
if (!appIdValue.matches(Regex("^[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+$"))) {
    failConfig(
        "app_id = \"$appIdValue\" is not a valid Android application id.\n" +
            "    Use lowercase letters, digits, underscores and dots only - at least two segments, e.g.\n" +
            "        app_id=com.yourname.yourapp\n" +
            "    Dashes (-), spaces, capitals and segments starting with a digit are not allowed."
    )
}

val startUrlValue = cfg("start_url", "https://example.com")
if (!startUrlValue.matches(Regex("^https?://\\S+$"))) {
    failConfig(
        "start_url = \"$startUrlValue\" must start with http:// or https:// and contain no spaces.\n" +
            "    Example: start_url=https://your-site.com"
    )
}

val versionCodeValue = cfg("version_code", "1")
val versionCodeLong = versionCodeValue.toLongOrNull()
if (versionCodeLong == null || versionCodeLong !in 1..2_100_000_000L) {
    failConfig(
        "version_code = \"$versionCodeValue\" must be a whole number between 1 and 2100000000.\n" +
            "    Increase it by at least 1 every time you publish an update."
    )
}

val versionNameValue = cfg("version_name", "1.0.0")
if (!versionNameValue.matches(Regex("^[0-9]+\\.[0-9]+(\\.[0-9]+)*([+-][0-9A-Za-z.-]+)?$"))) {
    failConfig(
        "version_name = \"$versionNameValue\" is not valid.\n" +
            "    Use a version like 1.0.0 or 2.1.3 (numbers and dots, no leading \"v\", no spaces)."
    )
}

// ---- drawables / logo ------------------------------------------------------

val resRoot = file("src/main/res")
val drawableDirs = resRoot.listFiles().orEmpty()
    .filter { it.isDirectory && (it.name == "drawable" || it.name.startsWith("drawable-")) }

val invalidDrawables = drawableDirs.flatMap { dir ->
    dir.listFiles().orEmpty().filter { file ->
        !file.name.substringBeforeLast('.').matches(Regex("^[a-z][a-z0-9_]*$"))
    }
}
if (invalidDrawables.isNotEmpty()) {
    failConfig(
        "These drawable files have invalid names:\n" +
            invalidDrawables.joinToString("\n") { "        " + it.relativeTo(resRoot).path } +
            "\n    Android resource file names may only contain lowercase a-z, 0-9 and _\n" +
            "    (no dashes, spaces or capitals). Example: rename \"my-logo.xml\" to \"my_logo.xml\"."
    )
}

val rawLogo = cfg("app_logo", "logo")
if (!rawLogo.matches(Regex("^[a-z][a-z0-9_]*(\\.(png|webp|jpg|jpeg|xml))?$"))) {
    failConfig(
        "app_logo = \"$rawLogo\" is not a valid drawable name.\n" +
            "    Use lowercase a-z, 0-9 and _ only, with an optional extension\n" +
            "    (.png, .webp, .jpg, .jpeg or .xml). Example: app_logo=logo.png"
    )
}
val logoName = rawLogo.substringBeforeLast('.')
val logoFiles = drawableDirs.flatMap { dir ->
    dir.listFiles().orEmpty().filter { it.isFile && it.name.substringBeforeLast('.') == logoName }
}
if (logoFiles.isEmpty()) {
    failConfig(
        "app_logo = \"$rawLogo\" was not found.\n" +
            "    Add app/src/main/res/drawable/$logoName.png (or .xml), or point app_logo at an existing file."
    )
}
if (logoFiles.size > 1) {
    failConfig(
        "app_logo = \"$logoName\" matches more than one file:\n" +
            logoFiles.joinToString("\n") { "        " + it.relativeTo(resRoot).path } +
            "\n    Keep only one of them (e.g. delete logo.png OR logo.xml)."
    )
}

// ---- generated resources ---------------------------------------------------

val brandColor = cfgColor("color_brand", "#4338CA")

val configStrings = linkedMapOf(
    "app_name" to appNameValue,
    "start_url" to startUrlValue
)
val configColors = linkedMapOf(
    "brand" to brandColor,
    "brand_dark" to cfgColor("color_brand_dark", "#312E81"),
    "brand_light" to cfgColor("color_brand_light", "#6366F1"),
    "on_brand" to cfgColor("color_on_brand", "#FFFFFF"),
    "window_background" to cfgColor("color_background", "#FFFFFF"),
    "text_primary" to cfgColor("color_text_primary", "#111827"),
    "text_secondary" to cfgColor("color_text_secondary", "#6B7280"),
    "system_bar" to cfgColor("color_status_bar", brandColor),
    "ic_launcher_background" to cfgColor("color_icon_background", brandColor),
    "splash_background" to cfgColor("color_splash_background", brandColor)
)
val configBools = linkedMapOf(
    "enable_pull_to_refresh" to cfgBool("enable_pull_to_refresh", "true"),
    "keep_audio_playing_in_background" to cfgBool("keep_audio_playing_in_background", "true"),
    "open_non_web_links_in_other_apps" to cfgBool("open_non_web_links_in_other_apps", "false"),
    "show_loading_bar" to cfgBool("show_loading_bar", "true"),
    "enable_pinch_zoom" to cfgBool("enable_pinch_zoom", "false")
)
val cleartextTraffic = cfgBool("allow_cleartext_traffic", "true")

val generatedResDir = layout.buildDirectory.dir("generated/appConfig/res")
val generatedConfigXml = buildString {
    appendLine("<?xml version=\"1.0\" encoding=\"utf-8\"?>")
    appendLine("<!-- Generated from app-config.properties. Do not edit. -->")
    appendLine("<resources>")
    for ((name, value) in configStrings) {
        appendLine("    <string name=\"$name\" formatted=\"false\">${androidString(value)}</string>")
    }
    for ((name, value) in configColors) {
        appendLine("    <color name=\"$name\">$value</color>")
    }
    for ((name, value) in configBools) {
        appendLine("    <bool name=\"$name\">$value</bool>")
    }
    appendLine("</resources>")
}
val generatedLogoXml = buildString {
    appendLine("<?xml version=\"1.0\" encoding=\"utf-8\"?>")
    appendLine("<resources>")
    appendLine("    <item name=\"app_logo\" type=\"drawable\">@drawable/$logoName</item>")
    appendLine("</resources>")
}

val generateAppConfigResources = tasks.register("generateAppConfigResources") {
    group = "build"
    description = "Generates Android resources from app-config.properties"
    inputs.property("logo", logoName)
    inputs.properties(configStrings + configColors + configBools)
    val outputDir = generatedResDir.get().asFile
    outputs.dir(outputDir)
    doLast {
        outputDir.deleteRecursively()
        val valuesDir = File(outputDir, "values").apply { mkdirs() }
        File(valuesDir, "app_config.xml").writeText(generatedConfigXml)
        File(valuesDir, "app_logo.xml").writeText(generatedLogoXml)
    }
}

tasks.named("preBuild") { dependsOn(generateAppConfigResources) }
tasks.matching { it.name.startsWith("merge") && it.name.endsWith("Resources") }
    .configureEach { dependsOn(generateAppConfigResources) }

// ---- release signing -------------------------------------------------------
// Production signing: set ANDROID_KEYSTORE_FILE, ANDROID_KEYSTORE_PASSWORD,
// ANDROID_KEY_ALIAS and ANDROID_KEY_PASSWORD (the GitHub release workflow does
// this from repository secrets). Without them, release builds fall back to the
// debug signing key so sideloading still works out of the box.

val releaseKeystorePath = System.getenv("ANDROID_KEYSTORE_FILE")?.trim().orEmpty()
val releaseKeystorePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD").orEmpty()
val releaseKeyAlias = System.getenv("ANDROID_KEY_ALIAS").orEmpty()
val releaseKeyPassword = System.getenv("ANDROID_KEY_PASSWORD").orEmpty()
val useReleaseKeystore = releaseKeystorePath.isNotEmpty()

if (useReleaseKeystore) {
    if (!file(releaseKeystorePath).isFile) {
        throw GradleException("Release signing -> keystore not found: $releaseKeystorePath")
    }
    if (releaseKeystorePassword.isEmpty() || releaseKeyAlias.isEmpty() || releaseKeyPassword.isEmpty()) {
        throw GradleException(
            "Release signing -> ANDROID_KEYSTORE_PASSWORD, ANDROID_KEY_ALIAS and " +
                "ANDROID_KEY_PASSWORD must all be set when ANDROID_KEYSTORE_FILE is provided."
        )
    }
}

android {
    namespace = "com.webviewshell"
    compileSdk = 35

    defaultConfig {
        applicationId = appIdValue
        minSdk = 26
        targetSdk = 35
        versionCode = versionCodeLong.toInt()
        versionName = versionNameValue

        resourceConfigurations += listOf("en")

        // Needed by AndroidManifest.xml android:usesCleartextTraffic.
        manifestPlaceholders["cleartextTraffic"] = cleartextTraffic
    }

    signingConfigs {
        if (useReleaseKeystore) {
            create("release") {
                storeFile = file(releaseKeystorePath)
                storePassword = releaseKeystorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = if (useReleaseKeystore) {
                signingConfigs.getByName("release")
            } else {
                // Fallback so the release workflow works before signing secrets
                // are added. Replace with a real release keystore for production.
                signingConfigs.getByName("debug")
            }
        }
    }

    sourceSets.getByName("main").res.srcDir(generatedResDir.get().asFile.path)

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")
    implementation("androidx.core:core-splashscreen:1.0.1")
}
