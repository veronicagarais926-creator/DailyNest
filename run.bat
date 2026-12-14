@echo off
setlocal
cd /d "%~dp0.."
if not exist out\dailynest\Main.class (
  call lib\build.bat
  if errorlevel 1 exit /b 1
)
java -cp "out;lib/*" dailynest.Main
endlocal
