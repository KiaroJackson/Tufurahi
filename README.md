# Harusi Yangu — Tanzania Wedding Marketplace & Michango Platform

Full-stack Tanzanian wedding planning platform built with **Spring Boot 3.4 (Java 21)**, **Oracle Database** (with local Oracle-mode H2 `dev` profile), and **Vue 3 (Vite)**.

## Features
- **7 Wedding Vendor Categories (in Tsh):**
  - Social Halls (Venues)
  - MC & Sound
  - Catering Vendors
  - Transport Hire
  - Decor & Florals
  - Photography & Video
  - Wedding Cakes
- **Michango & Kamati Tracker:** Campaign progress bars, pledges (*Ahadi*) vs. paid contributions (*Michango*), Tanzanian payment rails (**M-Pesa, Mixx by YAS, Airtel Money, Halopesa, CRDB, NMB, Cash**), wish wall, and CSV ledger export.
- **Bookings & Quote Requests:** Couples request quotes for specific event dates & guest counts; vendors confirm or decline in the Vendor Portal.
- **Roles:** Public browsing, **Couple / Kamati**, **Vendor**, and **Admin**.

## Running Both Servers

### Terminal 1 — Backend (Spring Boot)
```powershell
cd D:\Projects\HarusiYangu\backend
mvn spring-boot:run
```
*(To use Oracle Database, configure `backend/src/main/resources/application-oracle.properties` and run `mvn spring-boot:run "-Dspring-boot.run.profiles=oracle"`.)*

### Terminal 2 — Frontend (Vue 3)
```powershell
cd D:\Projects\HarusiYangu\frontend
npm run dev
```

Open **http://localhost:5174** in your browser (Vite proxies `/api` to Spring Boot on `http://127.0.0.1:8081`).

### Demo Accounts
| Role | Username | Password |
| --- | --- | --- |
| **Couple / Kamati** | `couple` | `couple123` |
| **Vendor** | `vendor` | `vendor123` |
| **Admin** | `admin` | `admin123` |
