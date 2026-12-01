# CampusCarry — Peer-to-Peer City-to-Campus Procurement & Micro-Delivery Marketplace

> **B.Tech Project (Department of Information Technology)**  
> **Institute:** Shri Guru Gobind Singhji Institute of Engineering and Technology (SGGSIE&T), Nanded  
> **Student:** Shaikh Shoaib Fazal (`2024BIT510`)  
> **Project Guide:** Prof. A. M. Fajge

---

## Live Deployment & Documentation

| Resource | Link |
| :--- | :--- |
| **Live Web Application (Frontend)** | [https://campuscarry-sggs.netlify.app](https://campuscarry-sggs.netlify.app) *(Backup: [symphonious-smakager-ea1a88.netlify.app](https://symphonious-smakager-ea1a88.netlify.app))* |
| **Live Backend API** | [https://campuscarry-backend-rhe2.onrender.com/api/v1](https://campuscarry-backend-rhe2.onrender.com/api/v1) |
| **API Docs (Swagger UI)** | [https://campuscarry-backend-rhe2.onrender.com/api/v1/docs/swagger-ui.html](https://campuscarry-backend-rhe2.onrender.com/api/v1/docs/swagger-ui.html) |
| **Project Report (PDF)** | [CampusCarry_Project_Report.pdf](./CampusCarry_Project_Report.pdf) |

> **Note on Cloud Hosting:** The backend runs on Render's free Docker tier, which spins down after 15 minutes of inactivity. The very first request after idle periods may take ~50 seconds to wake up; subsequent requests execute in under a second.

---

## Overview

Engineering campuses located 8–10 km outside city centers (such as SGGSIE&T Nanded) leave hostel students spending ₹150–₹250 in transit fares and 2–3 hours to procure urgent medicines, electronics components, lab prints, or groceries. Meanwhile, day-scholars and commuting students travel between city markets and campus daily.

**CampusCarry** connects **Requesters** (students needing city items) with **Helpers** (commuting peers) in a verified campus-only marketplace secured by:
- **Razorpay Escrow Vault** (plus optional **Cash on Handover**),
- **Cryptographic 6-Digit OTP Handover Verification**,
- **Atomic Task Acceptance** to prevent race conditions,
- **Pre-Purchase & Post-Purchase Cancellation Safeguards**, and
- **Dynamic Trust Score Engine** with a high-value gate (Trust Score ≥ 70 for budgets above ₹1,000).

---

## Key Features

1. **Verified Student Onboarding & RBAC:** JWT stateless authentication (Access + Refresh tokens), BCrypt password hashing, and Student ID verification (`STUDENT` and `ADMIN` roles).
2. **Structured Procurement Marketplace:** Category filtering, item budget cap, delivery reward tip, deadline, and designated campus handover zones (Hostel Gates, Library, Canteen).
3. **Dual Payment Architecture:** Prepaid Online Escrow (Razorpay checkout + HMAC-SHA256 verification) or Cash on Handover.
4. **Optional Receipt Requirement:** Requesters can toggle whether a store receipt photo is required (ideal for local street food or xerox shops).
5. **Cryptographic OTP Handover & Wallet Settlement:** Funds remain locked in escrow until the requester shares their 6-digit OTP at physical delivery, immediately crediting the helper's in-app wallet (with UPI withdrawal support).
6. **Pre-Purchase vs. Post-Purchase Safeguards:** Cancelling before item purchase issues an instant **100% wallet refund** without penalizing the helper. Once marked `PURCHASED`, direct cancellation is blocked and routed through an Admin Dispute resolution desk.
7. **Real-Time Coordination Chat & Notifications:** Built with WebSocket / STOMP (`SockJS`).
8. **Dynamic Trust Score Engine (0–100):** Updates automatically on completions, ratings, cancellations, and disputes.

---

## Tech Stack

- **Frontend:** React 18, TypeScript, Vite, Tailwind CSS, React Router 6, React Hook Form, Zod, TanStack React Query, Zustand, Axios, `@stomp/stompjs`
- **Backend:** Java 21, Spring Boot 3.3.4, Spring Security 6 (JJWT 0.12.6), Spring Data JPA / Hibernate, Spring WebSocket, Flyway Migrations, SpringDoc OpenAPI 3
- **Database:** PostgreSQL 17 (12+ core relational entities managed via `V1`–`V9` Flyway SQL scripts)
- **APIs & Cloud:** Razorpay Payment Gateway API (`razorpay-java`), Netlify (Frontend CDN), Render Web Service (Docker), Render Managed PostgreSQL (Singapore)

---

## Demo Credentials (Pre-Seeded & Verified)

All demo accounts are pre-verified and seeded automatically via `DataInitializer`:

| Role | Email | Password | Details |
| :--- | :--- | :--- | :--- |
| **Admin** | `admin@campus.edu` | `Admin@123` | Admin Dashboard & Dispute Arbitration (`/admin`) |
| **Student (Top Helper)** | `student1@campus.edu` | `Student@123` | Trust Score: **95** (passes ₹1,000+ high-value gate) |
| **Student** | `student2@campus.edu` | `Student@123` | Trust Score: **88** |
| **Student** | `student3@campus.edu` | `Student@123` | Trust Score: **76** |
| **Student (Low Trust)** | `student4@campus.edu` | `Student@123` | Trust Score: **45** (blocked on ₹1,000+ high-value tasks) |

---

## Repository Structure

```text
.
├── README.md                        # Project overview & live deployment links
├── CampusCarry_Project_Report.pdf   # Complete academic BTP project report (PDF)
├── CampusCarry_Project_Report.md    # Project report source (Markdown)
└── campuscarry/
    ├── backend/                     # Spring Boot 3.3.4 (Java 21) REST + WebSocket API & Dockerfile
    ├── frontend/                    # React 18 + TypeScript + Vite + Tailwind CSS SPA
    ├── docker-compose.yml           # Multi-container local setup (DB, Backend, Frontend, Mailpit)
    └── README.md                    # Detailed local development & test instructions
```

For full local setup and automated test suite commands, see [campuscarry/README.md](./campuscarry/README.md).
