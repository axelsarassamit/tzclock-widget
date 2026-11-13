// The native Android build lives in android/. Do not report a web no-op as an APK build.
tasks.register("assembleDebug") {
    doLast { throw GradleException("Use android/gradlew -p android assembleDebug to build the native APK.") }
}
tasks.register("lint") {
    doLast { throw GradleException("Use android/gradlew -p android lintDebug for Android, or npm run lint for the web reference.") }
}
