# Cloud Meta Storage Backend

A production-ready, cloud-based file metadata management service built with Spring Boot, featuring secure authentication, S3-compatible storage, RBAC, file sharing, and soft delete/restore functionality.

## 📋 Table of Contents

- [Features](#features)
- [Tech Stack](#tech-stack)
- [Architecture](#architecture)
- [Prerequisites](#prerequisites)
- [Quick Start](#quick-start)
- [Configuration](#configuration)
- [API Documentation](#api-documentation)
- [Development](#development)
- [Testing](#testing)
- [Deployment](#deployment)
- [Troubleshooting](#troubleshooting)

## ✨ Features

- **Authentication & Authorization**
  - JWT-based authentication with access/refresh tokens
  - OAuth2 Google login support
  - BCrypt password hashing
  - Role-Based Access Control (RBAC)

- **File Management**
  - Presigned S3 upload flow (client uploads directly to S3)
  - Signed download URLs
  - Folder structure and organization
  - Soft delete with restore functionality
  - File starring/favorites
  - Search functionality

- **Sharing**
  - Internal user-to-user sharing (OWNER/EDITOR/VIEWER roles)
  - Public links with optional password protection and expiration
  - Permission enforcement at service layer

- **Storage**
  - S3-compatible object storage (AWS S3 or MinIO)
  - Metadata stored in PostgreSQL
  - Configurable file size limits

- **Operational**
  - Activity logging and audit trail
  - Rate limiting (Bucket4j)
  - Health checks and monitoring
  - OpenAPI/Swagger documentation
  - CI/CD with GitHub Actions

## 🛠️ Tech Stack

- **Backend Framework:** Spring Boot 3.4.1
- **Language:** Java 21 LTS
- **Database:** PostgreSQL 15
- **Object Storage:** AWS S3 / MinIO
- **Authentication:** Spring Security, JWT (JJWT 0.12.6)
- **Migration:** Flyway
- **Rate Limiting:** Bucket4j 8.10.1
- **Documentation:** SpringDoc OpenAPI 2.7.0
- **Testing:** JUnit 5, Mockito, Testcontainers
- **Build Tool:** Maven
- **Containerization:** Docker, Docker Compose

## 🏗️ Architecture

```
┌─────────────┐      ┌──────────────┐      ┌─────────────┐
│   Client    │─────▶│   Backend    │─────▶│  PostgreSQL │
│  (Web/App)  │◀─────│  Spring Boot │◀─────│  (Metadata) │
└─────────────┘      └──────────────┘      └─────────────┘
       │                      │
       │ Presigned URL        │
       │                      │
       ▼                      ▼
┌─────────────┐      ┌──────────────┐
│   S3/MinIO  │      │   Activity   │
│   (Files)   │      │     Log      │
└─────────────┘      └──────────────┘
```

### Upload Flow
1. Client requests upload initialization
2. Backend creates metadata record and generates presigned S3 PUT URL
3. Client uploads file directly to S3 using presigned URL
4. Client notifies backend of completion
5. Backend verifies S3 object and updates metadata

## 📦 Prerequisites

- **Java 21 LTS** (Eclipse Temurin / Adoptium recommended)
- **Maven 3.9+**
- **Docker** and **Docker Compose** (for local development)
- **PostgreSQL 15** (if running without Docker)
- **Git**

## 🚀 Quick Start

### 1. Clone the Repository

```bash
git clone https://github.com/yourusername/cloud-meta-storage-backend.git
cd cloud-meta-storage-backend
```

### 2. Setup Environment

```bash
cd backend
cp .env.example .env
# Edit .env with your configuration
```

### 3. Run with Docker Compose

```bash
docker-compose up --build
```

This will start:
- PostgreSQL on port `5432`
- MinIO on ports `9000` (API) and `9001` (Console)
- Backend application on port `8080`

### 4. Access the Application

- **API Base URL:** http://localhost:8080
- **Swagger UI:** http://localhost:8080/api/docs
- **MinIO Console:** http://localhost:9001
  - Username: `minioaccess`
  - Password: `miniosecret`

### 5. Test the API

Register a user:
```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "name": "John Doe",
    "email": "john@example.com",
    "password": "password123"
  }'
```

Login:
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "john@example.com",
    "password": "password123"
  }'
```

## ⚙️ Configuration

### Environment Variables

| Variable | Description | Default |
|----------|-------------|---------|
| `SPRING_PROFILES_ACTIVE` | Active profile (dev/prod) | `dev` |
| `DB_HOST` | PostgreSQL host | `localhost` |
| `DB_PORT` | PostgreSQL port | `5432` |
| `DB_NAME` | Database name | `cloudmeta` |
| `DB_USERNAME` | Database username | `postgres` |
| `DB_PASSWORD` | Database password | `postgres` |
| `JWT_SECRET` | JWT signing secret (min 256 bits) | *(required)* |
| `JWT_ACCESS_TTL_MINUTES` | Access token TTL | `15` |
| `JWT_REFRESH_TTL_DAYS` | Refresh token TTL | `7` |
| `AWS_ENDPOINT` | S3 endpoint (MinIO) | *(empty for AWS)* |
| `AWS_REGION` | AWS region | `us-east-1` |
| `AWS_ACCESS_KEY` | AWS/MinIO access key | `minioaccess` |
| `AWS_SECRET_KEY` | AWS/MinIO secret key | `miniosecret` |
| `S3_BUCKET` | S3 bucket name | `cloud-meta-storage` |
| `S3_USE_PATH_STYLE` | Path-style access | `false` |
| `MAX_UPLOAD_SIZE_BYTES` | Max file size | `52428800` (50MB) |

## 📚 API Documentation

### Authentication Endpoints

#### Register User
```http
POST /api/auth/register
Content-Type: application/json

{
  "name": "John Doe",
  "email": "john@example.com",
  "password": "password123"
}
```

#### Login
```http
POST /api/auth/login
Content-Type: application/json

{
  "email": "john@example.com",
  "password": "password123"
}

Response: {
  "accessToken": "eyJhbGciOiJIUzUxMiJ9...",
  "refreshToken": "eyJhbGciOiJIUzUxMiJ9...",
  "user": {
    "id": "uuid",
    "name": "John Doe",
    "email": "john@example.com"
  }
}
```

#### Refresh Token
```http
POST /api/auth/refresh
Content-Type: application/json

{
  "refreshToken": "eyJhbGciOiJIUzUxMiJ9..."
}
```

### File Endpoints

#### Initialize Upload
```http
POST /api/files/init-upload
Authorization: Bearer {accessToken}
Content-Type: application/json

{
  "fileName": "document.pdf",
  "contentType": "application/pdf",
  "size": 1024000,
  "parentFolderId": null
}

Response: {
  "uploadId": "uuid",
  "presignedUrl": "https://...",
  "objectKey": "user-id/uuid-document.pdf"
}
```

#### Upload File to S3
```bash
# Use presigned URL from previous step
curl -X PUT "{presignedUrl}" \
  -H "Content-Type: application/pdf" \
  --upload-file document.pdf
```

#### Complete Upload
```http
POST /api/files/complete-upload
Authorization: Bearer {accessToken}
Content-Type: application/json

{
  "uploadId": "uuid",
  "objectKey": "user-id/uuid-document.pdf",
  "checksum": "md5hash"
}

Response: {
  "fileId": 123,
  "downloadEndpoint": "/api/files/123/download"
}
```

#### Download File
```http
GET /api/files/{id}/download
Authorization: Bearer {accessToken}

Response: {
  "signedUrl": "https://...",
  "expiresInSeconds": 300
}
```

#### Delete File (Soft Delete)
```http
DELETE /api/files/{id}
Authorization: Bearer {accessToken}
```

### Sharing Endpoints

#### Create Internal Share
```http
POST /api/shares
Authorization: Bearer {accessToken}
Content-Type: application/json

{
  "fileId": 123,
  "targetUserEmail": "colleague@example.com",
  "role": "VIEWER"
}
```

#### Create Public Link
```http
POST /api/public-links
Authorization: Bearer {accessToken}
Content-Type: application/json

{
  "fileId": 123,
  "expiry": "2026-12-31T23:59:59",
  "password": "optional-password"
}

Response: {
  "id": 456,
  "url": "/public/abc123token",
  "token": "abc123token",
  "expiry": "2026-12-31T23:59:59",
  "hasPassword": true
}
```

#### Access Public Link
```http
POST /public/{token}
Content-Type: application/json

{
  "password": "optional-password"
}

Response: {
  "signedUrl": "https://...",
  "expiresInSeconds": 300
}
```

### Trash Endpoints

#### List Deleted Files
```http
GET /api/trash
Authorization: Bearer {accessToken}
```

#### Restore File
```http
POST /api/trash/{id}/restore
Authorization: Bearer {accessToken}
```

#### Permanently Delete
```http
DELETE /api/trash/{id}/purge
Authorization: Bearer {accessToken}
```

### Search
```http
GET /api/search?q=document&type=file&limit=20&offset=0
Authorization: Bearer {accessToken}
```

For complete API documentation, visit: http://localhost:8080/api/docs

## 💻 Development

### Running Locally (Without Docker)

1. Start PostgreSQL:
```bash
# Using Docker
docker run --name postgres -e POSTGRES_PASSWORD=postgres -p 5432:5432 -d postgres:15-alpine

# Or use local PostgreSQL installation
```

2. Start MinIO:
```bash
docker run -p 9000:9000 -p 9001:9001 \
  -e "MINIO_ROOT_USER=minioaccess" \
  -e "MINIO_ROOT_PASSWORD=miniosecret" \
  minio/minio server /data --console-address ":9001"
```

3. Set environment variables:
```bash
export DB_HOST=localhost
export DB_PORT=5432
export DB_NAME=cloudmeta
export DB_USERNAME=postgres
export DB_PASSWORD=postgres
export JWT_SECRET=my-super-secret-jwt-key-change-in-production-at-least-256-bits
export AWS_ENDPOINT=http://localhost:9000
export AWS_ACCESS_KEY=minioaccess
export AWS_SECRET_KEY=miniosecret
export S3_BUCKET=cloud-meta-storage
export S3_USE_PATH_STYLE=true
```

4. Run the application:
```bash
cd backend
mvn spring-boot:run
```

### Code Style

- Follow standard Java conventions
- Use Lombok for boilerplate reduction
- Write JavaDoc for public methods
- Keep controllers thin, business logic in services
- Enforce RBAC at service layer

## 🧪 Testing

### Run All Tests
```bash
cd backend
mvn test
```

### Run Integration Tests
```bash
mvn verify
```

### Generate Coverage Report
```bash
mvn jacoco:report
# Open target/site/jacoco/index.html
```

### Coverage Requirements
- Service layer: ≥ 60%
- Overall: ≥ 60%

### Test Categories

- **Unit Tests:** Mock dependencies, test service logic
- **Integration Tests:** Use Testcontainers for real database
- **Controller Tests:** MockMvc for REST endpoints

## 🚢 Deployment

### Build Docker Image
```bash
cd backend
docker build -t cloud-meta-storage-backend:latest .
```

### Deploy to Production

1. Set production environment variables
2. Use external PostgreSQL and S3 (AWS)
3. Set strong JWT secret
4. Enable HTTPS
5. Configure CORS for frontend domain
6. Set up monitoring and logging

### Environment-Specific Profiles

- `dev`: Development with debug logging
- `prod`: Production with optimized settings
- `test`: Testing with H2 in-memory database

## 🔧 Troubleshooting

### Database Connection Issues
```bash
# Check if PostgreSQL is running
docker ps | grep postgres

# Test connection
psql -h localhost -U postgres -d cloudmeta
```

### MinIO Connection Issues
```bash
# Check MinIO status
curl http://localhost:9000/minio/health/live

# Access MinIO console
open http://localhost:9001
```

### JWT Token Errors
- Ensure `JWT_SECRET` is at least 256 bits (32 characters)
- Check token expiration times
- Verify Bearer token format in Authorization header

### File Upload Issues
- Check S3 bucket exists
- Verify presigned URL hasn't expired
- Ensure file size doesn't exceed `MAX_UPLOAD_SIZE_BYTES`
- Check MinIO/S3 credentials

### Flyway Migration Errors
```bash
# Reset database (development only!)
docker-compose down -v
docker-compose up -d postgres
# Wait for PostgreSQL to start, then restart backend
docker-compose up backend
```

## 📄 License

MIT License - see LICENSE file for details

## 🤝 Contributing

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

## 📞 Support

For issues and questions:
- GitHub Issues: https://github.com/yourusername/cloud-meta-storage-backend/issues
- Email: support@cloudstorage.com

---

**Built with ❤️ using Spring Boot**
