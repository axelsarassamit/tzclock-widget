plugins {
    id("com.android.application")
}

android {
    namespace = "dev.axels.tzclock"
    testBuildType = providers.gradleProperty("testBuildType").getOrElse("debug")
    compileSdk = 37
    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = "dev.axels.tzclock"
        minSdk = 26
        targetSdk = 37
        versionCode = 13
        versionName = "1.7.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            applicationIdSuffix = ""
        }
        create("preview") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".preview"
            versionNameSuffix = "-preview"
            resValue("string", "app_name", "TZClock Preview")
            resValue("string", "widget_wide_4x2_label", "TZClock Preview (4x2)")
            matchingFallbacks += listOf("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }


    buildFeatures {
        resValues = true
        viewBinding = true
        buildConfig = true
    }

    lint {
        abortOnError = true
        warningsAsErrors = false
        checkReleaseBuilds = false
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20260814")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:core-ktx:1.6.1")
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}


/** Resource variants keep real TextClocks and supported RemoteViews font/auto-size behavior. */
abstract class GenerateClockLayouts : org.gradle.api.DefaultTask() {
    @get:org.gradle.api.tasks.InputFile
    @get:org.gradle.api.tasks.PathSensitive(org.gradle.api.tasks.PathSensitivity.RELATIVE)
    abstract val template: org.gradle.api.file.RegularFileProperty
    @get:org.gradle.api.tasks.OutputDirectory
    abstract val outputDir: org.gradle.api.file.DirectoryProperty
    @org.gradle.api.tasks.TaskAction
    fun generate() {
        val directory=outputDir.get().asFile.resolve("layout").apply { mkdirs() }
        val source=template.get().asFile.readText()
        val fonts=mapOf("jetbrains" to "monospace", "manrope" to "sans-serif-light", "sans" to "sans-serif-medium", "serif" to "serif")
        val sizes=mapOf("small" to 40,"normal" to 52,"large" to 64,"extralarge" to 200)
        for((font,family) in fonts) for((size,sp) in sizes) {
            var xml=source.replaceFirst("android:fontFamily=\"monospace\"","android:fontFamily=\"$family\"").replace("52sp","${sp}sp")
            if(size=="extralarge") xml=xml.replace("android:padding=\"12dp\"","android:padding=\"0dp\"")
                .replace("android:layout_marginBottom=\"24dp\"","android:layout_marginBottom=\"12dp\"")
                .replace("android:layout_height=\"18dp\"","android:layout_height=\"12dp\"")
                .replace("android:layout_height=\"38dp\"","android:layout_height=\"35dp\"")
                .replace("android:layout_marginTop=\"6dp\"","android:layout_marginTop=\"0dp\"")
                .replace("android:layout_marginBottom=\"6dp\"","android:layout_marginBottom=\"0dp\"")
            directory.resolve("widget_clock_${font}_${size}.xml").writeText(xml)
            val compact=xml.replace("android:padding=\"12dp\"","android:padding=\"4dp\"")
                .replace("android:layout_marginBottom=\"24dp\"","android:layout_marginBottom=\"16dp\"")
                .replace("24sp","16sp").replace("38dp","26dp").replace("35dp","25dp")
                .replace("android:layout_height=\"18dp\"","android:layout_height=\"12dp\"")
                .replace("android:layout_height=\"22dp\"","android:layout_height=\"16dp\"")
                .replace("13dp","9dp").replace("15sp","12sp")
                .replace("android:layout_marginTop=\"6dp\"","android:layout_marginTop=\"2dp\"")
                .replace("android:layout_marginBottom=\"6dp\"","android:layout_marginBottom=\"2dp\"")
            directory.resolve("widget_clock_${font}_${size}_compact.xml").writeText(compact)

        }
    }
}
androidComponents.onVariants { variant ->
    val generator=tasks.register<GenerateClockLayouts>("generate${variant.name.replaceFirstChar { it.uppercase() }}ClockLayouts") {
        template.set(layout.projectDirectory.file("src/main/res/layout/widget_wide_4x2.xml"))
        // Keep generated layouts under the project for view-binding path validation, even when APK outputs are relocated.
        outputDir.set(layout.projectDirectory.dir("build/generated/clockLayouts/${variant.name}/res"))
    }
    variant.sources.res?.addGeneratedSourceDirectory(generator,GenerateClockLayouts::outputDir)
}
