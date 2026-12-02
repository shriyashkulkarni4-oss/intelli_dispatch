@echo off
@REM Licensed to the Apache Software Foundation (ASF) under one
@REM Minimal Maven Wrapper script (only-script) for Windows
setlocal EnableExtensions EnableDelayedExpansion

set "MVNW_DIR=%~dp0"
if "%MVNW_DIR:~-1%"=="\" set "MVNW_DIR=%MVNW_DIR:~0,-1%"

set "WRAPPER_PROPS=%MVNW_DIR%\.mvn\wrapper\maven-wrapper.properties"
if not exist "%WRAPPER_PROPS%" (
  echo Cannot find %WRAPPER_PROPS% >&2
  exit /b 1
)

for /f "usebackq tokens=1,* delims==" %%A in ("%WRAPPER_PROPS%") do (
  if "%%A"=="distributionUrl" set "DIST_URL=%%B"
)

if "%MAVEN_USER_HOME%"=="" set "MAVEN_USER_HOME=%USERPROFILE%\.m2"
set "DIST_NAME=apache-maven-3.9.9"
set "DIST_DIR=%MAVEN_USER_HOME%\wrapper\dists\%DIST_NAME%"
set "MVN_CMD=%DIST_DIR%\%DIST_NAME%\bin\mvn.cmd"

if not exist "%MVN_CMD%" (
  echo Downloading %DIST_URL% ...
  powershell -NoProfile -ExecutionPolicy Bypass -Command "$ProgressPreference='SilentlyContinue'; New-Item -ItemType Directory -Force -Path '%DIST_DIR%' | Out-Null; $zip='%DIST_DIR%\maven.zip'; Invoke-WebRequest -Uri '%DIST_URL%' -OutFile $zip; Expand-Archive -Path $zip -DestinationPath '%DIST_DIR%' -Force; Remove-Item $zip"
  if errorlevel 1 (
    echo Failed to download Maven distribution. >&2
    exit /b 1
  )
)

call "%MVN_CMD%" %*
exit /b %ERRORLEVEL%
