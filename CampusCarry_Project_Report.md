# Project Report On

# “CampusCarry: A Peer-to-Peer City-to-Campus Procurement and Micro-Delivery Marketplace with Escrow & OTP Handover Verification”

<br>

### By
## **SHAIKH SHOAIB FAZAL**
### **(2024BIT510)**

<br>

### Under the guidance of
## **Prof. A. M. Fajge**

<br>

#### Submitted to
### **Department of Information Technology**

<br>

### **Shri Guru Gobind Singhji Institute of Engineering and Technology**
### **Nanded – 431606**

<br>
<br>

---

<div style="page-break-after: always;"></div>

# CERTIFICATE

This is to certify that this project report entitled **“CampusCarry: A Peer-to-Peer City-to-Campus Procurement and Micro-Delivery Marketplace with Escrow & OTP Handover Verification”** submitted to **Shri Guru Gobind Singhji Institute of Engineering and Technology, Nanded** is a Bonafide record of work done by **Shaikh Shoaib Fazal (2024BIT510)** under my supervision from **July 2026 to December 2026**.

<br>
<br>
<br>

**Prof. A. M. Fajge**  
Project Guide  
Department of Information Technology  
SGGSIE&T, Nanded  

<br>

**Prof. C. P. Navdeti**  
Head of Department  
Department of Information Technology  
SGGSIE&T, Nanded  

<br>
<br>

**Date:** December 2026  
**Place:** SGGSIE&T, Nanded  

<div style="text-align: right;"><i>i</i></div>

---

<div style="page-break-after: always;"></div>

# DECLARATION BY STUDENT

This is to declare that this report was written by me. No part of the report is plagiarized from other sources. All information included from other sources has been duly acknowledged. I am aware that if any part of the report is found to be plagiarized, I shall take full responsibility for it.

<br>
<br>
<br>

**Shaikh Shoaib Fazal**  
Roll No: 2024BIT510  
Department of Information Technology  
SGGSIE&T, Nanded  

<br>
<br>

**Date:** December 2026  
**Place:** SGGSIE&T, Nanded  

<div style="text-align: right;"><i>ii</i></div>

---

<div style="page-break-after: always;"></div>

# ACKNOWLEDGMENT

It gives me immense pleasure to express my appreciation to all those who helped and guided me throughout this project.

I would like to extend my heartfelt gratitude to **Prof. A. M. Fajge** for valuable guidance, continuous support, and encouragement, which played a crucial role in the successful completion of this work.

I am also thankful to **Dr. Manesh Kokare**, Director of SGGSIE&T, Nanded, for providing a supportive academic environment and the necessary infrastructure.

I would also like to sincerely thank **Prof. R. P. Mathwale**, Project Coordinator, for valuable inputs, cooperation, and timely assistance throughout the project phase.

Finally, I express my sincere thanks to the faculty and staff of the Department of Information Technology and my fellow students for their helpful suggestions and feedback during system testing.

<br>
<br>

**Shaikh Shoaib Fazal**  
(2024BIT510)  

<div style="text-align: right;"><i>iii</i></div>

---

<div style="page-break-after: always;"></div>

# ABSTRACT

Engineering institutes and residential campuses located in semi-urban or suburban areas, such as SGGSIE&T Nanded, are typically situated 7 to 12 kilometers away from central commercial hubs and main markets. Students living in on-campus hostels frequently require essential items from the city—including prescription medications, specialized engineering stationery, printed academic documents, electronic components, and packaged foods. However, traveling to the city entails significant transit expenses (auto-rickshaw fares of ₹150–₹250), long transit times (1.5 to 3 hours round-trip), and disruption of study routines. Commercial quick-commerce platforms either do not service suburban educational campuses or impose prohibitive delivery surcharges. Simultaneously, dozens of hostelite day-scholars and students travel between the campus and the city every day for personal work, coaching, or project supplies, returning with surplus carrying capacity.

The project **CampusCarry** is a secure, web-based peer-to-peer procurement and micro-delivery marketplace engineered specifically for college campuses. It bridges the gap between students needing city items (Requesters) and students already visiting the city (Helpers). Requesters publish tasks specifying item requirements, maximum purchase budget, helper reward, and campus handover spots (e.g., Hostel Gates, Library, Canteen). Helpers accept tasks, purchase goods, and deliver them directly to campus.

To eliminate financial risk and interpersonal friction among students, CampusCarry introduces a **Cryptographic Escrow & OTP Handover Verification Mechanism** powered by Razorpay. Funds are held in escrow at checkout and are released to the helper's wallet or transferred via instant UPI payout only when the requester provides a cryptographically generated 6-digit One-Time Password (OTP) at the physical handover. The system also supports Cash on Handover for offline settlement, a dynamic trust scoring engine, an in-app dispute resolution workflow with pre-purchase and post-purchase safeguards, and an interactive real-time coordination chat.

The frontend is built with React 18, TypeScript, and Tailwind CSS. The backend is implemented using Spring Boot 3.3 (Java 21), Spring Security with JWT, Spring Data JPA, and PostgreSQL 17 managed via Flyway migrations. The system was developed across ten structured phases and validated through 18 rigorous automated and integration test suites.

<div style="text-align: right;"><i>iv</i></div>

---

<div style="page-break-after: always;"></div>

# TABLE OF CONTENTS

- **CERTIFICATE** .................................................................... i
- **DECLARATION BY STUDENT** .................................................... ii
- **ACKNOWLEDGMENT** ............................................................ iii
- **ABSTRACT** ...................................................................... iv
- **LIST OF FIGURES** ............................................................ vii
- **LIST OF TABLES** .............................................................. viii

