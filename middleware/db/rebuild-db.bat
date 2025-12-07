@echo off
REM StableEdge 数据库完全重建脚本 (Windows)
REM 完全删除并重新创建数据库容器和数据卷

echo ========================================
echo StableEdge 数据库完全重建
echo ========================================
echo.
echo 警告: 此操作将删除所有数据库数据！
echo.
pause

cd /d %~dp0

echo 正在停止并删除容器...
docker-compose down -v

echo.
echo 正在重新创建容器...
docker-compose up -d

if %ERRORLEVEL% EQU 0 (
    echo.
    echo ========================================
    echo 数据库服务重建成功！
    echo ========================================
    echo.
    echo 服务信息：
    echo   - PostgreSQL/TimescaleDB: localhost:5432
    echo   - 数据库名: stableedge_db
    echo   - 用户名: stableedge_user
    echo   - 密码: stableedge_password_2024
    echo   - pgAdmin: http://localhost:8080
    echo   - pgAdmin 邮箱: admin@stableedge.com
    echo   - pgAdmin 密码: admin123
    echo.
    echo 等待数据库初始化完成...
    timeout /t 10 /nobreak
    echo.
    echo 查看服务状态: docker-compose ps
    echo 查看日志: docker-compose logs -f timescaledb
    echo.
) else (
    echo.
    echo ========================================
    echo 数据库服务重建失败！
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






