# 🚀 GrowFollowers

### Microservices-Based Social Media Management & Analytics Platform

GrowFollowers is a Java-based backend platform built with **Java 21, Spring Boot, and Spring Cloud**. It follows a microservices architecture to provide user authentication, social media account management, and analytics tracking through a centralized API Gateway.

The project demonstrates practical backend engineering concepts, including distributed systems, service discovery, centralized configuration, secure authentication, inter-service communication, database management, and containerized deployment.

---

## 🎯 Project Objectives

- Design and develop a scalable microservices-based backend.
- Implement secure authentication and authorization using JWT.
- Manage connected social media accounts.
- Provide analytics summaries, historical insights, and follower growth tracking.
- Implement service discovery using Netflix Eureka.
- Centralize application configuration using Spring Cloud Config.
- Route client requests through Spring Cloud Gateway.
- Containerize and deploy services using Docker Compose.

---

## 🛠️ Technology Stack

| Category | Technologies |
|---|---|
| Programming Language | Java 21 |
| Backend Framework | Spring Boot 4.2.0 |
| Microservices Framework | Spring Cloud |
| API Gateway | Spring Cloud Gateway |
| Service Discovery | Netflix Eureka |
| Configuration Management | Spring Cloud Config |
| Security | Spring Security, JWT, BCrypt |
| Database | MySQL 8.0 |
| ORM | Spring Data JPA, Hibernate |
| API Communication | REST APIs |
| Service Communication | REST, Eureka, Spring Cloud LoadBalancer |
| Monitoring | Spring Boot Actuator |
| Containerization | Docker, Docker Compose |
| Build Tool | Maven |
| Development Environment | IntelliJ IDEA |

---

## 🏗️ System Architecture

GrowFollowers follows a distributed microservices architecture. Each business service is independently deployable and communicates with other services through REST APIs.

The API Gateway provides a centralized entry point, while Eureka handles service registration and discovery. Spring Cloud Config manages shared application configuration.

### Architecture Components

| Component | Responsibility |
|---|---|
| Discovery Server | Registers and discovers microservices using Netflix Eureka. |
| Config Server | Provides centralized configuration to application services. |
| API Gateway | Handles incoming client requests and routes them to the appropriate service. |
| User Service | Manages user registration, authentication, and user-related operations. |
| Social Media Service | Manages connected social media accounts and account information. |
| Analytics Service | Provides analytics summaries, historical data, and scheduled analytics collection. |
| MySQL | Stores persistent data for individual business services. |

### Architecture Flow

```text
                 CLIENT APPLICATION
                         |
                         v
                  API GATEWAY
                    :8090
                         |
             +-----------+-----------+
             |           |           |
             v           v           v
         USER         SOCIAL       ANALYTICS
        SERVICE       SERVICE       SERVICE
         :8081         :8082         :8083
             |           |           |
             v           v           v
          USER DB     SOCIAL DB   ANALYTICS DB

                 SERVICE DISCOVERY
                   EUREKA :8761

                 CONFIG SERVER
                   :8888
```

---

## 🌐 Service Configuration & Ports

| Service | Port | Local URL |
|---|---:|---|
| Discovery Server | 8761 | http://localhost:8761 |
| Config Server | 8888 | http://localhost:8888 |
| User Service | 8081 | http://localhost:8081 |
| Social Media Service | 8082 | http://localhost:8082 |
| Analytics Service | 8083 | http://localhost:8083 |
| API Gateway | 8090 | http://localhost:8090 |
| MySQL (Docker Host Port) | 3307 | localhost:3307 |

**MySQL port configuration:** Host port `3307` maps to container port `3306`. This avoids conflicts with an existing local MySQL installation.

---

## ✨ Key Features

### 🔐 1. User Management & Authentication

- User registration and login.
- JWT-based authentication.
- Secure password hashing using BCrypt.
- Role-based authorization with USER and ADMIN roles.
- Protected REST API endpoints.
- Token-based access to secured resources.

### 📱 2. Social Media Account Management

- Connect and manage social media accounts.
- Instagram and YouTube mock OAuth integrations.
- Store social media account information.
- Manage connected account status.
- Internal service endpoints for account communication.

**Note:** Instagram and YouTube integrations currently use mock OAuth implementations rather than live third-party authorization.

### 📊 3. Analytics Management

- Analytics dashboard and summary.
- Historical analytics records.
- Follower growth tracking.
- Analytics snapshots.
- Data export functionality.
- Scheduled analytics collection.
- Inter-service communication with Social Media Service.

### ⚙️ 4. Microservices Infrastructure

- Netflix Eureka for service discovery.
- Spring Cloud Config for centralized configuration.
- Spring Cloud Gateway for API routing.
- Independent service deployment.
- REST-based inter-service communication.
- Spring Boot Actuator health monitoring.
- Docker-based containerization.

---

## 🔗 API Gateway & Routing

All client-facing API requests are routed through the centralized API Gateway.

**Gateway Base URL**

```text
http://localhost:8090
```

### Gateway Routes

| Service | Gateway Route | Destination |
|---|---|---|
| User Service | `/api/users/**` | USER-SERVICE |
| Admin APIs | `/api/admin/**` | USER-SERVICE |
| Social Media Service | `/api/social-accounts/**` | SOCIAL-MEDIA-SERVICE |
| Analytics Service | `/api/analytics/**` | ANALYTICS-SERVICE |

### Service Discovery

The API Gateway uses Eureka service discovery and Spring Cloud LoadBalancer to locate registered service instances.

