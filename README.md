# AegisPass - Enterprise Visitor Management System

An enterprise-grade, secure **Full-Stack Visitor Management System (VMS)** architected with **Java Spring Boot 3 & Maven**, **Angular 19**, and **MySQL**, adhering to a warm **Offwhite & Olive Green Aesthetic** (`#F7F7F2` & `#3A4B31`).

---

## 🌟 Key Architecture & Highlights

### 1. Backend Architecture (Java 21, Spring Boot 3.3.4, Maven)
* **RESTful Secure APIs**: Real-time visitor registration, host authorization, digital pass generation, and high-precision scan check-in.
* **Email OTP Verification**: Engineered using `spring-boot-starter-mail` for cryptographic 6-digit email OTP generation and validation.
* **Government ID Verification (Aadhaar via DigiLocker)**: Full DigiLocker consent, 6-digit security PIN verification, Aadhaar OTP validation, and masked Aadhaar storage (`XXXX-XXXX-1234`).
* **Digital QR Badge Engine**: High-resolution signed QR code generation in Base64 via Google ZXing library (`com.google.zxing:core` and `javase`).
* **Reception QR Scanner & Check-in Logging**: Admin scanner decodes passes, updates lifecycle state (`CHECKED_IN` / `CHECKED_OUT`), and **persists the exact scan date & time in MySQL**.
* **Role-Based Access Control (RBAC) & JWT**: Stateless JSON Web Token authentication securing `ROLE_ADMIN`, `ROLE_HOST`, and `ROLE_VISITOR`.
* **Specific Admin Account**: Configured for `rajputkartikey10@gmail.com` with complete administrative rights.

### 2. Frontend Development (Angular 19, TypeScript, HTML5/CSS3)
* **Offwhite & Olive Green Aesthetic**: Curated palette (`#F7F7F2`, `#3A4B31`, `#607255`, `#DEE6D8`), typography (Outfit & Plus Jakarta Sans), glassmorphism, micro-animations, and celebratory confetti effects.
* **Multi-Step Interactive Flow**: Email OTP dispatch ➔ OTP confirmation ➔ Visitor & host details ➔ DigiLocker Aadhaar e-KYC ➔ Scannable Digital Badge.
* **Reception Command Dashboard**: Live optical QR scanner (camera, QR image upload, and fast pass token input), real-time check-in table with scan timestamps, host approval overrides, and security audit logs.
* **Host Staff Portal**: Enterprise hosts can review visitor details, verify government ID status, and approve/decline entry with remarks.
* **Printable Digital Badge View**: Print-ready badge layout formatted for standard security passes.

### 3. Database Optimization (MySQL with JPA/Hibernate)
* Optimized relational schemas in MySQL (`users`, `otp_tokens`, `digilocker_verifications`, `host_profiles`, `visitor_passes`, `check_in_records`, `audit_logs`).
* Indexed foreign keys on `pass_id`, `user_id`, `check_in_time`, `scanned_by_admin`, and `status` for rapid audit and analytics queries.
* Complete `schema.sql` script ready for production deployment.

---

## 🚀 Quick Start Guide

### Prerequisites
* **Java 21 LTS** or **Java 25**
* **Apache Maven 3.9+**
* **Node.js 20+** / **npm 9+**
* **MySQL 8.0+** (running on `localhost:3306`)

---

### Step 1: Database Setup (MySQL)

Create the database in MySQL:
```sql
CREATE DATABASE IF NOT EXISTS visitor_management_db 
  CHARACTER SET utf8mb4 
  COLLATE utf8mb4_unicode_ci;
```

Update your MySQL credentials in `backend/src/main/resources/application.properties` (or export environment variables):
```properties
spring.datasource.url=jdbc:mysql://localhost:3306/visitor_management_db?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=Asia/Kolkata&allowPublicKeyRetrieval=true
spring.datasource.username=root
spring.datasource.password=your_mysql_password
```
*(Note: If MySQL credentials are not supplied, the application automatically falls back to an embedded MySQL-compatible database so you can test immediately without interruption).*

---

### Step 2: Start the Backend (Spring Boot)

```bash
cd backend
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64   # or your Java 21 path
mvn spring-boot:run
```
* Backend runs at: `http://localhost:8080`
* Default Admin seeded: `rajputkartikey10@gmail.com` (Password: `Admin@12345`)

---

### Step 3: Start the Frontend (Angular 19)

```bash
cd frontend
npm install
npm start
```
* Frontend runs at: `http://localhost:4200`

---

## 👥 Pre-Configured Test Credentials

| Role | Email | Password | Purpose |
|---|---|---|---|
| **Admin** | `rajputkartikey10@gmail.com` | `Admin@12345` | Reception Gate QR Scanner, Check-in history, Audit logs |
| **Host 1** | `vikram.sarabhai@enterprise.com` | `Host@12345` | CTO, Engineering Host Approvals |
| **Host 2** | `priya.sharma@enterprise.com` | `Host@12345` | HR Director Host Approvals |
| **Visitor** | Any email (e.g. `visitor@example.com`) | Self-register with OTP | Visitor check-in, DigiLocker e-KYC, Badge generation |

---

## 📡 REST API Summary

### Authentication & Registration
* `POST /api/auth/register-email` — Sends 6-digit OTP using `spring-boot-starter-mail`
* `POST /api/auth/verify-otp` — Verifies email OTP and returns JWT token
* `POST /api/auth/complete-profile` — Saves visitor details and generates QR Code visitor pass
* `POST /api/auth/digilocker/initiate` — Initiates Aadhaar KYC transaction
* `POST /api/auth/digilocker/verify` — Verifies DigiLocker PIN & Aadhaar OTP
* `POST /api/auth/login` — Sign in for Admin (`rajputkartikey10@gmail.com`), Hosts, or Visitors

### Reception & Scanning (Admin)
* `POST /api/admin/scan` — Scans visitor QR code, validates pass, records check-in status, and **persists scan date & time in MySQL**
* `GET /api/admin/check-in-history` — Fetches real-time scan history with timestamps and operator ID
* `GET /api/admin/stats` — Dashboard statistics (Visitors today, Active inside, Pending approvals)
* `GET /api/admin/passes` — Lists all visitor passes with approval override capabilities
* `GET /api/admin/audit-logs` — Security and access compliance trail

### Host & Public Badge
* `GET /api/visitor/hosts` — Retrieves active hosts for visitor selection dropdown
* `GET /api/visitor/pass/{passCode}` — Retrieves digital badge for print or QR display
* `GET /api/host/pending-approvals` — Host pending queue
* `POST /api/host/decision` — Host approves or declines pass with remarks
