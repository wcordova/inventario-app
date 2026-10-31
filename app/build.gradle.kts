import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
    alias(libs.plugins.openapi)
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

fun localProp(name: String, default: String): String =
    localProperties.getProperty(name)?.takeIf { it.isNotBlank() } ?: default

fun quote(value: String): String =
    "\"${value.replace("\\", "\\\\").replace("\"", "\\\"")}\""

val defaultTenant = localProp("DEFAULT_TENANT", "")
val showTenantField = when (localProp("SHOW_TENANT_FIELD", "").lowercase()) {
    "true" -> "true"
    "false" -> "false"
    else -> if (defaultTenant.isBlank()) "true" else "false"
}

android {
    namespace = "com.desarrollocreativo.vendedoras"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.desarrollocreativo.vendedoras"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
        buildConfigField("String", "API_SCHEME", quote(localProp("API_SCHEME", "https")))
        buildConfigField("String", "API_HOST", quote(localProp("API_HOST", "example.com")))
        buildConfigField("String", "API_PORT", quote(localProp("API_PORT", "")))
        buildConfigField("String", "DEFAULT_TENANT", quote(defaultTenant))
        buildConfigField("boolean", "SHOW_TENANT_FIELD", showTenantField)
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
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
        buildConfig = true
    }

    sourceSets.getByName("main") {
        kotlin.srcDir(layout.buildDirectory.dir("generated/openapi/src/main/kotlin"))
    }
}

openApiGenerate {
    generatorName.set("kotlin")
    inputSpec.set(rootProject.file("../api/docs/openapi.yaml").absolutePath)
    outputDir.set(layout.buildDirectory.dir("generated/openapi").get().asFile.absolutePath)
    apiPackage.set("com.desarrollocreativo.vendedoras.openapi.apis")
    modelPackage.set("com.desarrollocreativo.vendedoras.openapi.models")
    invokerPackage.set("com.desarrollocreativo.vendedoras.openapi.infrastructure")
    configOptions.set(
        mapOf(
            "library" to "jvm-retrofit2",
            "useCoroutines" to "true",
            "serializationLibrary" to "gson",
            "dateLibrary" to "string",
            "omitGradleWrapper" to "true",
        ),
    )
    additionalProperties.set(
        mapOf(
            "openApiNullable" to "false",
        ),
    )
    typeMappings.set(
        mapOf(
            "number" to "kotlin.Double",
            "integer" to "kotlin.Int",
        ),
    )
    globalProperties.set(
        mapOf(
            "apis" to "",
            "models" to "",
            "supportingFiles" to "false",
            "apiDocs" to "false",
            "modelDocs" to "false",
        ),
    )
}

val stripOpenApiImports = tasks.register("stripOpenApiImports") {
    dependsOn("openApiGenerate")
    doLast {
        val root = layout.buildDirectory.dir("generated/openapi/src/main/kotlin").get().asFile
        if (!root.exists()) return@doLast
        root.walkTopDown().filter { it.isFile && it.extension == "kt" }.forEach { file ->
            val text = file.readText()
            val cleaned = text.replace("import org.openapitools.client.infrastructure.CollectionFormats.*\n", "")
            if (cleaned != text) file.writeText(cleaned)
        }
    }
}

tasks.named("preBuild").configure {
    dependsOn(stripOpenApiImports)
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    debugImplementation(libs.compose.ui.tooling)
    implementation(libs.hilt.android)
    implementation(libs.hilt.navigation)
    ksp(libs.hilt.compiler)
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.retrofit.scalars)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.gson)
    implementation(libs.coil)
    implementation(libs.coroutines)
    implementation(libs.play.services.code.scanner)
}
