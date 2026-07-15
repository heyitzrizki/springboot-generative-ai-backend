@echo off
setlocal

set "BASE_DIR=%~dp0"
set "PROPERTIES=%BASE_DIR%.mvn\wrapper\maven-wrapper.properties"
set "MAVEN_HOME=%BASE_DIR%.mvn\wrapper\apache-maven-3.9.9"

if not exist "%MAVEN_HOME%\bin\mvn.cmd" (
  powershell -NoProfile -ExecutionPolicy Bypass -Command ^
    "$ErrorActionPreference='Stop';" ^
    "$props = Get-Content '%PROPERTIES%' | Where-Object { $_ -match '^distributionUrl=' };" ^
    "$url = $props.Split('=', 2)[1];" ^
    "$zip = Join-Path $env:TEMP 'apache-maven-3.9.9-bin.zip';" ^
    "Invoke-WebRequest -Uri $url -OutFile $zip;" ^
    "Expand-Archive -Path $zip -DestinationPath '%BASE_DIR%.mvn\wrapper' -Force;" ^
    "Remove-Item $zip -Force;"
)

"%MAVEN_HOME%\bin\mvn.cmd" %*
exit /b %ERRORLEVEL%
