@echo off
REM StableEdge 数据库停止脚本 (Windows)

echo ========================================
echo StableEdge 数据库服务停止
echo ========================================
echo.

cd /d %~dp0

echo 正在停止 Docker Compose 服务...
docker-compose down

if %ERRORLEVEL% EQU 0 (
    echo.
    echo ========================================
    echo 数据库服务已停止
    echo ========================================
    echo.
) else (
    echo.
    echo ========================================
    echo 停止服务时发生错误
    echo ========================================
    echo.
    exit /b 1
)

pause






