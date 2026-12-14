@echo off
setlocal
cd /d "%~dp0.."
where javac >nul 2>nul
if errorlevel 1 (
  echo JDK 17 or newer is required. Add javac to PATH.
  exit /b 1
)
for /f "tokens=2" %%v in ('javac -version 2^>^&1') do set "JAVA_VERSION=%%v"
for /f "tokens=1 delims=." %%m in ("%JAVA_VERSION%") do set "JAVA_MAJOR=%%m"
if %JAVA_MAJOR% LSS 17 (
  echo JDK 17 or newer is required. Found Java %JAVA_VERSION%.
  exit /b 1
)
if not exist out mkdir out
javac -encoding UTF-8 -d out src\dailynest\*.java
if errorlevel 1 exit /b 1
echo Build OK
endlocal