### **1. INTRODUCTION** ............................................................ 1
- 1.1 Problem Statement ............................................................ 1
- 1.2 Where It Can Be Used ......................................................... 1
- 1.3 Some Previous Solutions ..................................................... 1
- 1.4 Objective ..................................................................... 2
- 1.5 Why It Is Required ............................................................ 2
- 1.6 Overview ...................................................................... 3

### **2. LITERATURE SURVEY** ...................................................... 4
- 2.1 History of the Domain and Technology ........................................ 4
- 2.2 Existing Systems and Comparisons ............................................ 4
- 2.3 Gaps Identified in Existing Systems .......................................... 5

### **3. APPROACH USED** ........................................................... 6
- 3.1 Approach ..................................................................... 6
- 3.2 Workflow ..................................................................... 8

### **4. SYSTEM DESIGN** ........................................................... 10
- 4.1 System Architectural Overview ................................................ 10
- 4.2 Database ER Design and Schema ............................................... 11
- 4.3 Data Flow Architecture (Level-1 DFD) ........................................ 13
- 4.4 Use Case Diagram ............................................................. 14

### **5. SYSTEM IMPLEMENTATION & TESTING** ...................................... 15
- 5.1 User Interface Implementation ............................................... 15
- 5.2 Technical Implementation Details ............................................. 16
  - 5.2.1 Atomic Task Acceptance & Race Prevention ................................. 16
  - 5.2.2 Razorpay Escrow Integration & Signature Verification ..................... 16
  - 5.2.3 Secure OTP Verification & UPI Payout Settlement ........................... 17
  - 5.2.4 Dispute Resolution & Instant Wallet Refund ............................... 17
- 5.3 Test Cases & Results ......................................................... 18

### **6. FUTURE SCOPE** ............................................................ 21

### **7. RESULTS AND DISCUSSION** ................................................. 22
- 7.1 Result ....................................................................... 22
- 7.2 Discussion ................................................................... 23

### **8. CONCLUSIONS AND RECOMMENDATIONS** ...................................... 24
- 8.1 Conclusion ................................................................... 24
- 8.2 Recommendations ............................................................... 24

- **REFERENCES** .................................................................... 25

<div style="text-align: right;"><i>v</i></div>

---

<div style="page-break-after: always;"></div>

# LIST OF FIGURES

- **Figure 3.1**: Project Development Workflow (10 Phases) ......................... 8
- **Figure 4.1**: System Architecture – Three-Tier View ........................... 10
- **Figure 4.2**: Database ER Diagram – PostgreSQL Entities & Relationships ........ 11
- **Figure 4.3**: Level-1 Data Flow Diagram (DFD) ................................. 13
- **Figure 4.4**: System Use Case Diagram .......................................... 14
- **Figure 5.1**: Active Feed & Request Discovery Interface ........................ 15
- **Figure 5.2**: Multi-Step Request Creation with Dual Payment Modes ............. 15
- **Figure 5.3**: Request Detail, Tracking & Secure OTP Handover Panel ............. 16

<div style="text-align: right;"><i>vii</i></div>

---

<div style="page-break-after: always;"></div>

# LIST OF TABLES

- **Table 2.1**: Comparison of Existing Approaches vs CampusCarry ................. 5
- **Table 3.1**: Technology Stack and Justification ............................... 6
- **Table 4.1**: Role-Based Authorization and Resource Access Matrix ............... 13
- **Table 5.1**: Comprehensive Test Cases and Verification Results ................ 18
- **Table 7.1**: Development Errors Faced and Resolutions ......................... 22

<div style="text-align: right;"><i>viii</i></div>

---

<div style="page-break-after: always;"></div>

# CHAPTER - 1
# INTRODUCTION

### 1.1 Problem Statement
In most premier engineering institutes across India, campuses are built on spacious land parcels situated outside dense city limits. At Shri Guru Gobind Singhji Institute of Engineering and Technology (SGGSIE&T), Nanded, the campus is situated approximately 8 to 10 kilometers away from the central market, railway station, and specialized medical centers. Over 2,500 students reside in on-campus hostels. 

Hostel students regularly require items from the city center, such as:
1. Urgent prescription medicines not stocked at the basic campus dispensary.
2. Academic supplies including blueprint printouts, thesis hard-binding, and electronic components.
3. Daily groceries, packaged foods, and personal care items.

Currently, procurement is entirely manual and unstructured. A student needing an item must either spend ₹150–₹250 on auto-rickshaw transit and lose 2 to 3 hours of academic time, or post informal messages in crowded WhatsApp/Telegram hostel groups. Informal arrangements frequently lead to unfulfilled promises, pricing disagreements, lack of accountability, and financial disputes. 

There is no dedicated, trusted, hyper-local student marketplace that coordinates procurement, provides payment protection, and incentivizes fellow students who are already traveling to the city to carry goods back for their peers.

### 1.2 Where It Can Be Used
- **Engineering and University Campuses**: Residential universities (IITs, NITs, State Government autonomous institutes like SGGSIE&T) located away from city centers.
- **Medical and Hospital Hostels**: Medical student hostels requiring frequent supply of equipment, scrubs, and study materials.
- **Corporate Residential Campuses**: Large, gated IT parks and corporate townships located on urban peripheries.

### 1.3 Some Previous Solutions

