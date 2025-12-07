@echo off
REM StableEdge 数据库启动脚本 (Windows)
REM 启动 PostgreSQL + TimescaleDB + pgAdmin

echo ========================================
echo StableEdge 数据库服务启动
echo ========================================
echo.

cd /d %~dp0

echo 正在启动 Docker Compose 服务...
docker-compose up -d

if %ERRORLEVEL% EQU 0 (
    echo.
    echo ========================================
    echo 数据库服务启动成功！
    echo ========================================
    echo.
    echo 服务信息：
    echo   - PostgreSQL/TimescaleDB: localhost:5432
    echo   - 数据库名: stableedge_db
    echo   - 用户名: stableedge_user
    echo   - pgAdmin: http://localhost:8080
    echo   - pgAdmin 邮箱: admin@stableedge.com
    echo   - pgAdmin 密码: admin123
    echo.
    echo 查看服务状态: docker-compose ps
    echo 查看日志: docker-compose logs -f
    echo.
) else (
    echo.
    echo ========================================
    echo 数据库服务启动失败！
    echo ========================================
    echo.
    echo 请检查：
    echo   1. Docker 是否已启动
    echo   2. 端口 5432 和 8080 是否被占用
    echo   3. 查看错误日志: docker-compose logs
    echo.
    exit /b 1
)

pause






