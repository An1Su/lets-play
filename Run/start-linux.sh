#!/bin/bash

echo "🚀 Starting Let's Play API on Linux..."
echo "====================================="

# Navigate to project root
cd "$(dirname "$0")/.."

# Colors for output
GREEN='\033[0;32m'
RED='\033[0;31m'
BLUE='\033[0;34m'
YELLOW='\033[1;33m'
NC='\033[0m'

# Function to check if command exists
command_exists() {
    command -v "$1" >/dev/null 2>&1
}

# Check Java
echo -e "${BLUE}Checking Java...${NC}"
if ! command_exists java; then
    echo -e "${RED}❌ Java not found!${NC}"
    echo "Please install Java 17 or higher:"
    echo "  Ubuntu/Debian: sudo apt update && sudo apt install openjdk-17-jdk"
    echo "  CentOS/RHEL: sudo yum install java-17-openjdk-devel"
    echo "  Or download from: https://adoptium.net/"
    exit 1
fi

# Check Java version
JAVA_VERSION=$(java -version 2>&1 | head -n 1 | cut -d'"' -f2 | cut -d'.' -f1)
if [ "$JAVA_VERSION" -lt 17 ]; then
    echo -e "${RED}❌ Java version $JAVA_VERSION found, but Java 17+ is required${NC}"
    exit 1
fi
echo -e "${GREEN}✅ Java $JAVA_VERSION found${NC}"

# Check Maven
echo -e "${BLUE}Checking Maven...${NC}"
if ! command_exists mvn; then
    echo -e "${RED}❌ Maven not found!${NC}"
    echo "Please install Maven:"
    echo "  Ubuntu/Debian: sudo apt install maven"
    echo "  CentOS/RHEL: sudo yum install maven"
    echo "  Or download from: https://maven.apache.org/download.cgi"
    exit 1
fi
echo -e "${GREEN}✅ Maven found${NC}"

# Check MongoDB
echo -e "${BLUE}Checking MongoDB...${NC}"
if command_exists docker; then
    echo -e "${YELLOW}🐳 Docker found - using Docker for MongoDB${NC}"
    echo "Starting MongoDB with Docker..."
    if ! docker ps | grep -q "letsplay-mongodb"; then
        echo "Creating MongoDB container..."
        docker run -d --name letsplay-mongodb -p 27017:27017 mongo:latest > /dev/null 2>&1 || 
        docker start letsplay-mongodb > /dev/null 2>&1
    else
        echo "MongoDB container already running"
    fi
    sleep 5
    echo -e "${GREEN}✅ MongoDB started with Docker${NC}"
elif command_exists mongod; then
    echo -e "${YELLOW}📦 Using system MongoDB${NC}"
    if ! pgrep -x "mongod" > /dev/null; then
        echo "Starting MongoDB service..."
        sudo systemctl start mongod || sudo service mongod start
    fi
    echo -e "${GREEN}✅ MongoDB service running${NC}"
else
    echo -e "${RED}❌ Neither Docker nor MongoDB found!${NC}"
    echo "Please install one of the following:"
    echo "  Docker: https://docs.docker.com/engine/install/"
    echo "  MongoDB: https://docs.mongodb.com/manual/installation/"
    exit 1
fi

# Build application
echo -e "${BLUE}Building application...${NC}"
chmod +x ./mvnw
./mvnw clean package -DskipTests

if [ $? -ne 0 ]; then
    echo -e "${RED}❌ Build failed!${NC}"
    exit 1
fi
echo -e "${GREEN}✅ Build successful${NC}"

# Start application
echo -e "${BLUE}Starting application...${NC}"
echo -e "${GREEN}🌐 API will be available at: https://localhost:8443 (HTTPS) or http://localhost:8080 (HTTP)${NC}"
echo -e "${YELLOW}📚 API Documentation: https://localhost:8443/api${NC}"
echo -e "${YELLOW}🔍 Health Check: https://localhost:8443/actuator/health${NC}"
echo ""
echo "Press Ctrl+C to stop the application"
echo ""

./mvnw spring-boot:run
