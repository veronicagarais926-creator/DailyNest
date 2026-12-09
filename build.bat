@echo off
setlocal
cd /d "%~dp0"
if not exist out mkdir out
if not exist lib mkdir lib
where javac >nul 2>nul
if errorlevel 1 (
  echo JDK 17 or newer is required. Add javac to PATH.
  exit /b 1
)
javac -encoding UTF-8 -d out *.java
if errorlevel 1 exit /b 1
echo Build OK
endlocal