Service destinations:

```properties
lb://USER-SERVICE
lb://SOCIAL-MEDIA-SERVICE
lb://ANALYTICS-SERVICE
```

Requests are routed to the appropriate registered service instead of relying on hardcoded service addresses.

---

## 🔒 Security Implementation

GrowFollowers implements application security using Spring Security and JSON Web Tokens (JWT).

Security features include:

- JWT-based authentication.
- BCrypt password hashing.
- Role-based authorization (USER and ADMIN).
- Protected REST API endpoints.
- Internal API key authentication for service-to-service communication.
- Externalized secrets using environment variables.
- Sensitive environment configuration excluded from Git.

**Security Best Practice:** Never commit database passwords, JWT secrets, internal API keys, or `.env` files to a public repository.

---

## 🗄️ Database Design

GrowFollowers uses MySQL 8.0 with separate databases for individual business microservices.

| Microservice | Database |
|---|---|
| User Service | `growfollowers_user_db` |
| Social Media Service | `growfollowers_social_db` |
| Analytics Service | `growfollowers_analytics_db` |

### Database Technologies

- MySQL 8.0
- Spring Data JPA
- Hibernate ORM
- SQL initialization scripts
- Docker named volume for persistent storage

Each business microservice maintains its own database to support service independence and separation of business responsibilities.

---

## 🐳 Docker Deployment

GrowFollowers supports containerized deployment using Docker and Docker Compose.

The Docker environment runs seven containers:

1. Discovery Server
2. Config Server
3. MySQL
4. User Service
5. Social Media Service
6. Analytics Service
7. API Gateway

### Prerequisites

- Docker Desktop
- Docker Engine
- Docker Compose
- Java 21 (for local development)
- Maven or the included Maven Wrapper

### 1. Clone the Repository

```powershell
git clone https://github.com/RomjanAli0266/GrowFollowers.git
cd GrowFollowers
```

Replace `https://github.com/RomjanAli0266/GrowFollowers.git` with your actual GitHub repository URL.

### 2. Configure Environment Variables

Create a `.env` file inside the `docker` directory.

```dotenv
MYSQL_ROOT_PASSWORD=your_mysql_password
DB_PASSWORD=your_database_password
JWT_SECRET=your_base64_jwt_secret
INTERNAL_API_KEY=your_internal_api_key
```

Use strong, unique credentials. The database root password and application database password must match the configuration expected by your MySQL initialization and service setup.

**Important:** Keep `.env` private and never upload it to GitHub.

### 3. Navigate to the Docker Directory

```powershell
cd docker
```

### 4. Validate Docker Compose Configuration

```powershell
docker compose config --quiet
```

### 5. Build All Service Images

```powershell
docker compose build
```

### 6. Start All Containers

```powershell
docker compose up -d
```

### 7. Verify Container Status

```powershell
docker compose ps
```

### 8. View Container Logs

```powershell
docker compose logs -f
```

To view logs for an individual service:

```powershell
docker compose logs -f analytics-service
```

### Stop the Application

```powershell
docker compose down
```

### Persistent Database Storage

MySQL data is stored in a Docker named volume called `mysql_data`.

To stop and remove containers and networks while preserving database data:

```powershell
docker compose down
```

**Warning:** Avoid `docker compose down -v` unless you intentionally want to delete the persistent database volume.

---

## 🩺 Infrastructure Health Monitoring

The application exposes health endpoints through Spring Boot Actuator.

| Component | Health Endpoint |
|---|---|
| Config Server | http://localhost:8888/actuator/health |
| API Gateway | http://localhost:8090/actuator/health |
| User Service | http://localhost:8081/actuator/health |
| Social Media Service | http://localhost:8082/actuator/health |
| Analytics Service | http://localhost:8083/actuator/health |

**Eureka Dashboard:** http://localhost:8761

The Eureka dashboard provides visibility into registered application instances and their service registration status.

---

## 📁 Project Structure

```text
GrowFollowers/
│
├── infrastructure/
│   ├── discovery-server/
│   ├── config-server/
│   │   └── config-repo/
│   └── api-gateway/
│
├── services/
│   ├── user-service/
│   ├── social-media-service/
│   └── analytics-service/
│
├── docker/
│   ├── docker-compose.yml
│   ├── .env
│   └── init/
│       └── 01-create-databases.sql
│
├── .gitignore
└── README.md
```

**Note:** The `.env` file is for local configuration only and must not be committed to GitHub.

---

## 📚 Engineering Concepts Demonstrated

This project provides practical experience with:

- Java object-oriented programming.
- Spring Boot application development.
- REST API design and implementation.
- Microservices architecture.
- Service registration and discovery.
- Centralized configuration management.
- JWT authentication and role-based authorization.
- Relational database design.
- Inter-service communication.
- Docker image creation and container orchestration.
- Application health monitoring.
- Environment-based configuration and secret management.

---

## 🚀 Future Enhancements

Potential areas for further development include:

- Flutter-based Android and iOS client application.
- Multi-language user interface.
- Live social media OAuth integrations.
- Real third-party social media analytics APIs.
- Advanced analytics and reporting.
- Additional monitoring and observability.
- Automated CI/CD pipeline.

---

## 👨‍💻 Project Information

**Project Name:** GrowFollowers
**Project Type:** Backend Microservices Application
**Primary Language:** Java 21
**Architecture:** Microservices
**Deployment:** Docker Compose

---

*GrowFollowers — Building a scalable foundation for social media management and analytics.*
