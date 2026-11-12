plugins { id("com.android.application") }

android {
    namespace = "dev.axels.tzclock"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.axels.tzclock"
        minSdk = 26
        targetSdk = 35
        versionCode = 8
        versionName = "1.5.0"
    }

    val keystoreFile = providers.environmentVariable("ANDROID_KEYSTORE_FILE").orNull
    val storePassword = providers.environmentVariable("ANDROID_KEYSTORE_PASSWORD").orNull
    val keyAliasValue = providers.environmentVariable("ANDROID_KEY_ALIAS").orNull
    val keyPassword = providers.environmentVariable("ANDROID_KEY_PASSWORD").orNull
    val signingConfigured = listOf(keystoreFile, storePassword, keyAliasValue, keyPassword).all { !it.isNullOrBlank() }

    signingConfigs {
        create("production") {
            if (signingConfigured) {
                storeFile = file(keystoreFile!!)
                this.storePassword = storePassword
                keyAlias = keyAliasValue
                this.keyPassword = keyPassword
            }
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            if (signingConfigured) signingConfig = signingConfigs.getByName("production")
        }
    }
    sourceSets.getByName("main").assets.srcDir(layout.buildDirectory.dir("generated/webAssets"))
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

val syncWebAssets by tasks.registering(Copy::class) {
    from(rootProject.file("dist"))
    into(layout.buildDirectory.dir("generated/webAssets"))
    doFirst {
        check(rootProject.file("dist/index.html").isFile) {
            "Missing Vite dist/index.html: run npm ci && npm run build before Gradle."
        }
    }
}
tasks.named("preBuild") { dependsOn(syncWebAssets) }