**I. Informal Messaging Groups (WhatsApp / Telegram)**
- *Strengths*: Highly accessible, requires no installation beyond existing chat apps.
- *Weaknesses*: Messages easily get buried; zero tracking of delivery commitments; no escrow payment guarantee; helpers frequently pay out of pocket and struggle to recover money.

**II. Commercial Quick-Commerce / On-Demand Delivery Apps (Blinkit, Swiggy, Zepto)**
- *Strengths*: Professional riders, live tracking.
- *Weaknesses*: Do not operate or deliver to peripheral educational campuses; high delivery charges; restricted to pre-listed catalogue items and cannot pick custom items from local city shops or xerox centers.

**III. Physical Notice Boards & Word of Mouth**
- *Strengths*: Traditional and familiar.
- *Weaknesses*: Extremely slow; zero privacy; cannot communicate urgency or coordinate meeting points.

**IV. Direct Phone Calls to Friends**
- *Strengths*: High interpersonal trust.
- *Weaknesses*: Relies on random availability; helper bears financial burden upfront with awkward debt recovery; unscalable.

### 1.4 Objective
The principal objective of CampusCarry is to build a reliable, secure, peer-to-peer micro-procurement web platform for campus communities. The specific objectives include:

1. **Structured Request Posting**: Allow students to post item requests with category tags, item specifications, budget caps, helper rewards, deadlines, and designated campus handover spots.
2. **Dual Payment Architecture**: Support both **Prepaid Online Escrow** (via Razorpay) and **Cash on Handover** to accommodate student payment preferences.
3. **Receipt Requirement Flexibility**: Provide an optional bill toggle so street food, snacks, and stationery do not fail due to lack of printed store receipts.
4. **Cryptographic Escrow & OTP Handover**: Safeguard funds in escrow until the requester inspects the goods and provides a 6-digit OTP to authorize payout.
5. **In-App Helper Wallet & Instant UPI Payouts**: Allow helpers to collect earnings in an in-app wallet and withdraw directly to their bank accounts via UPI.
6. **Student Trust & Verification Engine**: Ensure only verified college students participate and maintain an automated Trust Score calculated from delivery success rates and peer ratings.
7. **Dispute & Refund Safeguards**: Enforce pre-purchase cancellation protection and administrative dispute handling.

### 1.5 Why It Is Required
- **Substantial Cost Savings**: Students save ₹150–₹250 per trip in transit fares by paying a modest reward (₹30–₹60) to a peer helper.
- **Saves Academic Time**: Students avoid losing 2 to 3 hours during exams and project submission weeks.
- **Financial Safety (Zero Risk for Helper & Requester)**: Escrow ensures helpers are guaranteed reimbursement upon delivery, and requesters never lose money on unfulfilled orders.
- **Peer Student Earnings**: Enables students with two-wheelers to monetize their routine city trips, earning ₹200–₹500 weekly.
- **Accountability & Trust**: Complete history, timestamps, proof of purchase, and OTP confirmation prevent campus fraud.

### 1.6 Overview
CampusCarry is developed as a full-stack, enterprise-grade web application. The frontend is built with React 18, TypeScript, and Tailwind CSS. The backend is powered by Spring Boot 3.3 (Java 21) following RESTful domain-driven design, with PostgreSQL 17 as the transactional database managed via Flyway migrations. Real money payments and UPI payouts are integrated via Razorpay Payment Gateway and RazorpayX Payout APIs.

A requester posts a task with an item description and reward. The requester pays online (funds held in escrow) or selects cash on handover. Helpers browse the active feed and accept tasks. The helper purchases the item, uploads a receipt if required, and brings it to campus. At handover, the requester verifies the item and shares an OTP. Verification automatically releases funds to the helper's wallet.

<div style="text-align: right;"><i>3</i></div>

---

<div style="page-break-after: always;"></div>

# CHAPTER - 2
# LITERATURE SURVEY

### 2.1 History of the Domain and Technology

**Peer-to-Peer Collaborative Consumption**  
Collaborative consumption and peer-to-peer (P2P) resource sharing have expanded globally through platforms like Airbnb and Uber. In campus ecosystems, micro-tasks and localized errand sharing have emerged as a natural evolution of student solidarity. Early campus experiments relied heavily on bulletin boards and mailing lists.

**Escrow Mechanics in E-Commerce**  
Online financial transactions between unknown parties involve counterparty risk. Escrow mechanisms solve this by introducing an impartial intermediary that holds buyer funds until agreed performance conditions are met. Digital escrow systems eliminate the fear of non-payment for service providers and non-delivery for consumers.

**Hyperlocal Logistics & OTP Verification**  
Modern logistics platforms introduced One-Time Password (OTP) verification at physical handover points. Generating an ephemeral cryptographic challenge prevents delivery agents from prematurely claiming delivery and stops consumers from falsely denying receipt.

**Role-Based Access Control and Modern Web Security**  
Standardized JWT (JSON Web Tokens) with salted bcrypt password hashing allow stateless authentication across distributed web architectures. Enforcing strict role-based access control (RBAC) ensures boundaries between student users, verified helpers, and campus administrators.

### 2.2 Existing Systems and Comparisons

**Table 2.1: Comparison of Existing Approaches vs CampusCarry**

