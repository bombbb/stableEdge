@echo off
REM 修复数据库表缺失问题
REM 执行SQL脚本创建缺失的表

echo ========================================
echo Fixing Database Tables
echo ========================================
echo.

cd /d %~dp0

echo Executing SQL script to create missing tables...
docker exec -i stableedge_timescaledb psql -U stableedge_user -d stableedge_db < check-and-init-tables.sql

if %ERRORLEVEL% EQU 0 (
    echo.
    echo ========================================
    echo Database tables fixed successfully!
    echo ========================================
) else (
    echo.
    echo ========================================
    echo Failed to fix database tables!
    echo ========================================
    exit /b 1
)

pause



