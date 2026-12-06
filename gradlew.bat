@echo off
where gradle >nul 2>nul
if errorlevel 1 (
  echo Gradle 9.6.0 is required. Install it or use the Nexo GitHub Actions workflow.
  exit /b 127
)
gradle %*