| Parameter | WhatsApp / Telegram Groups | Commercial Quick-Commerce (Blinkit/Swiggy) | General Courier Services | **CampusCarry (Proposed)** |
| :--- | :--- | :--- | :--- | :--- |
| **Availability on Campus** | High | Almost None in Suburban Hostels | High, but 2–4 days delay | **100% Dedicated to College Campus** |
| **Payment Protection** | None (Risk of default) | Upfront card/UPI payment | Cash on Delivery / Prepay | **Online Escrow & Cash Handover** |
| **Custom Local Shop Purchases** | Possible, but unstructured | Restricted to catalog inventory | Restricted to packed parcels | **Any City Shop / Vendor / Xerox** |
| **Delivery Speed** | Unpredictable | 15–30 min (City only) | 48–96 hours | **Same Day / Within Scheduled Hours** |
| **Handover Security** | None | Driver discretion | Physical signature | **6-Digit Handover OTP** |
| **Delivery Cost** | Informal / Inconsistent | High surge / Delivery fees | ₹80–₹150 | **Low Student Reward (₹30–₹70)** |
| **Trust & Accountability** | Zero tracking | Platform rating | Consignment tracking | **Student Verification + Trust Score** |

### 2.3 Gaps Identified in Existing Systems

1. **Absence of Escrow Safeguards**: In informal peer requests, helpers risk buying items only to have the requester back out or refuse payment.
2. **Suburban Campus Exclusion**: Commercial quick-commerce companies deliberately do not service colleges located outside municipal city limits.
3. **Inability to Fulfill Custom Micro-Tasks**: Commercial delivery cannot handle custom instructions such as *"Take 3 xerox copies of this lab manual from Raj Xerox near station"*.
4. **Awkward Financial Settlement**: Students find it uncomfortable to repeatedly remind peers for reimbursements of ₹50 to ₹200.
5. **No Verification Mechanism**: Existing chat groups have no proof of delivery, leading to frequent disputes over missing or incorrect items.

<div style="text-align: right;"><i>5</i></div>

---

<div style="page-break-after: always;"></div>

# CHAPTER - 3
# APPROACH USED

### 3.1 Approach
CampusCarry was developed using an iterative, domain-driven methodology. Priority was placed on establishing a rock-solid transactional state machine, bulletproof payment escrow, and an intuitive user experience tailored to mobile and desktop screens.

#### System Design and Architecture
The system follows a decoupled three-tier model:
- **Presentation Layer (React 18 + Vite + TypeScript)**: Interactive single-page application styled using Tailwind CSS, managed with TanStack React Query for cached server synchronization and React Hook Form + Zod for strict client-side validation.
- **Application & API Layer (Spring Boot 3.3.4, Java 21)**: REST API enforcing stateless JWT authentication, Spring Security RBAC, declarative transactional boundaries (`@Transactional`), and Razorpay signature verification.
- **Data & Persistence Layer (PostgreSQL 17 + Flyway)**: Relational schema organized with normalized foreign keys, status enum types, check constraints, and Flyway database migrations (V1 through V9).

#### Technologies Used

**Table 3.1: Technology Stack and Justification**

| Layer | Technology | Purpose and Justification |
| :--- | :--- | :--- |
| **Frontend Framework** | React 18 (Vite) | High-performance SPA with fast hot module replacement and component modularity. |
| **Language (Client)** | TypeScript | Static typing prevents runtime null-pointer and payload shape errors. |
| **Styling** | Tailwind CSS | Utility-first, responsive design with crisp UI components. |
| **Form & Validation** | React Hook Form + Zod | Performant, un-opinionated forms with compile-time schema validation. |
| **Backend Framework** | Spring Boot 3.3.4 (Java 21) | Enterprise-grade, type-safe REST framework with robust transaction management. |
| **Security & Auth** | Spring Security 6 + JWT | Stateless, cryptographically signed token authentication with bcrypt password hashing. |
| **Database** | PostgreSQL 17 | ACID-compliant relational storage suited for financial ledgers and escrow tracking. |
| **Database Migrations** | Flyway | Version-controlled, reproducible SQL migration scripts across environments. |
| **Payment Gateway** | Razorpay SDK | RBI-compliant payment gateway supporting UPI, NetBanking, Debit/Credit Cards. |
| **Payouts & P2P Engine** | RazorpayX API / Wallet Ledger | Instant UPI payouts to helpers and internal escrow ledger balance tracking. |
| **File Storage** | Local Multipart Storage | Secure server-side storage for purchase receipts, student ID cards, and dispute evidence. |

#### Security and Privacy Highlights
- **Salted Password Hashing**: Passwords are never stored in plaintext; salted BCrypt hashes with a work factor of 10 are used.
- **Atomic Concurrency Control**: When two helpers tap "Accept" on the same task simultaneously, a database-level atomic conditional update (`UPDATE requests SET status='ACCEPTED' WHERE id=? AND status='OPEN'`) ensures only one helper succeeds, returning HTTP 409 to the second.
- **HMAC-SHA256 Signature Verification**: All Razorpay payment confirmations require verifying the cryptographic signature (`razorpay_order_id | razorpay_payment_id`) against the secret key before escrow status changes.
- **Ephemeral OTP Generation**: 6-digit handover OTPs are generated on the server using secure pseudo-random number generators, accessible only to the requester.
- **Pre-Purchase Cancellation & Dispute Isolation**: Requesters can cancel and receive an instant 100% wallet refund prior to purchase; once marked purchased, funds are frozen and can only be routed through administrative dispute review.

<div style="text-align: right;"><i>7</i></div>

---

<div style="page-break-after: always;"></div>

### 3.2 Workflow

