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

## API Endpoints

### Authentication
- `POST /api/auth/signup` - User registration
- `POST /api/auth/signin` - User login
- `POST /api/auth/logout` - User logout
- `GET /api/auth/me` - Get current user info (requires USER role)
- `POST /api/auth/update` - Update user profile (requires USER role)
- `PUT /api/auth/admin/update/{userId}` - Admin update any user (requires ADMIN role)

### Products (Public GET endpoints)
- `GET /api/products` - Get all products
- `GET /api/products/{id}` - Get product by ID
- `GET /api/products/search?name={name}` - Search products

### Products (Authenticated endpoints)
- `POST /api/products` - Create product (requires authentication)
- `PUT /api/products/{id}` - Update product (requires ADMIN role)
- `DELETE /api/products/{id}` - Delete product (requires USER role)

## Getting Started

### Prerequisites
- Java 17 or higher
- Maven 3.6+
- MongoDB

### Installation

1. **Clone the repository**
   ```bash
   git clone https://your-gitea-instance.com/username/lets-play.git
   cd lets-play
   ```

2. **Configure MongoDB**
   - Update `src/main/resources/application.properties` with your MongoDB connection string

3. **Run the application**
   ```bash
   ./mvnw spring-boot:run
   ```
   Or on Windows:
   ```bash
   mvnw.cmd spring-boot:run
   ```

4. **Access the API**
   - API Base URL: `http://localhost:8080`
   - The application will start on port 8080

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

## API Usage Examples

### Register a new user
```bash
curl -X POST http://localhost:8080/api/auth/signup \
  -H "Content-Type: application/json" \
  -d '{
    "username": "john_doe",
    "email": "john@example.com",
    "password": "password123"
  }'
```

### Login
```bash
curl -X POST http://localhost:8080/api/auth/signin \
  -H "Content-Type: application/json" \
  -d '{
    "username": "john_doe",
    "password": "password123"
  }'
```

### Get all products (no auth required)
```bash
curl -X GET http://localhost:8080/api/products
```

### Get current user info (requires authentication)
```bash
curl -X GET http://localhost:8080/api/auth/me \
  -H "Authorization: Bearer YOUR_JWT_TOKEN"
```

### Create a product (requires authentication)
```bash
curl -X POST http://localhost:8080/api/products \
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
curl -X POST http://localhost:8080/api/auth/update \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -d '{
    "username": "new_username",
    "email": "newemail@example.com"
  }'
```

### Admin update any user (requires ADMIN role)
```bash
curl -X PUT http://localhost:8080/api/auth/admin/update/{userId} \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer ADMIN_JWT_TOKEN" \
  -d '{
    "username": "updated_username",
    "email": "updated@example.com",
    "password": "NewPassword123"
  }'
```

## Project Structure

```
src/
├── main/
│   ├── java/com/letsplay/
│   │   ├── config/          # Configuration classes
│   │   ├── controller/      # REST controllers
│   │   ├── dto/            # Data Transfer Objects
│   │   ├── exception/      # Exception handlers
│   │   ├── model/          # Entity models
│   │   ├── repository/     # Data access layer
│   │   ├── security/       # Security configuration
│   │   ├── service/        # Business logic
│   │   └── util/           # Utility classes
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