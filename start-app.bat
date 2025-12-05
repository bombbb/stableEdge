@echo off
setlocal enabledelayedexpansion

echo ========================================
echo StableEdge Application Startup Script
echo ========================================
echo.

set PROJECT_DIR=%~dp0
cd /d "%PROJECT_DIR%"

echo [INFO] Checking Docker container status...
docker ps --filter "name=stableedge_timescaledb" --format "{{.Names}}" > "%TEMP%\docker_check.txt" 2>&1
set DOCKER_CHECK=
if exist "%TEMP%\docker_check.txt" (
    findstr /C:"stableedge_timescaledb" "%TEMP%\docker_check.txt" >nul 2>&1
    if !errorlevel! equ 0 (
        set DOCKER_CHECK=found
    )
)
if "!DOCKER_CHECK!"=="found" (
    echo [SUCCESS] Docker database is running
) else (
    echo [WARNING] Docker database is not running
    echo [TIP] Please start the database manually:
    echo         cd middleware\db
    echo         docker-compose up -d
    echo.
    set /p CONTINUE="Continue to start application anyway? (y/n): "
    if /i "!CONTINUE!" neq "y" (
        echo [CANCEL] Application startup cancelled
        if exist "%TEMP%\docker_check.txt" del "%TEMP%\docker_check.txt" >nul 2>&1
        exit /b 1
    )
)
if exist "%TEMP%\docker_check.txt" del "%TEMP%\docker_check.txt" >nul 2>&1
echo.

echo [Step 1/3] Cleaning old build files...
if exist build\libs\*.jar (
    del /q build\libs\*.jar
    echo [OK] Deleted old JAR files
) else (
    echo [SKIP] No old JAR files to clean
)
echo.

echo [Step 2/3] Building project...
echo [EXEC] gradlew.bat clean build -x test
call gradlew.bat clean build -x test
if errorlevel 1 (
    echo.
    echo [ERROR] Project build failed!
    echo [TIP] Please check for compilation errors
    pause
    exit /b 1
)
echo [SUCCESS] Project build completed
echo.

if not exist build\libs\stableEdge-1.0.0.jar (
    echo [ERROR] JAR file not found: build\libs\stableEdge-1.0.0.jar
    echo [TIP] Build may have failed, check the build logs
    pause
    exit /b 1
)

echo [Step 3/3] Starting StableEdge application...
echo [INFO] Console logs will be displayed directly in terminal
echo [INFO] Press Ctrl+C to stop the application
echo ========================================
echo.

java -jar build\libs\stableEdge-1.0.0.jar

echo.
echo ========================================
echo [INFO] StableEdge application has stopped
echo ========================================
pause