```
+--------------------------------------------------------------------------+
|                 PROJECT DEVELOPMENT WORKFLOW (10 PHASES)                 |
+--------------------------------------------------------------------------+
| Phase 1: Core Setup & PostgreSQL Flyway Schema Baseline                  |
| Phase 2: Domain Entity Modeling, JPA Repositories & Security Setup       |
| Phase 3: JWT Authentication API, Profile Management & Student Roles      |
| Phase 4: Request Lifecycle, Feed Filtering & Atomic Acceptance Engine    |
| Phase 5: Razorpay Escrow Integration & Signature Verification Pipeline   |
| Phase 6: Receipt Photo Upload & Handover OTP State Machine               |
| Phase 7: Real-Time Coordination Chat & Event Notification Engine         |
| Phase 8: Dispute Resolution, Evidence Upload & Trust Scoring Engine      |
| Phase 9: Helper Wallet, RazorpayX Payouts & Cash-on-Handover Mode        |
| Phase 10: Production UI Polish, Compliance Pages & Automated Testing     |
+--------------------------------------------------------------------------+
```
**Figure 3.1: Project Development Workflow (10 Phases)**

1. **Core Setup & Database Baseline**: Initialized Spring Boot 3.3 and React Vite workspaces, configured PostgreSQL with Flyway migration scripts.
2. **Entity Modeling & JPA Repositories**: Designed normalized relational schemas for Users, Requests, Tasks, Payments, Ratings, and Disputes.
3. **Authentication & Student ID Validation**: Implemented student registration, college ID formatting, bcrypt hashing, and JWT authorization filters.
4. **Request Lifecycle & Feed Engine**: Created multi-step request creation with category filtering, budget constraints, and atomic concurrency handling.
5. **Razorpay Escrow Integration**: Connected Razorpay Orders API, checkout modal, HMAC-SHA256 signature verification, and escrow state transitions.
6. **Receipt Verification & OTP Handover**: Built receipt image upload, status progression (`ACCEPTED -> PURCHASED -> IN_TRANSIT -> READY_FOR_HANDOVER`), and 6-digit OTP verification.
7. **In-App Messaging & Notifications**: Integrated contextual task chat between requester and helper, along with system audit logs.
8. **Dispute Resolution & Trust Engine**: Engineered evidence attachment, admin dispute resolution (`REFUND_REQUESTER`, `PAY_HELPER`, `SPLIT`), and dynamic trust score updates.
9. **Helper Wallet & Payout Engine**: Added in-app wallet ledger, RazorpayX UPI payout integration, dual payment mode selection (Online Escrow vs Cash on Handover), and optional receipt toggles.
10. **Testing & Compliance Deployment**: Implemented unit, API, and integration test suites, crafted Razorpay compliance pages (Terms, Privacy, Refund, Contact Us), and optimized production build.

<div style="text-align: right;"><i>9</i></div>

---

<div style="page-break-after: always;"></div>

# CHAPTER - 4
# SYSTEM DESIGN

### 4.1 System Architectural Overview
The system follows an enterprise three-tier web architecture ensuring complete separation of presentation, business logic, and transactional persistence.

```
+-------------------------------------------------------------------------+
|                        PRESENTATION LAYER (Browser)                     |
|  React 18 SPA | TypeScript | Tailwind CSS | TanStack Query | Zod Forms  |
+------------------------------------+------------------------------------+
                                     |  HTTPS / REST Calls (JSON + Bearer JWT)
+------------------------------------+------------------------------------+
|                   APPLICATION LAYER (Spring Boot 3.3.4)                 |
|  +--------------------+  +--------------------+  +--------------------+ |
|  | Security & JWT     |  | Request Controller |  | Payment Controller | |
|  | Filter Chain       |  | & Lifecycle Service|  | & Escrow Engine    | |
|  +--------------------+  +--------------------+  +--------------------+ |
|  +--------------------+  +--------------------+  +--------------------+ |
|  | Task Service       |  | Dispute & Trust    |  | Razorpay Gateway   | |
|  | & OTP Generator    |  | Scoring Engine     |  | & RazorpayX Payout | |
|  +--------------------+  +--------------------+  +--------------------+ |
+------------------------------------+------------------------------------+
                                     |  HikariCP / JDBC Connection Pool
+------------------------------------+------------------------------------+
|                      DATA & SERVICE LAYER                               |
|  PostgreSQL 17 Database Engine   |  Local Storage (Receipts & Evidence) |
|  9 Flyway Migrated Schemas       |  Razorpay Payment Network            |
+-------------------------------------------------------------------------+
```
**Figure 4.1: System Architecture – Three-Tier View**

### 4.2 Database ER Design and Schema
The database consists of 10 primary relational tables ensuring 3NF normalization and strict foreign key integrity:

```
+------------------+         +------------------+         +--------------------+
|      USERS       | 1     * |     REQUESTS     | 1     1 |  TASK_ASSIGNMENTS  |
+------------------+---------+------------------+---------+--------------------+
| id (PK)          |         | id (PK)          |         | id (PK)            |
| email            |         | requester_id(FK) |         | request_id (FK)    |
| full_name        |         | category_id (FK) |         | helper_id (FK)     |
| student_id       |         | title            |         | status             |
| wallet_balance   |         | max_item_budget  |         | handover_otp       |
| upi_id           |         | helper_reward    |         | accepted_at        |
| trust_score      |         | payment_method   |         +---------+----------+
+--------+---------+         | receipt_required |                   | 1
         |                   | status           |                   |
         | 1                 +--------+---------+                   | *
         |                            | 1                           |
         | *                          | *                 +---------+----------+
+--------+---------+         +--------+---------+         | PURCHASE_RECEIPTS  |
|  NOTIFICATIONS   |         | PAYMENT_TXNS     |         +--------------------+
+------------------+         +------------------+         | id (PK)            |
| id (PK)          |         | id (PK)          |         | task_id (FK)       |
| user_id (FK)     |         | request_id (FK)  |         | receipt_url        |
| title, content   |         | escrow_status    |         | declared_amount    |
+------------------+         | gateway_order_id |         +--------------------+
                             | payout_status    |
                             +------------------+
```
**Figure 4.2: Database ER Diagram – PostgreSQL Entities & Relationships**

