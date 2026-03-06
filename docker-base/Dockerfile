FROM ubuntu:latest

# Install Java 21 JDK (common layer for all services)
RUN apt-get update && \
    apt-get install -y openjdk-21-jdk && \
    apt-get clean && \
    rm -rf /var/lib/apt/lists/*

# Verify Java installation
RUN java -version

# Set working directory
WORKDIR /app

# This base image will be reused by all microservices
