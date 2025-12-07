@echo off
REM Fix fills table schema issue
REM Drops and recreates the fills table with correct schema

echo ========================================
echo Fixing fills table schema
echo ========================================
echo.

cd /d %~dp0

echo Executing SQL script to fix fills table...
docker exec -i stableedge_timescaledb psql -U stableedge_user -d stableedge_db < fix-fills-table.sql

if %ERRORLEVEL% EQU 0 (
    echo.
    echo ========================================
    echo fills table fixed successfully!
    echo ========================================
) else (
    echo.
    echo ========================================
    echo Failed to fix fills table!
    echo ========================================
    exit /b 1
)

pause


