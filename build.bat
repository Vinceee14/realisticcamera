@echo off
setlocal EnableExtensions
cd /d "%~dp0"

echo.
echo === Realistic Camera build ===
echo.

rem ForgeGradle 6 needs Gradle 8.1.1, and that Gradle can only RUN on Java 17.
rem Newer Java (21, 25, ...) fails with "Unsupported class file major version".
rem So find a JDK 17 and use it for this build only (your default Java is not changed).

set "JDK17="
set "USE_PATH="

if defined JAVA_HOME call :check "%JAVA_HOME:"=%"
call :check "%~dp0.jdk17"
for %%R in ("%ProgramFiles%\Eclipse Adoptium" "%ProgramFiles%\Microsoft" "%ProgramFiles%\Java" "%ProgramFiles%\Zulu" "%ProgramFiles%\Amazon Corretto" "%ProgramFiles%\BellSoft" "%ProgramFiles%\Semeru" "%LOCALAPPDATA%\Programs\Eclipse Adoptium") do if exist "%%~R" for /d %%D in ("%%~R\*17*") do call :check "%%~D"
if defined JDK17 goto :build

rem Last chance: the "java" on PATH might already be 17.
java -version 2>&1 | findstr /r /c:"version .17\." >nul
if not errorlevel 1 set "USE_PATH=1"
if defined USE_PATH goto :build

:nojdk
echo No JDK 17 was found on this PC.
echo Your default Java is too new for this build, so a JDK 17 is needed.
echo.
choice /c YN /m "Download a portable JDK 17 (Eclipse Temurin, about 190 MB) into this folder now"
if errorlevel 2 goto :manual
echo.
echo Downloading, please wait...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference='Stop'; $ProgressPreference='SilentlyContinue'; [Net.ServicePointManager]::SecurityProtocol=[Net.SecurityProtocolType]::Tls12; $zip=Join-Path $env:TEMP 'jdk17.zip'; Invoke-WebRequest -UseBasicParsing 'https://api.adoptium.net/v3/binary/latest/17/ga/windows/x64/jdk/hotspot/normal/eclipse' -OutFile $zip; $tmp=Join-Path '%~dp0' '.jdk17-tmp'; if(Test-Path $tmp){Remove-Item -Recurse -Force $tmp}; Expand-Archive -Path $zip -DestinationPath $tmp; $inner=(Get-ChildItem $tmp -Directory | Select-Object -First 1).FullName; $dest=Join-Path '%~dp0' '.jdk17'; if(Test-Path $dest){Remove-Item -Recurse -Force $dest}; Move-Item $inner $dest; Remove-Item -Recurse -Force $tmp; Remove-Item $zip"
if errorlevel 1 goto :dlfail
call :check "%~dp0.jdk17"
if not defined JDK17 goto :dlfail
goto :build

:dlfail
echo.
echo [ERROR] The download did not work.
:manual
echo.
echo Install a JDK 17 yourself, then run build.bat again:
echo   winget install EclipseAdoptium.Temurin.17.JDK
echo   or download it from https://adoptium.net/temurin/releases/?version=17
echo After installing, close this window and open a new one so the change is picked up.
echo.
pause
exit /b 1

:build
if not defined JDK17 goto :build_path
set "JAVA_HOME=%JDK17%"
set "PATH=%JDK17%\bin;%PATH%"
echo Using JDK 17 at %JDK17%
goto :run
:build_path
set "JAVA_HOME="
echo Using the JDK 17 found on PATH.

:run
echo.
call gradlew.bat build %*
if errorlevel 1 goto :fail
echo.
echo Build finished. The mod jar is in build\libs\  (use realisticcamera-1.1-forge-1.20.1.jar, not a -sources one).
start "" "%~dp0build\libs"
pause
exit /b 0

:fail
echo.
echo [ERROR] The build failed. Scroll up to the first error message.
pause
exit /b 1

rem ---- helper: set JDK17 to the given folder if it contains a Java 17 ----
:check
if defined JDK17 exit /b 0
if not exist "%~1\bin\java.exe" exit /b 0
"%~1\bin\java.exe" -version 2>&1 | findstr /r /c:"version .17\." >nul
if not errorlevel 1 set "JDK17=%~1"
exit /b 0
