@echo off
cd /d "%~dp0"
where java >nul 2>nul
if errorlevel 1 (
  echo Install Java 17 or 21 and add it to PATH first.
  pause
  exit /b 1
)
echo LinkPulse starting. When Spring Boot is ready, open http://localhost:8080
echo Dashboard key: local-dev-key (unless ADMIN_KEY is set).
echo Press Ctrl+C to stop. Local data is stored in the data folder.
java -jar "demo\linkpulse-1.0.0.jar"
pause