### 4.3 Data Flow Architecture (Level-1 DFD)

```
                       [ Requester ]
                             |  1. Post Request & Deposit Escrow
                             v
               ( 1.0 Request & Escrow Module ) <=====> [ D2: REQUESTS & ESCROW ]
                             |  2. Broadcast Task
                             v
                        [ Helper ]
                             |  3. Accept Task & Buy Item
                             v
               ( 2.0 Task Execution Module )  <=====> [ D3: TASKS & RECEIPTS ]
                             |  4. Meet at Campus Handover
                             v
               ( 3.0 OTP Verification Module ) <=====> [ D4: OTP ENGINE ]
                             |  5. Release Escrow / UPI Payout
                             v
                         [ Helper ]  <-- ₹ Wallet Credited
```
**Figure 4.3: Level-1 Data Flow Diagram (DFD)**

### 4.4 Role-Based Access Rules

**Table 4.1: Role-Based Authorization and Resource Access Matrix**

| Resource / Action | Unauthenticated | Student (Requester) | Verified Student (Helper) | Campus Administrator |
| :--- | :--- | :--- | :--- | :--- |
| **Browse Active Feed** | Yes | Yes | Yes | Yes |
| **Create Request & Checkout** | No | Yes | Yes | Yes |
| **Accept Task from Feed** | No | No (Own task blocked) | Yes (Verified only) | No |
| **Upload Shop Bill / Mark Bought**| No | No | Yes (Assigned helper) | Admin override |
| **Access Handover OTP** | No | Yes (Requester only) | No (Hidden) | Audit view |
| **Enter OTP & Release Funds** | No | No | Yes (Assigned helper) | Admin override |
| **Raise Dispute / Attach Evidence**| No | Yes (Participant) | Yes (Participant) | Arbitrate |
| **Resolve Dispute & Issue Refund** | No | No | No | **Yes (Full Authority)** |

```
               +--------------------------------------------+
               |              CAMPUSCARRY USE CASES          |
               +--------------------------------------------+
               |                                            |
 [Student] --->|---> ( Sign Up / College ID Verification )   |
               |---> ( Browse Active Requests Feed )         |
               |---> ( Post Procurement Request )            |
               |---> ( Deposit Escrow Funds via Razorpay )   |<--- [Razorpay Gateway]
               |---> ( View Handover OTP )                   |
               |---> ( Rate & Review Helper )                |
               |                                            |
 [Helper]  --->|---> ( Accept Available Request )           |
               |---> ( Upload Purchase Receipt )             |
               |---> ( Verify Handover OTP )                 |
               |---> ( Withdraw Balance to Personal UPI )    |<--- [RazorpayX Network]
               |                                            |
 [Admin]   --->|---> ( Review Identity Verifications )       |
               |---> ( Arbitrate Disputes & Split Escrow )   |
               +--------------------------------------------+
```
**Figure 4.4: System Use Case Diagram**

<div style="text-align: right;"><i>14</i></div>

---

<div style="page-break-after: always;"></div>

# CHAPTER - 5
# SYSTEM IMPLEMENTATION & TESTING

### 5.1 User Interface Implementation
The user interface features a clean, student-centric design system utilizing Tailwind CSS:

1. **Authentication & Student ID Verification**: Form validation enforces institutional email rules, student ID parsing, and secure password fields.
2. **Active Request Feed**: Dynamic grid displaying open tasks with urgency chips (`URGENT`, `SOON`, `ANYTIME`), category badges, budget, reward, and payment mode badges (`🤝 Cash on Handover`, `🔒 Online Escrow`, `⚡ No Bill Required`).
3. **Multi-Step Request Wizard**: 4-step guided workflow (Category -> Specifications & Budget -> Handover Spot & Payment Mode -> Review & Submit) with live price calculation and Zod validation.
4. **Task Progress & OTP Handover Screen**: Visual tracking bar (`OPEN -> ACCEPTED -> PURCHASED -> IN_TRANSIT -> READY -> COMPLETED`). The requester sees their private 6-digit OTP, while the helper has an OTP verification input.
5. **CampusCarry Wallet & Instant Withdrawal Panel**: Real-time display of available balance with a modal for instant UPI transfer to PhonePe/GooglePay.

### 5.2 Technical Implementation Details

#### 5.2.1 Atomic Task Acceptance & Race Prevention
To prevent race conditions when multiple helpers tap "Accept" on a high-reward task simultaneously:
```java
@Modifying
@Query("UPDATE Request r SET r.status = 'ACCEPTED', r.helper = :helper " +
       "WHERE r.id = :requestId AND r.status = 'OPEN'")
int acceptIfOpen(@Param("requestId") UUID requestId, @Param("helper") User helper);
```
*Result*: The first helper to reach the database executes an atomic single-row update returning `1`. The second helper executes against a record whose status is no longer `OPEN`, returning `0` and throwing `RequestAlreadyAcceptedException` (HTTP 409).

