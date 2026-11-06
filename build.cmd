@echo off
setlocal
set "JAVA_HOME=C:\Program Files\Microsoft\jdk-17.0.20.101-hotspot"
set "ANDROID_HOME=C:\Users\axels\AppData\Local\Android\Sdk"
set "PATH=%JAVA_HOME%\bin;%ANDROID_HOME%\platform-tools;%PATH%"
set "GRADLE=C:\Users\axels\.gradle\wrapper\dists\gradle-8.14-all\c2qonpi39x1mddn7hk5gh9iqj\gradle-8.14\bin\gradle.bat"
cd /d "C:\Users\axels\.qwenwork\workspace\mw4plwvvki5w4k81\outputs\tzclock-widget"
"%GRADLE%" --no-daemon --console=plain --stacktrace :app:assembleDebug
exit /b %ERRORLEVEL%
