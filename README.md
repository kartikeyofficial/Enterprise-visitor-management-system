# AegisPass — Enterprise Visitor Management System

An enterprise-grade, full-stack **Visitor Management System (VMS)** built with **Spring Boot 4**, **Angular 19**, and **MySQL**. AegisPass streamlines visitor onboarding with cryptographic email OTP verification, Government ID validation and masking (Aadhar, PAN, Voter ID), host approval workflows, signed QR digital badges, and a reception command center for real-time check-in/check-out scanning and audit logging.

---

## 📖 About the Project

AegisPass replaces manual paper visitor logbooks with an end-to-end digital security workflow across three roles (`ROLE_VISITOR`, `ROLE_HOST`, and `ROLE_ADMIN`):

* **Multi-Step Visitor Registration**: Visitors verify their email via a 6-digit OTP, complete their profile and host/purpose details, and validate their Government ID (**Aadhar Card**, **PAN Card**, or **Voter ID**), which is stored in masked format (e.g., `XXXX-XXXX-1234`, `AB*****34F`, `ABC****567`).
* **Digital QR Badge Engine**: Generates Base64 QR visitor passes using **Google ZXing** and provides a dedicated printable badge view (`/badge/:passCode`).
* **Reception Command & QR Scanner**: Administrators sign in via passwordless email OTP (or password login) to access `/admin`, scan passes via live camera, uploaded QR images, or manual pass codes (`html5-qrcode`), manage check-ins/check-outs with timestamps (`Asia/Kolkata`), override pass approvals, manage enterprise hosts, and inspect security audit logs.
* **Host Approvals**: Hosts can review pending visitor passes, view verified ID status, and approve or reject entry with remarks.
* **Resilient Email Delivery**: Supports an HTTPS **Google Apps Script Mail Webhook** (port 443, useful on platforms that block outbound SMTP ports) with automatic fallback to standard SMTP via `spring-boot-starter-mail`.

---

## 🛠️ Tech Stack

### Backend
* **Language & Runtime**: Java 25 (Maven compiler source/target 21)
* **Framework**: Spring Boot 4.1.1 (`spring-boot-starter-web`, `spring-boot-starter-data-jpa`, `spring-boot-starter-security`, `spring-boot-starter-validation`, `spring-boot-starter-mail`)
* **Security**: Stateless JWT authentication (`io.jsonwebtoken:jjwt` 0.12.6), BCrypt password encoding, Role-Based Access Control (`ROLE_ADMIN`, `ROLE_HOST`, `ROLE_VISITOR`)
* **QR Code Generation**: Google ZXing 3.5.3 (`com.google.zxing:core`, `com.google.zxing:javase`)
* **Build & Containerization**: Apache Maven, Docker (`maven:3.9-eclipse-temurin-25` & `eclipse-temurin:25-jre`)

### Frontend
* **Framework**: Angular 19 (`^19.2.0`, standalone components)
* **Language & Reactive**: TypeScript (`~5.7.2`), RxJS (`~7.8.0`)
* **QR Scanning & UI Libraries**: `html5-qrcode` (`^2.3.8`), `canvas-confetti` (`^1.9.4`)
* **Styling & Assets**: Custom CSS3, Google Fonts (`Outfit`, `Plus Jakarta Sans`), Remix Icon (`4.2.0`)
* **Hosting Config**: Vercel SPA rewrites (`vercel.json`)

### Database
* **RDBMS**: MySQL 8.0+ (`mysql-connector-j`, HikariCP connection pooling, Hibernate/JPA)
* **Tables**: `users`, `otp_tokens`, `host_profiles`, `visitor_passes`, `check_in_records`, `audit_logs`

---

## 📁 Project Structure

### Repository Root
```text
Enterprise-visitor-management-system/
├── backend/                  # Spring Boot REST API & security layer
├── frontend/                 # Angular 19 SPA client
└── README.md
```