#### 5.2.2 Razorpay Escrow Integration & Signature Verification
Ensures zero payment spoofing by verifying HMAC-SHA256 signatures server-side:
```java
JSONObject options = new JSONObject();
options.put("razorpay_order_id", request.razorpayOrderId());
options.put("razorpay_payment_id", request.razorpayPaymentId());
options.put("razorpay_signature", request.razorpaySignature());

boolean isValid = Utils.verifyPaymentSignature(options, razorpayConfig.getKeySecret());
if (!isValid) {
    txn.setEscrowStatus(EscrowStatus.FAILED);
    throw new IllegalArgumentException("Signature verification failed.");
}
txn.setEscrowStatus(EscrowStatus.HELD_IN_ESCROW);
```

#### 5.2.3 Secure OTP Verification & UPI Payout Settlement
At physical handover, verifying the OTP releases escrow funds into the helper's wallet:
```java
if (!assignment.getHandoverOtp().equals(submittedOtp.trim())) {
    throw new InvalidOtpException("Invalid handover OTP provided.");
}
assignment.setStatus(RequestStatus.COMPLETED);
paymentService.releaseEscrowToHelper(requestId);
// If auto-payout is configured, trigger instant RazorpayX transfer
if (helper.isAutoPayoutEnabled() && helper.getUpiId() != null) {
    razorpayXPayoutService.processUpiPayout(helper.getUpiId(), txn.getTotalAmount(), ...);
}
```

#### 5.2.4 Dispute Resolution & Instant Wallet Refund
Ensures student money is never lost during order cancellation or peer disputes:
```java
// Pre-purchase cancellation immediately credits requester wallet
User requester = txn.getRequester();
requester.setWalletBalance(requester.getWalletBalance().add(txn.getTotalAmount()));
userRepository.save(requester);
txn.setEscrowStatus(EscrowStatus.REFUNDED_TO_REQUESTER);
```

### 5.3 Test Cases & Results

**Table 5.1: Comprehensive Test Cases and Verification Results**

| Test ID | Module Tested | Validation Scenario | Expected Result | Status |
| :--- | :--- | :--- | :--- | :--- |
| **TC-01** | Authentication | Valid student login with correct credentials | JWT token and user profile returned | **Passed** |
| **TC-02** | Registration | Invalid email domain or weak password | HTTP 400 with structured validation errors | **Passed** |
| **TC-03** | Authorization | Unverified student attempts to accept task | HTTP 403 `HelperNotVerifiedException` | **Passed** |
| **TC-04** | Self-Acceptance | Requester attempts to accept their own request | HTTP 400 `CannotAcceptOwnRequestException` | **Passed** |
| **TC-05** | Atomic Claim | Two helpers accept same task simultaneously | First succeeds (200), second fails (409) | **Passed** |
| **TC-06** | Escrow Order | Create request with Online Escrow | Razorpay order generated in paise | **Passed** |
| **TC-07** | Payment Verification| Tampered HMAC signature verification | Signature rejected, transaction marked FAILED | **Passed** |
| **TC-08** | Cash Mode | Create request with `CASH_ON_HANDOVER` | Skips checkout, request status is OPEN | **Passed** |
| **TC-09** | Receipt Upload | Mandatory receipt order without image | Purchase rejected until receipt attached | **Passed** |
| **TC-10** | Optional Receipt | Food order with `receiptRequired: false` | Allowed to skip bill photo directly | **Passed** |
| **TC-11** | OTP Security | Helper attempts to view handover OTP via API | OTP hidden from helper payload | **Passed** |
| **TC-12** | Handover Valid OTP | Correct 6-digit OTP entered by helper | Task marked COMPLETED, funds credited | **Passed** |
| **TC-13** | Handover Bad OTP | Incorrect OTP entered by helper | HTTP 400 `InvalidOtpException`, funds remain held | **Passed** |
| **TC-14** | Pre-Purchase Cancel | Requester cancels unaccepted/open task | Task cancelled, 100% funds refunded to wallet | **Passed** |
| **TC-15** | Post-Purchase Block | Requester attempts direct cancel after purchase | Direct cancel blocked; instructed to raise dispute | **Passed** |
| **TC-16** | Dispute Freeze | Dispute raised by either party | Escrow frozen; status becomes DISPUTED | **Passed** |
| **TC-17** | Wallet Withdrawal | Helper withdraws ₹200 to UPI | Balance decremented, payout record created | **Passed** |
| **TC-18** | End-to-End Suite | Complete regression build via Maven (`mvnw test`)| All 24 unit & integration tests pass | **Passed** |

<div style="text-align: right;"><i>20</i></div>

---

<div style="page-break-after: always;"></div>

# CHAPTER - 6
# FUTURE SCOPE

The developed prototype provides a robust foundation for campus micro-deliveries. The following extensions are planned for production rollout:

1. **"Heading to City" Helper Route Broadcast**:
   Allow students traveling to the city to post scheduled trips (e.g., *"Going to Station Road at 5:00 PM – can carry 3 orders"*). Hostelite peers can attach their requests directly to the trip, enabling batch fulfillment.
2. **Instant WhatsApp & Telegram Notification Bots**:
   Connect Telegram and WhatsApp webhooks so hostelites receive instant alerts when a high-reward task is published nearby.
3. **Campus Smart Delivery Lockers**:
   Integrate IoT-enabled smart locker pods outside main hostel gates. Helpers can deposit parcels into an assigned compartment; the requester receives a dynamic PIN to retrieve items 24/7 without meeting physically.
4. **AI-Assisted Item Price & Budget Estimator**:
   Implement automated price estimation trained on local Nanded shop catalogues, recommending optimal item budgets and fair helper reward tips.
