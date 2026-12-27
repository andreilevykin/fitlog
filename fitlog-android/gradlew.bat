@echo off
setlocal
set APP_HOME=%~dp0
set GRADLE_VER=8.7
set CACHE_DIR=%USERPROFILE%\.gradle\wrapper\dists\gradle-%GRADLE_VER%-bootstrap
set GRADLE_BIN=%CACHE_DIR%\gradle-%GRADLE_VER%\bin\gradle.bat

if exist "%APP_HOME%gradle\wrapper\gradle-wrapper.jar" (
  java -Xmx64m -Xms64m -classpath "%APP_HOME%gradle\wrapper\gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain %*
  exit /b %ERRORLEVEL%
)

if not exist "%GRADLE_BIN%" (
  echo Bootstrapping Gradle %GRADLE_VER%...
  powershell -NoProfile -Command "New-Item -ItemType Directory -Force -Path '%CACHE_DIR%' | Out-Null; Invoke-WebRequest -Uri 'https://services.gradle.org/distributions/gradle-%GRADLE_VER%-bin.zip' -OutFile '%CACHE_DIR%\gradle.zip'; Expand-Archive -Force '%CACHE_DIR%\gradle.zip' '%CACHE_DIR%'; Remove-Item '%CACHE_DIR%\gradle.zip'"
)

call "%GRADLE_BIN%" -p "%APP_HOME%" %*
