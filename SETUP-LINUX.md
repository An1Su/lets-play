# Linux Setup Guide for Let's Play API

This guide will help you set up and run the Let's Play API on a new Linux computer.

## Prerequisites

### 1. Java 17 or Higher
```bash
# Ubuntu/Debian
sudo apt update
sudo apt install openjdk-17-jdk

# CentOS/RHEL/Fedora
sudo yum install java-17-openjdk-devel
# or
sudo dnf install java-17-openjdk-devel

# Verify installation
java -version
```

### 2. Maven (Build Tool)
```bash
# Ubuntu/Debian
sudo apt install maven

# CentOS/RHEL/Fedora
sudo yum install maven
# or
sudo dnf install maven

# Verify installation
mvn -version
```

### 3. MongoDB (Database)
Choose one of the following options:

#### Option A: Using Docker (Recommended)
```bash
# Install Docker
curl -fsSL https://get.docker.com -o get-docker.sh
sudo sh get-docker.sh
sudo usermod -aG docker $USER

# Start MongoDB with Docker
docker run -d --name letsplay-mongodb -p 27017:27017 mongo:latest
```

#### Option B: Install MongoDB directly
```bash
# Ubuntu/Debian
wget -qO - https://www.mongodb.org/static/pgp/server-6.0.asc | sudo apt-key add -
echo "deb [ arch=amd64,arm64 ] https://repo.mongodb.org/apt/ubuntu focal/mongodb-org/6.0 multiverse" | sudo tee /etc/apt/sources.list.d/mongodb-org-6.0.list
sudo apt-get update
sudo apt-get install -y mongodb-org

# Start MongoDB
sudo systemctl start mongod
sudo systemctl enable mongod
```

## Quick Start

### 1. Clone the Repository
```bash
git clone https://github.com/An1Su/lets-play.git
cd lets-play
```

### 2. Run the Application
```bash
# Make the startup script executable
chmod +x Run/start-linux.sh

# Start the application (this will check dependencies and start everything)
./Run/start-linux.sh
```

The script will:
- ✅ Check if Java 17+ is installed
- ✅ Check if Maven is installed  
- ✅ Start MongoDB (using Docker or system service)
- ✅ Build the application
- ✅ Start the API server

### 3. Access the API
- **API Base URL**: http://localhost:8080
- **Health Check**: http://localhost:8080/actuator/health
- **API Endpoints**: http://localhost:8080/api

## Manual Setup (Alternative)

If you prefer to run commands manually:

### 1. Start MongoDB
```bash
# Using Docker
docker run -d --name letsplay-mongodb -p 27017:27017 mongo:latest

# Or using system service
sudo systemctl start mongod
```

### 2. Build the Application
```bash
./mvnw clean package -DskipTests
```

### 3. Run the Application
```bash
./mvnw spring-boot:run
```

## API Endpoints

### Authentication
- `POST /api/auth/signup` - Register new user
- `POST /api/auth/signin` - Login
- `GET /api/auth/me` - Get current user (requires auth)

### Products (Public)
- `GET /api/products` - Get all products
- `GET /api/products/{id}` - Get product by ID
- `GET /api/products/search?name={name}` - Search products

### Products (Authenticated)
- `POST /api/products` - Create product (requires auth)
- `PUT /api/products/{id}` - Update product (requires ADMIN role)
- `DELETE /api/products/{id}` - Delete product (requires USER role)

## Testing the API

### 1. Register a user
```bash
curl -X POST http://localhost:8080/api/auth/signup \
  -H "Content-Type: application/json" \
  -d '{
    "username": "testuser",
    "email": "test@example.com",
    "password": "password123"
  }'
```

### 2. Login
```bash
curl -X POST http://localhost:8080/api/auth/signin \
  -H "Content-Type: application/json" \
  -d '{
    "username": "testuser",
    "password": "password123"
  }'
```

### 3. Get all products
```bash
curl -X GET http://localhost:8080/api/products
```

### 4. Run security tests
```bash
# Make sure the API is running first
chmod +x Run/security-test.sh
./Run/security-test.sh
```

## Configuration

### Database Configuration
The application is configured to connect to MongoDB on `localhost:27017` with database name `letsplay_db`.

To change the database configuration, edit `src/main/resources/application.properties`:
```properties
spring.data.mongodb.host=localhost
spring.data.mongodb.port=27017
spring.data.mongodb.database=letsplay_db
```

### JWT Configuration
JWT settings are in `src/main/resources/application.properties`:
```properties
jwt.secret=your-secret-key
jwt.expiration=86400
```

## Troubleshooting

### Port Already in Use
If port 8080 is already in use:
```bash
# Find what's using port 8080
sudo netstat -tulpn | grep :8080

# Kill the process
sudo kill -9 <PID>

# Or change the port in application.properties
server.port=8081
```

### MongoDB Connection Issues
```bash
# Check if MongoDB is running
docker ps | grep mongo
# or
sudo systemctl status mongod

# Check MongoDB logs
docker logs letsplay-mongodb
# or
sudo journalctl -u mongod
```

### Java Version Issues
```bash
# Check Java version
java -version

# Set JAVA_HOME if needed
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
```

## Production Deployment

For production deployment, see `src/main/resources/application-prod.properties` for HTTPS configuration and other production settings.

## Support

If you encounter any issues:
1. Check the logs in the terminal output
2. Verify all prerequisites are installed
3. Ensure MongoDB is running and accessible
4. Check that port 8080 is available
