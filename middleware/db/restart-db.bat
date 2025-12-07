@echo off
REM StableEdge 数据库重启脚本 (Windows)

echo ========================================
echo StableEdge 数据库服务重启
echo ========================================
echo.

cd /d %~dp0

echo 正在停止服务...
docker-compose down

echo.
echo 正在启动服务...
docker-compose up -d

if %ERRORLEVEL% EQU 0 (
    echo.
    echo ========================================
    echo 数据库服务重启成功！
    echo ========================================
    echo.
    echo 查看服务状态: docker-compose ps
    echo 查看日志: docker-compose logs -f
    echo.
) else (
    echo.
    echo ========================================
    echo 数据库服务重启失败！
    echo ========================================
    echo.
    exit /b 1
)

pause






