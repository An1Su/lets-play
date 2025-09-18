@echo off

echo Starting Let's Play API...

:: Navigate to project root
cd /d "%~dp0\.."

:: Check Java
java -version >nul 2>&1
if errorlevel 1 (
    echo Java not found! Please install Java 17+
    pause
    exit /b 1
)

:: Start MongoDB with Docker
docker --version >nul 2>&1
if errorlevel 1 (
    echo Docker not found! Please install Docker
    pause
    exit /b 1
)

echo Starting MongoDB...
docker ps | findstr "letsplay-mongodb" >nul 2>&1
if errorlevel 1 (
    docker run -d --name letsplay-mongodb -p 27017:27017 mongo:latest >nul 2>&1
) else (
    docker start letsplay-mongodb >nul 2>&1
)
timeout /t 5 /nobreak >nul

:: Build and run application
echo Building application...
gradlew.bat build -x test

echo Starting application...
echo API will be available at: http://localhost:8080
gradlew.bat bootRun

pause
