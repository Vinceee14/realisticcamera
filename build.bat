@echo off
setlocal EnableExtensions
cd /d "%~dp0"

echo.
echo === Realistic Camera build (NeoForge 1.21.1) ===
echo.

rem Minecraft 1.21.1 / NeoForge 21.1 is built with Java 21.
rem A much newer default Java (for example 25) can make Gradle or the mod tooling fail,
rem so find a JDK 21 and use it for this build only (your default Java is not changed).

set "JDK21="
set "USE_PATH="

if defined JAVA_HOME call :check "%JAVA_HOME:"=%"
call :check "%~dp0.jdk21"
for %%R in ("%ProgramFiles%\Eclipse Adoptium" "%ProgramFiles%\Microsoft" "%ProgramFiles%\Java" "%ProgramFiles%\Zulu" "%ProgramFiles%\Amazon Corretto" "%ProgramFiles%\BellSoft" "%ProgramFiles%\Semeru" "%LOCALAPPDATA%\Programs\Eclipse Adoptium") do if exist "%%~R" for /d %%D in ("%%~R\*21*") do call :check "%%~D"
if defined JDK21 goto :build

rem Last chance: the "java" on PATH might already be 21.
java -version 2>&1 | findstr /r /c:"version .21\." >nul
if not errorlevel 1 set "USE_PATH=1"
if defined USE_PATH goto :build

:nojdk
echo No JDK 21 was found on this PC.
echo This build needs Java 21 (your default Java is a different version).
echo.
choice /c YN /m "Download a portable JDK 21 (Eclipse Temurin, about 200 MB) into this folder now"
if errorlevel 2 goto :manual
echo.
echo Downloading, please wait...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference='Stop'; $ProgressPreference='SilentlyContinue'; [Net.ServicePointManager]::SecurityProtocol=[Net.SecurityProtocolType]::Tls12; $zip=Join-Path $env:TEMP 'jdk21.zip'; Invoke-WebRequest -UseBasicParsing 'https://api.adoptium.net/v3/binary/latest/21/ga/windows/x64/jdk/hotspot/normal/eclipse' -OutFile $zip; $tmp=Join-Path '%~dp0' '.jdk21-tmp'; if(Test-Path $tmp){Remove-Item -Recurse -Force $tmp}; Expand-Archive -Path $zip -DestinationPath $tmp; $inner=(Get-ChildItem $tmp -Directory | Select-Object -First 1).FullName; $dest=Join-Path '%~dp0' '.jdk21'; if(Test-Path $dest){Remove-Item -Recurse -Force $dest}; Move-Item $inner $dest; Remove-Item -Recurse -Force $tmp; Remove-Item $zip"
if errorlevel 1 goto :dlfail
call :check "%~dp0.jdk21"
if not defined JDK21 goto :dlfail
goto :build

:dlfail
echo.
echo [ERROR] The download did not work.
:manual
echo.
echo Install a JDK 21 yourself, then run build.bat again:
echo   winget install EclipseAdoptium.Temurin.21.JDK
echo   or download it from https://adoptium.net/temurin/releases/?version=21
echo After installing, close this window and open a new one so the change is picked up.
echo.
pause
exit /b 1

:build
if not defined JDK21 goto :build_path
set "JAVA_HOME=%JDK21%"
set "PATH=%JDK21%\bin;%PATH%"
echo Using JDK 21 at %JDK21%
goto :run
:build_path
set "JAVA_HOME="
echo Using the JDK 21 found on PATH.

:run
echo.
call gradlew.bat build %*
if errorlevel 1 goto :fail
echo.
echo Build finished. The mod jar is in build\libs\  (use realisticcamera-1.1-neoforge-1.21.1.jar, not a -sources one).
start "" "%~dp0build\libs"
pause
exit /b 0

:fail
echo.
echo [ERROR] The build failed. Scroll up to the first error message.
pause
exit /b 1

rem ---- helper: set JDK21 to the given folder if it contains a Java 21 ----
:check
if defined JDK21 exit /b 0
if not exist "%~1\bin\java.exe" exit /b 0
"%~1\bin\java.exe" -version 2>&1 | findstr /r /c:"version .21\." >nul
if not errorlevel 1 set "JDK21=%~1"
exit /b 0