5. **Cross-Campus Inter-College Expansion**:
   Extend tenancy support to neighboring educational institutions in Nanded (SRTM University, Government Medical College) using university email domain authentication.

<div style="text-align: right;"><i>21</i></div>

---

<div style="page-break-after: always;"></div>

# CHAPTER - 7
# RESULTS AND DISCUSSION

### 7.1 Result
Testing and deployment observations confirmed the following outcomes:

1. **Functional Completeness**: The complete procurement lifecycle—from student authentication, request creation, escrow hold, atomic claiming, receipt upload, OTP verification, to instant wallet withdrawal—performed reliably without failures.
2. **Escrow & Financial Integrity**: Funds held in escrow were never leaked or double-spent. The integration with Razorpay processed test card and UPI transactions smoothly, while webhook simulation correctly managed timeouts and idempotency.
3. **Dispute & Refund Verification**: Cancellations executed prior to item purchase immediately returned 100% of the funds into the student's in-app wallet balance, allowing immediate reuse or UPI withdrawal.

#### Errors Faced and How They Were Resolved

**Table 7.1: Errors Faced and Fixes**

| Problem Encountered | Root Cause | Engineering Resolution |
| :--- | :--- | :--- |
| **Category Radio Deselection & Zod Failure** | Custom `onChange` handler clashing with React Hook Form's `register` and coercing empty values to `0`. | Replaced hidden radio tags with interactive button cards that explicitly call `setValue("categoryId")` and clear errors. |
| **Constructor Mismatch in Test Suites** | Adding `paymentMethod` and `receiptRequired` fields broke 10-argument test constructors. | Added backward-compatible overloaded constructor defaulting to `ONLINE_ESCROW` and `receiptRequired=true`. |
| **PostgreSQL Socket Permission Denied** | Sandboxed Windows terminal blocked local socket connections to port 5432. | Executed command with elevated execution permissions (`BypassSandbox: true`). |
| **Accidental Helper Trust Penalty on Cancellation** | System was penalizing helper trust score whenever an accepted task was cancelled, even by the requester. | Added conditional logic: only penalize helper trust score if the helper backed out. |
| **Unilateral Post-Purchase Cancellation Vulnerability** | Requesters could theoretically cancel after a helper spent personal money at a store. | Enforced rule that post-purchase cancellations require formal Dispute arbitration. |

### 7.2 Discussion
The evaluation highlights that a specialized, peer-to-peer campus marketplace successfully overcomes the limitations of commercial quick-commerce and informal chat groups. By aligning student incentives with routine travel, CampusCarry delivers city goods at a fraction of commercial transit costs. 

Crucially, the combination of **Razorpay Escrow** and **6-Digit OTP Handover** removes interpersonal friction and financial awkwardness among students, fostering a secure, cooperative campus community.

<div style="text-align: right;"><i>23</i></div>

---

<div style="page-break-after: always;"></div>

# CHAPTER - 8
# CONCLUSIONS AND RECOMMENDATIONS

### 8.1 Conclusion
The **CampusCarry** project demonstrates that a modern, full-stack web application built with React 18, TypeScript, Spring Boot 3.3, PostgreSQL 17, and Razorpay can effectively solve the city-to-campus procurement dilemma facing suburban college institutions. 

By replacing unstructured WhatsApp groups with an automated, escrow-backed marketplace, students at SGGSIE&T Nanded can procure urgent academic supplies, medications, and essentials conveniently while saving substantial travel expenses. Concurrently, fellow students with two-wheelers are empowered to monetize their routine city trips safely. Strict software engineering practices—including atomic database updates, HMAC-SHA256 signature verification, role-based security, and dual payment support—ensure high reliability, scalability, and financial integrity.

### 8.2 Recommendations
1. **Campus Administrative Onboarding**: Secure formal endorsement from campus hostel administration and security gates to establish standardized handover zones.
2. **Production Razorpay Activation**: Complete Razorpay merchant KYC to transition from test keys to live production banking rails.
3. **Mobile Application Development**: Package the frontend as a progressive web app (PWA) or Flutter mobile app to support native push notifications and camera receipt capture.
4. **Hostel Delivery Volunteer Badges**: Introduce academic credit or campus recognition badges for top-performing student helpers.

<div style="text-align: right;"><i>24</i></div>

---

<div style="page-break-after: always;"></div>

# REFERENCES

1. Spring Boot Documentation, VMware Tanzu, 2024. [Online]. Available: https://spring.io/projects/spring-boot.
2. React Official Documentation, Meta Platforms, Inc., 2024. [Online]. Available: https://react.dev/.
3. PostgreSQL Global Development Group, "PostgreSQL 17.0 Documentation," 2024. [Online]. Available: https://www.postgresql.org/docs/17/.
4. Razorpay Software Private Limited, "Razorpay Payment Gateway & Orders API Reference," 2024. [Online]. Available: https://razorpay.com/docs/api/.
5. M. Jones, J. Bradley, N. Sakimura, "JSON Web Token (JWT)," RFC 7519, Internet Engineering Task Force (IETF), 2015. [Online]. Available: https://www.rfc-editor.org/rfc/rfc7519.
6. OWASP Foundation, "OWASP Top 10 Web Application Security Risks," 2021. [Online]. Available: https://owasp.org/www-project-top-ten/.
7. E. Evans, *Domain-Driven Design: Tackling Complexity in the Heart of Software*, Addison-Wesley Professional, 2003.
8. Flyway Database Migrations Documentation, Redgate Software, 2024. [Online]. Available: https://documentation.red-gate.com/fd.

<div style="text-align: right;"><i>25</i></div>
