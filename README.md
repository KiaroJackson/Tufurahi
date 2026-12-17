# Tufurahi — Dar es Salaam Wedding Marketplace & Michango Platform

Full-stack Dar es Salaam wedding planning platform built with **Spring Boot 3.4 (Java 21)**, **Oracle Database** (with local Oracle-mode H2 `dev` profile), and **Vue 3 (Vite)**.

## Features
- **9 Wedding Vendor Categories across 79 Dar es Salaam Places (in Tsh):**
  - Social Halls (Venues), MC & Sound, Catering, Transport Hire, Decor & Florals, Photography & Video, Wedding Cakes, Bridal & Maids, E-Invitations & Cards
- **Direct Contact Unlock Flow:** Vendor phones stay locked until a booking request is `CONFIRMED` (with quoted price, deposit, and automatic SMS confirmation alert).
- **Private Couple Wedding Hub:** Live Wedding Budget vs. Michango tracker, SMS reminders, and Electronic Invitation Cards with QR gate check-in & WhatsApp/SMS broadcasting.
- **Verified Customer Reviews & Admin Moderation Queue.**

## Running Both Servers

### Terminal 1 — Backend (Spring Boot, port `8081`)
```powershell
cd D:\Projects\Tufurahi\backend
mvn spring-boot:run
```
*(To use Oracle Database, configure `backend/src/main/resources/application-oracle.properties` and run `mvn spring-boot:run "-Dspring-boot.run.profiles=oracle"`.)*

### Terminal 2 — Frontend (Vue 3, port `5174`)
```powershell
cd D:\Projects\Tufurahi\frontend
npm run dev
```

Open **http://localhost:5174** in your browser.

### Demo Accounts
| Role | Username | Password |
| --- | --- | --- |
| **Couple / Kamati** | `couple` | `couple123` |
| **Vendor** | `vendor` | `vendor123` |
| **Admin** | `admin` | `admin123` |
