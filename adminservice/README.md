# Admin Service - Deployment Guide

## Prerequisites
- Java 21 JDK
- Maven
- Docker & Docker Compose

## Build & Deploy Steps

### 1. Build the Application
```bash
mvnw.cmd clean package -DskipTests
```

### 2. Deploy with Docker Compose
```bash
docker-compose up --build
```

This will:
- Start PostgreSQL on port 2022
- Build and start the admin service on port 8086

### 3. Test the Service
```bash
# Add a bus route
curl -X POST http://localhost:8086/api/v1/addRoute ^
  -H "Content-Type: application/json" ^
  -d "{\"busnumber\":\"101\",\"source\":\"London\",\"destination\":\"Manchester\",\"price\":\"25\"}"

# Fetch a route
curl http://localhost:8086/api/v1/fetchRoute/101
```

### Stop Services
```bash
docker-compose down
```

## Notes
- Ensure Eureka server is running on port 8070 (or update docker-compose.yml)
- Database schema is auto-created on startup
