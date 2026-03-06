@echo off
echo ========================================
echo Building Base Docker Image
echo ========================================

cd docker-base
docker build -t core/java21-base:latest .
cd ..

echo.
echo ========================================
echo Base image built: core/java21-base:latest
echo ========================================