### Backend Structure (`backend/`)
```text
backend/
├── Dockerfile
├── pom.xml
└── src/
    ├── main/
    │   ├── java/com/enterprise/vms/
    │   │   ├── EnterpriseVmsApplication.java
    │   │   ├── config/
    │   │   │   ├── DataInitializer.java          # Seeds/syncs default admin user
    │   │   │   ├── GlobalExceptionHandler.java
    │   │   │   ├── JacksonConfig.java
    │   │   │   └── SecurityConfig.java           # Stateless JWT & CORS config
    │   │   ├── controller/
    │   │   │   ├── AdminController.java          # /api/admin/** (scan, stats, passes, hosts, logs)
    │   │   │   ├── AuthController.java           # /api/auth/** (OTP, profile, govt ID, login)
    │   │   │   ├── HostController.java           # /api/host/** (approvals, visitors, decisions)
    │   │   │   └── VisitorController.java        # /api/visitor/** (public badge, hosts, my-passes)
    │   │   ├── dto/                              # Request/response DTOs
    │   │   ├── model/                            # JPA entities & enums (User, HostProfile, VisitorPass, CheckInRecord, OtpToken, AuditLog, Role, PassStatus)
    │   │   ├── repository/                       # Spring Data JPA repositories
    │   │   ├── security/                         # JwtTokenProvider, JwtAuthenticationFilter, UserDetailsServiceImpl
    │   │   └── service/                          # AuthService, EmailService, GovtIdValidationService, HostManagementService, QrCodeService, ScanService, AnalyticsService, AuditLogService
    │   └── resources/
    │       ├── application.properties
    │       └── schema.sql
    └── test/
        └── java/com/enterprise/vms/
            ├── AdminOtpLoginTest.java
            ├── AdminPasswordSyncTest.java
            ├── GovtIdVerificationTest.java
            └── HostManagementTest.java
```

### Frontend Structure (`frontend/`)
```text
frontend/
├── angular.json
├── package.json
├── vercel.json
├── public/
│   ├── _redirects
│   ├── favicon.ico
│   └── image.png
└── src/
    ├── index.html
    ├── main.ts
    ├── styles.css
    ├── environments/
    │   ├── environment.ts                        # Development API URL
    │   └── environment.prod.ts                   # Production API URL
    └── app/
        ├── app.component.ts / .html / .css / .spec.ts
        ├── app.config.ts
        ├── app.routes.ts                         # Routes: /, /register, /admin, /login, /badge/:passCode
        ├── components/
        │   ├── admin/admin.component.ts          # Reception dashboard, QR scanner, host & log management
        │   ├── badge-view/badge-view.component.ts# Printable digital visitor badge
        │   ├── home/home.component.ts            # Landing page
        │   ├── login/login.component.ts          # Admin OTP sign-in
        │   ├── navbar/navbar.component.ts        # Top navigation bar
        │   └── register/register.component.ts    # Multi-step visitor registration & Govt ID KYC
        ├── guards/
        │   └── admin.guard.ts                    # Route guard for /admin
        ├── interceptors/
        │   └── auth.interceptor.ts               # Attaches Bearer JWT to API requests
        ├── models/
        │   └── models.ts                         # TypeScript interfaces & types
        └── services/
            ├── admin.service.ts
            ├── auth.service.ts
            └── visitor.service.ts
```

---

## 🚀 Clone & Setup Guide

### Prerequisites
* **Git**
* **Java 21+** (Java 25 recommended; matches `Dockerfile` and `pom.xml`)
* **Apache Maven 3.9+**
* **Node.js 20+** and **npm 9+**
* **MySQL 8.0+** (local or hosted instance)

### 1. Clone the Repository
```bash
git clone https://github.com/kartikeyofficial/Enterprise-visitor-management-system.git
cd Enterprise-visitor-management-system
```

