# Microservices Project - Complete Build & Deployment Guide

## Project Architecture

This is a complete microservices-based bus booking system with:

- **Eureka Server** (8070) - Service registry
- **Config Server** (8071) - Centralized configuration
- **Gateway Server** (8072) - API gateway
- **Admin Service** (8086) - Bus route management
- **Booking Service** (8084) - Booking management
- **Inventory Service** (8085) - Seat inventory
- **Payment Service** (8087) - Payment processing
- **PostgreSQL** (2022) - Database
- **ActiveMQ** (61616, 8161) - Message broker

## Prerequisites

1. **Java 21 JDK** - [Download](https://adoptium.net/)
2. **Docker Desktop** - [Download](https://www.docker.com/products/docker-desktop/)

## Step-by-Step Deployment

### Step 1: Verify Prerequisites

```bash
# Check Java version
java -version

# Check Docker
docker --version
docker-compose --version

# Ensure Docker Desktop is running
docker ps
```

### Step 2: Build All Services

```bash
# Navigate to project root
cd "c:\Users\n421434\OneDrive - British Airways Plc\Desktop\MicroServices_Final\Microservices project"

# Run build script
build-all.cmd
```

This will build all 7 microservices (takes 5-10 minutes).

### Step 3: Deploy with Docker Compose

```bash
# Start all services
docker-compose up --build
```

Wait for all services to start (2-3 minutes). You'll see logs from all containers.

### Step 4: Verify Services

Open browser and check:

- Eureka Dashboard: http://localhost:8070
- ActiveMQ Console: http://localhost:8161/admin (admin/admin)
- Gateway: http://localhost:8072

### Step 5: Test the System

```bash
# Add a bus route (via Admin Service)
curl -X POST http://localhost:8072/api/v1/addRoute ^
  -H "Content-Type: application/json" ^
  -d "{\"busnumber\":\"101\",\"source\":\"London\",\"destination\":\"Manchester\",\"price\":\"25\"}"

# Fetch the route
curl http://localhost:8072/api/v1/fetchRoute/101
```

## Troubleshooting

### Build Failures
- Ensure Java 21 is installed: `java -version`
- Clean Maven cache: `mvnw.cmd clean`

### Docker Issues
- Ensure Docker Desktop is running
- Check port conflicts: `netstat -ano | findstr "8070"`
- Restart Docker Desktop

### Service Not Starting
- Check logs: `docker-compose logs [service-name]`
- Restart specific service: `docker-compose restart [service-name]`

## Useful Commands

```bash
# Stop all services
docker-compose down

# View logs
docker-compose logs -f

# View specific service logs
docker-compose logs -f admin-service

# Rebuild specific service
docker-compose up --build admin-service

# Remove all containers and volumes
docker-compose down -v
```

## Service Endpoints

| Service | Port | Endpoint Example |
|---------|------|------------------|
| Eureka | 8070 | http://localhost:8070 |
| Config | 8071 | http://localhost:8071 |
| Gateway | 8072 | http://localhost:8072 |
| Booking | 8084 | http://localhost:8084 |
| Inventory | 8085 | http://localhost:8085 |
| Admin | 8086 | http://localhost:8086/api/v1/fetchRoute/101 |
| Payment | 8087 | http://localhost:8087 |
| ActiveMQ | 8161 | http://localhost:8161/admin |

## Notes

- First startup takes longer as Docker downloads images
- Services start in dependency order (Eureka → Config → Others)
- Database schema is auto-created on first run
- All data persists in Docker volumes
