@echo off
echo ========================================
echo Building Optimized Docker Images
echo ========================================

echo.
echo Step 1: Building Base Image (core/java21-base)
echo ========================================
cd docker-base
docker build -t core/java21-base:latest .
cd ..

if %ERRORLEVEL% NEQ 0 (
    echo ERROR: Base image build failed!
    exit /b 1
)

echo.
echo ========================================
echo Base image built successfully!
echo ========================================

echo.
echo Step 2: Building All Microservices
echo ========================================

echo.
echo Using optimized docker-compose...
docker-compose -f docker-compose-optimized.yml build

if %ERRORLEVEL% NEQ 0 (
    echo ERROR: Service build failed!
    exit /b 1
)

echo.
echo ========================================
echo All services built successfully!
echo ========================================
echo.
echo To start services, run:
echo   docker-compose -f docker-compose-optimized.yml up -d
echo.
