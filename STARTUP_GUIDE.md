# Cloud Meta Storage Backend - Startup Guide

## Project Status: ✅ Built Successfully

The backend has been built and is ready to run. However, it requires external services (PostgreSQL and MinIO/S3) to be running.

## Prerequisites

You need the following services running:

### 1. PostgreSQL Database
- **Host**: localhost
- **Port**: 5432
- **Database**: cloudmeta
- **Username**: postgres
- **Password**: postgres

### 2. MinIO (S3-compatible storage)
- **Host**: localhost
- **Port**: 9000
- **Console**: localhost:9001
- **Access Key**: minioaccess
- **Secret Key**: miniosecret

## Option 1: Using Docker Compose (Recommended)

```bash
cd c:\new storage proj\zist\backend
docker-compose up -d
```

## Option 2: Manual Setup

### Install PostgreSQL
1. Download PostgreSQL 15 from https://www.postgresql.org/download/
2. Install and create database `cloudmeta` with user `postgres`
3. Ensure connection is accessible on localhost:5432

### Install MinIO
1. Download MinIO from https://min.io/download
2. Run: `minio server C:\minio-data`
3. Access console at http://localhost:9001
4. Create bucket `cloud-meta-storage`

## Starting the Application

Once services are running, start the backend:

### Windows PowerShell
```powershell
Set-ExecutionPolicy -ExecutionPolicy Bypass -Scope Process -Force
& "c:\new storage proj\zist\backend\run.ps1"
```

### Windows Command Prompt
```cmd
cd c:\new storage proj\zist\backend
java -jar target\cloud-meta-storage-backend-1.0.0.jar
```

## Application URLs

Once running:
- **API**: http://localhost:8080
- **Swagger UI**: http://localhost:8080/swagger-ui.html
- **API Docs**: http://localhost:8080/v3/api-docs

## Next Steps

1. **Build Status**: ✅ Maven build successful
2. **Compilation**: ✅ 0 compilation errors
3. **Packaging**: ✅ JAR created at target/cloud-meta-storage-backend-1.0.0.jar
4. **Database**: ⏳ Needs PostgreSQL running
5. **Storage**: ⏳ Needs MinIO running
6. **Application**: ⏳ Ready to start once dependencies are available

## Frontend

The frontend is located in the `frontend/` directory at the project root.

To run the frontend development server:
```bash
cd c:\new storage proj\zist\frontend
npm install
npm start
```

## Troubleshooting

### "Connection refused" errors
- Ensure PostgreSQL is running on localhost:5432
- Check DB credentials in .env file

### "No such bucket" errors
- Ensure MinIO is running on localhost:9000
- Create bucket `cloud-meta-storage` via MinIO console at localhost:9001

### Environment Variables
Check `.env` file in the backend directory for all configuration options.
