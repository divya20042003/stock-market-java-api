@echo off
echo ===================================================
echo Setting up Product Market PostgreSQL Database...
echo ===================================================

set PGUSER=postgres
set PGPORT=5432
set PGDATABASE=postgres

echo.
echo Please enter your PostgreSQL 'postgres' superuser password when prompted:
echo.

"C:\Program Files\PostgreSQL\16\bin\psql.exe" -U %PGUSER% -p %PGPORT% -d %PGDATABASE% -f "%~dp0setup_database.sql"

echo.
echo ===================================================
echo Database setup completed!
echo ===================================================
pause
