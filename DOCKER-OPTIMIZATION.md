# Optimized Docker Build with Layered Images

## Architecture

This project uses a **layered Docker image approach** to optimize build times and reduce image sizes.

### Image Layers:

```
┌─────────────────────────────────────┐
│  Application Layer (Service JAR)    │  ← Only this changes per service
├─────────────────────────────────────┤
│  Base Image (core/java21-base)      │  ← Shared by all services
│  - Ubuntu Latest                    │
│  - Java 21 JDK                      │
│  - Common dependencies              │
└─────────────────────────────────────┘
```

## Benefits

✅ **Faster Builds**: Base image built once, reused by all services  
✅ **Smaller Images**: Shared layers reduce total disk usage  
✅ **Consistent Environment**: All services use same Java version  
✅ **Easy Updates**: Update Java once in base image  
✅ **Better Caching**: Docker caches base layers efficiently  

## Image Naming Convention

- **Base Image**: `core/java21-base:latest`
- **Service Images**: `service/<service-name>:version`

## Build Instructions

### Option 1: Build Everything (Recommended)

```bash
# Build base image + all services
build-optimized.cmd
```

### Option 2: Build Base Image Only

```bash
# Build just the base image
build-base-image.cmd
```

### Option 3: Build Individual Service

```bash
# Build specific service (after base image exists)
docker build -f Dockerfile.optimized -t service/booking-service:1 ./bookingservice
```

## Start Services

```bash
# Using optimized images
docker-compose -f docker-compose-optimized.yml up -d

# Or use the original docker-compose.yml (non-optimized)
docker-compose up -d
```

## Image Size Comparison

### Before Optimization (Each service builds Java separately):
- Each service: ~800 MB
- Total for 7 services: ~5.6 GB

### After Optimization (Shared base layer):
- Base image: ~600 MB (built once)
- Each service: ~50 MB (only JAR)
- Total: ~950 MB (85% reduction!)

## Dockerfile Structure

### Base Image (docker-base/Dockerfile):
```dockerfile
FROM ubuntu:latest
RUN apt-get update && apt-get install -y openjdk-21-jdk
WORKDIR /app
```

### Service Image (*/Dockerfile.optimized):
```dockerfile
FROM core/java21-base:latest
COPY target/*.jar app.jar
EXPOSE <port>
ENTRYPOINT ["java", "-jar", "app.jar"]
```

## Maintenance

### Update Java Version:
1. Edit `docker-base/Dockerfile`
2. Run `build-base-image.cmd`
3. Rebuild all services: `build-optimized.cmd`

### Add New Service:
1. Create `Dockerfile.optimized` in service directory
2. Add service to `docker-compose-optimized.yml`
3. Run `build-optimized.cmd`

## Troubleshooting

**Base image not found?**
```bash
# Build base image first
build-base-image.cmd
```

**Service build fails?**
```bash
# Ensure JAR exists in target/ directory
cd <service>
mvnw.cmd clean package -DskipTests
cd ..
```

**Want to use original Dockerfiles?**
```bash
# Use original docker-compose.yml
docker-compose up -d
```
