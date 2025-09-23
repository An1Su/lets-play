# Lets Play API

A Spring Boot REST API for a product management system with JWT authentication.

## Features

- JWT Authentication & Authorization
- User Management (Register, Login, Update)
- Product Management (CRUD operations)
- Product Search
- Input Validation & Sanitization
- MongoDB Integration
- CORS Support

## Tech Stack

- **Backend**: Spring Boot 3.x
- **Database**: MongoDB
- **Security**: Spring Security + JWT
- **Build Tool**: Maven
- **Java Version**: 17+


## Getting Started

### Prerequisites
- Java 17 or higher
- Maven 3.6+
- MongoDB

### Installation

1. **Clone the repository**
   ```bash
   git clone https://01.gritlab.ax/git/asuharev/lets-play.git
   cd lets-play
   chmod +x Run/install-dependencies.sh
   ./Run/install-dependencies.sh
    
   ```

2. **Configure MongoDB**
   - Start MongoDb server 
   ```bash 
   brew services start mongodb/brew/mongodb-community
   ```
   - Update `src/main/resources/application.properties` with your MongoDB connection string
   - Open MongoDbCompass and create a connection on localhost:27017

3. **Run the application**

    - Locate `lets-play/src/main/java/LetsPlayApplication.java` 
    - Run it using your IDE or Maven
    - Run it using the built-in terminal to compile/run in VS code

    - Or run it from the terminal directly:
   ```bash
   javac LetPlayApplication.java
   java LetsPlayApplication
   ```

4. **Access the API**
   - You can use Postman or any other REST client to test the API endpoints.
   - API Base URL: `https://localhost:8443` (HTTPS) or `http://localhost:8080` (HTTP)
   - The application will start on port 8443 (HTTPS) or 8080 (HTTP)
   - [Jump to API Endpoints.](#api-endpoints)

## [API Endpoints](#api-endpoints)

### Authentication
- `POST /api/auth/signup` - User registration
- `POST /api/auth/signin` - User login
- `POST /api/auth/logout` - User logout
- `GET /api/users/me` - Get current user info (requires USER role)
- `PUT /api/users/me` - Update user profile (requires USER role)
- Admin role allows to detele, update any user info


### Products (Public GET endpoints)
- `GET /api/products` - Get all products
- `GET /api/products/{id}` - Get product by ID


### Products (Authenticated endpoints)

- `POST /api/products` - Create product
- `PUT /api/products/{id}` - Update user's product 
- `DELETE /api/products/{id}` - Delete user's product
- `GET /api/products/my-products` - Get all products, created by signedin user
- Admin role allows to delete, update any product



## API Usage Examples
- [Jump to API Endpoints.](#api-endpoints)

### Register a new user
```bash
curl -X POST https://localhost:8443/api/auth/signup \
  -H "Content-Type: application/json" \
  -d '{
    "username": "john_doe",
    "email": "john@example.com",
    "password": "password123"
  }'
```

### Login
```bash
curl -X POST https://localhost:8443/api/auth/signin \
  -H "Content-Type: application/json" \
  -d '{
    "username": "john_doe",
    "password": "password123"
  }'
```

### Get all products (no auth required)
```bash
curl -X GET https://localhost:8443/api/products
```

### Get current user info (requires authentication)
```bash
curl -X GET https://localhost:8443/api/users/me \
  -H "Authorization: Bearer YOUR_JWT_TOKEN"
```

### Create a product (requires authentication)
```bash
curl -X POST https://localhost:8443/api/products \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -d '{
    "name": "Wireless Headphones",
    "description": "Noise-cancelling over-ear headphones",
    "price": 129.99
  }'
```

### Update user profile (requires authentication)
```bash
curl -X PUT https://localhost:8443/api/users/me \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -d '{
    "username": "new_username",
    "email": "newemail@example.com"
  }'
```

### Admin update any user (requires ADMIN role)
```bash
curl -X PUT https://localhost:8443/api/users/{userId} \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer ADMIN_JWT_TOKEN" \
  -d '{
    "username": "updated_username",
    "email": "updated@example.com",
    "password": "NewPassword123"
  }'
```

- [Jump to API Endpoints.](#api-endpoints)

## Configuration

### Database Configuration
Update `src/main/resources/application.properties`:
```properties
spring.data.mongodb.uri=mongodb://localhost:27017/lets-play
```

### JWT Configuration
JWT settings are configured in `src/main/resources/application.properties`:
```properties
letsplay.app.jwtSecret=your-secret-key
letsplay.app.jwtExpirationMs=86400000
```


## Project Structure

```
src/
├── main/
│   ├── java/com.letsplay/
│   │   ├── config/          # Configuration classes
│   │   ├── controller/      # REST controllers
│   │   ├── dto/            # Data Transfer Objects
│   │   ├── exception/      # Exception handlers
│   │   ├── model/          # Entity models
│   │   ├── repository/     # Data access layer
│   │   ├── security/       # Security configuration
│   │   ├── service/        # Business logic
│   │   ├── util/           # Utility classes
│   │   └── LetsPlayApplication.java # App main file
│   └── resources/
│       └── application.properties
└── test/                   # Test classes
```

## Security Features

- JWT-based authentication
- Role-based authorization (USER, ADMIN)
- Input validation and sanitization
- CORS configuration
- Password encryption with BCrypt

## Contributing

1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Submit a pull request

## License

This project is licensed under the MIT License.