### 2. Database Setup (MySQL)
Create the MySQL database (or let JDBC create it automatically with `createDatabaseIfNotExist=true`):
```sql
CREATE DATABASE IF NOT EXISTS visitor_management_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
```
*(Optional)* You can also initialize tables manually using [backend/src/main/resources/schema.sql](backend/src/main/resources/schema.sql), or let Hibernate auto-manage schema updates via `spring.jpa.hibernate.ddl-auto=update`.

### 3. Configure & Run the Backend (Spring Boot)
```bash
cd backend
```

Export your environment variables (see the [application.properties Environment Variables](#-applicationproperties--environment-variables) section below), or update `backend/src/main/resources/application.properties` for local development:

```bash
export DB_URL="jdbc:mysql://localhost:3306/visitor_management_db?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=Asia/Kolkata&allowPublicKeyRetrieval=true"
export DB_USERNAME="your_mysql_username"
export DB_PASSWORD="your_mysql_password"
export MAIL_USERNAME="your_email@gmail.com"
export MAIL_PASSWORD="your_gmail_app_password"
```

Start the backend server:
```bash
mvn spring-boot:run
```
* Backend API starts on: `http://localhost:8080`

#### Optional: Run Backend with Docker
```bash
cd backend
docker build -t aegispass-backend .
docker run -p 8080:8080 \
  -e DB_URL="jdbc:mysql://host.docker.internal:3306/visitor_management_db?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=Asia/Kolkata&allowPublicKeyRetrieval=true" \
  -e DB_USERNAME="your_mysql_username" \
  -e DB_PASSWORD="your_mysql_password" \
  -e MAIL_USERNAME="your_email@gmail.com" \
  -e MAIL_PASSWORD="your_gmail_app_password" \
  aegispass-backend
```

### 4. Configure & Run the Frontend (Angular 19)
```bash
cd frontend
npm install
```
For local backend development, verify `apiUrl` in [frontend/src/environments/environment.ts](frontend/src/environments/environment.ts) points to your local API (e.g., `http://localhost:8080/api`):
```ts
export const environment = {
  production: false,
  apiUrl: 'http://localhost:8080/api'
};
```
Start the Angular dev server:
```bash
npm start
```
* Frontend runs on: `http://localhost:4200`

---

## ⚙️ `application.properties` & Environment Variables

`backend/src/main/resources/application.properties` supports environment variable overrides via Spring Boot property placeholders.

### Supported Environment Variables

| Environment Variable | Property Key | Description | Example / Default |
|---|---|---|---|
| `DB_URL` | `spring.datasource.url` | MySQL JDBC connection URL | `jdbc:mysql://localhost:3306/visitor_management_db?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=Asia/Kolkata&allowPublicKeyRetrieval=true` |
| `DB_USERNAME` | `spring.datasource.username` | MySQL database username | `root` |
| `DB_PASSWORD` | `spring.datasource.password` | MySQL database password | `<your_mysql_password>` |
| `MAIL_HOST` | `spring.mail.host` | SMTP server host | `smtp.gmail.com` |
| `MAIL_PORT` | `spring.mail.port` | SMTP server port | `587` |
| `MAIL_USERNAME` | `spring.mail.username` | SMTP account email / sender address | `<your_smtp_email>` |
| `MAIL_PASSWORD` | `spring.mail.password` | SMTP password or Gmail App Password | `<your_smtp_app_password>` |
| `MAIL_WEBHOOK_URL` | `app.mail.webhook-url` | Optional Google Apps Script HTTPS webhook URL for OTP emails (port 443) | `<your_apps_script_web_app_url>` |

### Additional `application.properties` Keys
These keys are configured directly in `application.properties` (or overrideable via standard Spring Boot relaxed-binding env vars such as `JWT_SECRET`, `APP_ADMIN_EMAIL`, etc.):

```properties
# ==============================================================================
# Server & Application
# ==============================================================================
server.port=8080
spring.application.name=enterprise-vms

# ==============================================================================
# Database Configuration (MySQL)
# ==============================================================================
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
spring.datasource.url=${DB_URL:jdbc:mysql://localhost:3306/visitor_management_db?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=Asia/Kolkata&allowPublicKeyRetrieval=true}
spring.datasource.username=${DB_USERNAME:root}
spring.datasource.password=${DB_PASSWORD:your_mysql_password}
spring.datasource.hikari.connection-timeout=30000
spring.datasource.hikari.maximum-pool-size=10
spring.datasource.hikari.minimum-idle=2
spring.datasource.hikari.idle-timeout=300000
spring.datasource.hikari.max-lifetime=600000

# JPA & Hibernate
spring.jpa.hibernate.ddl-auto=update
spring.sql.init.mode=never
spring.jpa.open-in-view=false

# ==============================================================================
# Spring Mail & Webhook Configuration
# ==============================================================================
spring.mail.host=${MAIL_HOST:smtp.gmail.com}
spring.mail.port=${MAIL_PORT:587}
spring.mail.username=${MAIL_USERNAME:your_email@gmail.com}
spring.mail.password=${MAIL_PASSWORD:your_app_password}
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
spring.mail.properties.mail.smtp.starttls.required=true
spring.mail.properties.mail.smtp.connectiontimeout=5000
spring.mail.properties.mail.smtp.timeout=5000
spring.mail.properties.mail.smtp.writetimeout=5000

# Optional HTTPS Mail Webhook (useful when SMTP ports 587/465 are blocked)
app.mail.webhook-url=${MAIL_WEBHOOK_URL:}

# ==============================================================================
# JWT Security Settings
# ==============================================================================
jwt.secret=replace_with_a_secure_64_plus_char_hex_or_base64_secret
jwt.expiration-ms=86400000

# ==============================================================================
# Admin Seeding & OTP Configuration
# ==============================================================================
app.admin.email=admin@enterprise.com
app.admin.default-password=ChangeMe@123
app.admin.first-name=System
app.admin.last-name=Administrator
app.admin.phone=
app.admin.company=Enterprise Headquarters
app.otp.expiry-minutes=10
```

---

## 📡 REST API Overview

### Authentication & Registration (`/api/auth`)
* `POST /api/auth/register-email` — Dispatches a 6-digit email verification OTP
* `POST /api/auth/verify-otp` — Verifies visitor email OTP and returns a JWT
* `POST /api/auth/complete-profile` — Saves visitor & host details and generates the QR pass
* `POST /api/auth/verify-govt-id` — Validates and masks Aadhar, PAN, or Voter ID
* `POST /api/auth/admin/send-otp` — Sends a 6-digit login OTP to the administrator email
* `POST /api/auth/admin/verify-otp` — Verifies admin login OTP and returns a JWT
* `POST /api/auth/login` — Standard email/password login
* `GET /api/auth/me` — Returns current authenticated user details

### Visitor & Public Badge (`/api/visitor`)
* `GET /api/visitor/hosts` — Lists available enterprise hosts
* `GET /api/visitor/pass/{passCode}` — Fetches a digital visitor pass & QR badge
* `GET /api/visitor/my-passes` — Lists passes for the authenticated visitor

### Host Portal (`/api/host`)
* `GET /api/host/pending-approvals` — Lists passes awaiting host approval
* `GET /api/host/my-visitors` — Lists all visitors assigned to the host
* `POST /api/host/decision` — Approves or rejects a visitor pass with remarks

### Admin & Reception (`/api/admin`)
* `POST /api/admin/scan` — Decodes a QR pass and records check-in/check-out in MySQL
* `GET /api/admin/stats` — Dashboard metrics
* `GET /api/admin/passes` — Lists all visitor passes
* `POST /api/admin/pass-decision` — Admin pass approval/rejection override
* `GET /api/admin/check-in-history` — Real-time check-in/check-out history
* `GET /api/admin/audit-logs` — Security and compliance audit trail
* `GET / POST / PUT / DELETE /api/admin/hosts` — Full CRUD management for enterprise hosts
