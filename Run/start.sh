#!/bin/bash

echo "Starting Let's Play API..."

# Navigate to project root
cd "$(dirname "$0")/.."

# Check Java
if ! command -v java &> /dev/null; then
    echo "Java not found! Please install Java 17+"
    exit 1
fi

# Start MongoDB with Docker
if command -v docker &> /dev/null; then
    echo "Starting MongoDB..."
    if ! docker ps | grep -q "letsplay-mongodb"; then
        docker run -d --name letsplay-mongodb -p 27017:27017 mongo:latest > /dev/null 2>&1 || 
        docker start letsplay-mongodb > /dev/null 2>&1
    fi
    sleep 5
else
    echo "Docker not found! Please install Docker or MongoDB"
    exit 1
fi

# Build and run application
echo "Building application..."
chmod +x ./gradlew
./gradlew build -x test

echo "Starting application..."
echo "API will be available at: http://localhost:8080"
./gradlew bootRun
