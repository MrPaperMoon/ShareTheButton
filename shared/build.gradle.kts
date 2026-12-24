import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.ksp)
    alias(libs.plugins.androidx.room)
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.metro)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.dokka)
}

kotlin {
    android {
        namespace = "mrpapermoon.customebutton.shared"
        compileSdk = 37
        minSdk = 30
        compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
        withHostTest {}
    }
    jvm {
        compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
    }
    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }
    sourceSets {
        commonMain.dependencies {
            api(libs.androidx.datastore.preferences.core)
            api(libs.androidx.room.runtime)
            implementation(libs.androidx.sqlite.bundled)
            api(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.ktor.client.core)
        }
        androidMain.dependencies {
            implementation(project.dependencies.platform(libs.firebase.bom))
            implementation(libs.ktor.client.okhttp)
            implementation(libs.firebase.crashlytics)
            implementation(libs.log4j.api)
            implementation(libs.log4j.to.jul)
        }
        jvmTest.dependencies {
            implementation(libs.ktor.client.mock)
        }
        jvmMain.dependencies {
            implementation(libs.log4j.api)
            implementation(libs.log4j.to.jul)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
    }
    iosArm64()
    iosSimulatorArm64()
}

dependencies {
    add("kspAndroid", libs.androidx.room.compiler)
    add("kspJvm", libs.androidx.room.compiler)
    add("kspIosArm64", libs.androidx.room.compiler)
    add("kspIosSimulatorArm64", libs.androidx.room.compiler)
}

room {
    schemaDirectory("$projectDir/schemas")
}

dokka {
    dokkaPublications.html {
        offlineMode.set(true)
    }
}

tasks.register<Zip>("apiDocs") {
    group = "documentation"
    description = "Package the shared Kotlin API reference for offline reading."
    dependsOn("dokkaGeneratePublicationHtml")
    from(layout.buildDirectory.dir("dokka/html"))
    destinationDirectory.set(layout.buildDirectory.dir("distributions"))
    archiveFileName.set("api-docs.zip")
}
