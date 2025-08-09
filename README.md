# Funchive Storage Service

A Spring Boot microservice for file storage using MongoDB GridFS with asynchronous operations via Kafka messaging.

## Overview

The Storage Service provides comprehensive file management capabilities organized into three main folders:
- **Common**: Configuration files (JSON, YAML, XML, TXT)
- **Executable**: Executable files and scripts (JAR, ZIP, TAR, GZ, Python, Java)
- **Value**: Value representation files (JSON, CSV, Excel, XML, TXT)

## Features

- **File Upload/Download**: Upload and download files with metadata tracking
- **GridFS Storage**: Efficient storage of large files using MongoDB GridFS
- **Async Operations**: Asynchronous file deletion using Kafka messaging
- **File Validation**: Content type validation and file size limits per folder
- **Search Capabilities**: Search files by name, tags, or metadata
- **Pagination Support**: Paginated file listings with sorting
- **Health Monitoring**: Health check endpoints with detailed statistics
- **API Documentation**: Comprehensive Swagger/OpenAPI documentation
- **Error Handling**: Global exception handling with detailed error responses

## Architecture

```
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│   File Upload   │    │  MongoDB GridFS │    │  Kafka Topics   │
│   REST APIs     │────▶│     Storage     │    │ • file-delete   │
│                 │    │                 │    │ • retry         │
└─────────────────┘    └─────────────────┘    │ • dlq           │
                                              └─────────────────┘
```

## API Endpoints

### File Operations
- `POST /api/v1/files/upload` - Upload a file
- `GET /api/v1/files/{fileId}/download` - Download a file
- `GET /api/v1/files/{fileId}/metadata` - Get file metadata
- `DELETE /api/v1/files/{fileId}` - Delete file (async)
- `DELETE /api/v1/files/{fileId}/immediate` - Delete file (sync)
- `DELETE /api/v1/files/batch` - Batch delete files

### Search & Listing
- `GET /api/v1/files/folder/{folder}` - List files by folder (paginated)
- `GET /api/v1/files/search/name?filename={pattern}` - Search by filename
- `GET /api/v1/files/search/tags?tag={pattern}` - Search by tags

### Monitoring
- `GET /api/v1/files/statistics` - Get file statistics
- `GET /api/v1/health` - Basic health check
- `GET /api/v1/health/detailed` - Detailed health information

## Configuration

### Application Properties (application.yml)

```yaml
spring:
  application:
    name: funchive-storage-service
  
  data:
    mongodb:
      uri: mongodb://localhost:27017/funchive-storage
  
  kafka:
    bootstrap-servers: localhost:9092
  
  servlet:
    multipart:
      max-file-size: 500MB
      max-request-size: 500MB

app:
  storage:
    buckets:
      common: funchive-common-files
      executable: funchive-executable-files
      value: funchive-value-files
    size-limits:
      common: 100MB
      executable: 500MB
      value: 1GB
    allowed-types:
      common:
        - application/json
        - text/plain
        - application/yaml
        - application/xml
      executable:
        - application/java-archive
        - application/zip
        - text/x-python
      value:
        - application/json
        - text/csv
        - application/xml
```

## Getting Started

### Prerequisites
- Java 21+
- Maven 3.8+
- MongoDB 4.4+
- Apache Kafka 2.8+

### Running Locally

1. **Start Dependencies**
   ```bash
   # Start MongoDB
   docker run -d -p 27017:27017 --name mongodb mongo:latest
   
   # Start Kafka
   docker run -d -p 9092:9092 --name kafka \
     -e KAFKA_ZOOKEEPER_CONNECT=zookeeper:2181 \
     -e KAFKA_ADVERTISED_LISTENERS=PLAINTEXT://localhost:9092 \
     confluentinc/cp-kafka:latest
   ```

2. **Build and Run**
   ```bash
   mvn clean install
   mvn spring-boot:run
   ```

3. **Access API Documentation**
   - Swagger UI: http://localhost:8084/swagger-ui.html
   - OpenAPI Spec: http://localhost:8084/v3/api-docs

### Docker Deployment

```bash
# Build Docker image
docker build -t funchive-storage-service .

# Run with Docker Compose
docker-compose up -d
```

## Usage Examples

### Upload a File
```bash
curl -X POST "http://localhost:8084/api/v1/files/upload" \
  -H "Content-Type: multipart/form-data" \
  -F "file=@example.json" \
  -F "folder=COMMON" \
  -F "description=Configuration file" \
  -F "tags=config,json" \
  -F "uploadedBy=user123"
```

### Download a File
```bash
curl -X GET "http://localhost:8084/api/v1/files/{fileId}/download" \
  -o downloaded-file.json
```

### Search Files
```bash
# Search by filename
curl "http://localhost:8084/api/v1/files/search/name?filename=config"

# Search by tags
curl "http://localhost:8084/api/v1/files/search/tags?tag=json"
```

### Delete File (Async)
```bash
curl -X DELETE "http://localhost:8084/api/v1/files/{fileId}?deletedBy=user123&reason=cleanup"
```

## File Organization

### Folder Structure
```
GridFS Storage
├── Common Folder (funchive-common-files)
│   ├── Configuration files
│   ├── Max size: 100MB
│   └── Types: JSON, YAML, XML, TXT
├── Executable Folder (funchive-executable-files)
│   ├── Executable files and scripts
│   ├── Max size: 500MB
│   └── Types: JAR, ZIP, Python, Java
└── Value Folder (funchive-value-files)
    ├── Value representation files
    ├── Max size: 1GB
    └── Types: JSON, CSV, Excel, XML
```

## Kafka Topics

- **funchive-file-delete**: Main deletion topic (3 partitions, 7 days retention)
- **funchive-file-delete-retry**: Retry topic (3 partitions, 3 days retention)
- **funchive-file-delete-dlq**: Dead letter queue (1 partition, 30 days retention)

## Monitoring & Health

### Health Endpoints
- **Basic**: `GET /health` - Service status
- **Detailed**: `GET /health/detailed` - Includes file statistics and component status

### Metrics
- Prometheus metrics available at `/actuator/prometheus`
- File statistics by folder type
- Upload/download counters
- Error rates and response times

## Error Handling

The service provides comprehensive error handling with standardized error responses:

```json
{
  "timestamp": "2024-01-15T10:30:00",
  "status": 400,
  "error": "File Upload Error",
  "message": "File size exceeds maximum allowed limit",
  "path": "/api/v1/files/upload"
}
```

## Security

- CORS configuration for cross-origin requests
- File type validation based on folder
- Request size limits
- Request logging for audit trails

## Development

### Project Structure
```
src/main/java/com/funchive/storageservice/
├── config/          # Configuration classes
├── controller/      # REST controllers
├── dto/            # Data transfer objects
├── enums/          # Enumerations
├── exception/      # Custom exceptions
├── model/          # Data models
├── repository/     # Data repositories
└── service/        # Business logic
```

### Building
```bash
mvn clean compile
mvn test
mvn package
```

### Testing
```bash
# Run unit tests
mvn test

# Run integration tests
mvn test -Dtest=**/*IntegrationTest

# Generate test reports
mvn jacoco:report
```

## Contributing

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

## License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details. 