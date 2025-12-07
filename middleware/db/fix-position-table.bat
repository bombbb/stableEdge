@echo off
REM Fix position table schema issue
REM Drops and recreates the position table with correct schema

echo ========================================
echo Fixing position table schema
echo ========================================
echo.

cd /d %~dp0

echo Executing SQL script to fix position table...
docker exec -i stableedge_timescaledb psql -U stableedge_user -d stableedge_db < fix-position-table.sql

if %ERRORLEVEL% EQU 0 (
    echo.
    echo ========================================
    echo position table fixed successfully!
    echo ========================================
) else (
    echo.
    echo ========================================
    echo Failed to fix position table!
    echo ========================================
    exit /b 1
)

pause


