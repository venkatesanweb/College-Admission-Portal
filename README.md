# College Admission Management System - Documentation

This document provides a comprehensive overview of how the College Admission Management System works, its core functionalities, the technologies used, the data structures employed, connection flows, database query optimizations, and reporting tools.

---

## 1. How the Project Works & Core Functionalities

The system is designed to streamline college admissions by connecting prospective students with colleges, college admins, and specific department admins.

### User Roles & Features:
*   **Super Admin**:
    *   Creates and manages Colleges.
    *   Generates a **Unique Application URL** (e.g., `/apply/c/college-slug`) for each college to enable direct, locked registration.
    *   Views system-wide statistics.
*   **College Admin**:
    *   Manages college information, courses, and fees.
    *   Creates and assigns **Department Admins** (`ROLE_ADMIN`) to specific departments.
    *   Uploads the college's prospectus PDF to train the **AI Admission Assistant**.
    *   Sends broadcasts (general announcements) to all students in the college.
    *   Exports course-wise admission reports in **CSV** or **PDF** formats.
*   **Department Admin** (Role `ROLE_ADMIN`):
    *   Manages courses, seat availability, and eligibility.
    *   Reviews, approves, or rejects applications for their specific department.
    *   Schedules and manages time slots for interviews or certificate verification.
    *   Engages in **two-way live chat** with students who applied to their department.
*   **Student**:
    *   Registers and logs in with email verified via **OTP**.
    *   Fills out a multi-step application form, enters academic marks, and uploads required documents (Aadhaar, TC, Marksheets).
    *   Books interview/counseling slots scheduled by department admins.
    *   Chats with **AI Admission Assistant** (which references the uploaded prospectus PDF context to answer fees, eligibility, and course questions).
    *   Receives live real-time notifications on application updates.
    *   Engages in live chat with **Department Admins** of their applied department, and reads broadcast/messages from **College Admins** (read-only mode).

---

## 2. Technologies Used

### Backend:
*   **Java 17**: Core programming language.
*   **Spring Boot 3**: Framework for building the REST API, security, and WebSocket configurations.
*   **Spring Security & JWT**: For authentication, role-based authorization, and securing REST endpoints.
*   **Spring Data JPA / Hibernate**: ORM for managing database operations.
*   **MySQL**: Relational database for persistent storage.
*   **WebSockets (STOMP + SockJS)**: For live chat messaging and instant notifications.
*   **iText PDF 5**: For generating PDF reports and extracting prospectus text.
*   **OpenCSV**: For generating and downloading CSV data sheets.
*   **Lombok**: To reduce boilerplate code (Getters, Setters, Builders).
*   **Maven**: Dependency management and build tool.

### Frontend:
*   **JavaScript (ES6+)** & **React 18**: Frontend UI library.
*   **Vite**: Fast development build tool and packager.
*   **Axios**: For making HTTP requests to the backend with intercepters to automatically append JWT authorization headers.
*   **StompJS & SockJS-client**: WebSocket clients for real-time bidirectional communication.
*   **React Router DOM**: Client-side routing and page navigation.
*   **React Toastify**: In-app pop-up notifications for user updates.

---

## 3. Data Structures Used in the Project

The system relies on various Java and Javascript data structures optimized for specific use cases:

### Java (Backend):
1.  **`ArrayList` / `List`**:
    *   **Usage**: Used throughout all services and controllers. E.g., listing applications in `ApplicationService.java`, returning chat conversations in `ChatService.java`, and loading document lists.
    *   **Why**: Offers $O(1)$ time complexity for random access and is the standard dynamic array implementation in Java, making it ideal for returning queries to the frontend.
2.  **`HashSet` / `Set`**:
    *   **Usage**: Used in `ChatService.getDepartmentContacts()` to gather unique chat contacts.
    *   **Why**: Enforces uniqueness in $O(1)$ average time. It prevents duplicate contact items in the chat sidebar when merging active chat partners with new matching admins.
3.  **`HashMap` / `LinkedHashMap`**:
    *   **Usage**: Used in `ReportService.java` for statistical calculations. E.g., `LinkedHashMap` is used in `getSummaryStats()` and `getCourseStatusBreakdown()`.
    *   **Why**: `LinkedHashMap` provides $O(1)$ lookup and insertion while preserving the insertion order, ensuring that stats (e.g., Total -> Submitted -> Accepted -> Rejected) always display in the correct sequence.
4.  **Spring Data `Page` / `Pageable`**:
    *   **Usage**: Used in pagination and sorting of application lists in `ApplicationService.java` and `AdminController.java`.
    *   **Why**: Improves memory consumption and API speed by packaging database results into smaller slices.

### JavaScript (Frontend):
1.  **Arrays (`[]`)**:
    *   **Usage**: Used in React state hooks (e.g., `contacts`, `messages`, `broadcasts`).
    *   **Why**: Essential for dynamically rendering lists using JavaScript's `.map()` function inside React components.
2.  **`useRef`**:
    *   **Usage**: Holds the WebSocket client instance (`stompClientRef`) and keeps track of the currently active contact (`selectedContactRef`) in callbacks.
    *   **Why**: Allows mutable references that persist across renders without triggering a re-render of the component, preventing UI stuttering during live messaging.

---

## 4. Connection Flow & Process Pipeline

Here is how the sections connect and talk to each other:

```
[Student/Admin React Frontend] 
      │ 
      │ (1) HTTP REST API / Axios Requests (with JWT header)
      ▼
[Spring Security Filter Chain]
      │ 
      │ (2) Validates Token & Sets Authentication context
      ▼
[Spring Controllers (REST API)] ───► [WebSocket Broker (STOMP/SockJS)] ───► (Real-Time Live Chat)
      │
      ├─► [Services (Business Logic)]
      │         │
      │         ▼
      │   [iText / OpenCSV] (Report Generation)
      │
      ▼
[Spring Data JPA Repositories]
      │
      ▼ (3) SQL Queries
[MySQL Database]
```

*   **Auth Flow**: Upon login, the backend issues a JWT token. The frontend stores it in `AuthContext` and appends it to all future outgoing requests using an Axios Interceptor.
*   **Application Flow**: The student submits form data. `StudentController` forwards it to `ApplicationService`, which persists it via `ApplicationRepository`. It then fires a notification to the student and emails the college.
*   **WebSocket Chat Flow**: Chat messages are sent to `/app/chat.send`. The STOMP broker handles incoming payloads, executes security checks via `ChatService`, saves them to the DB, and forwards them in real-time to `/topic/user/{receiverId}/messages`.

---

## 5. Database Query Optimization (Faster Fetching)

To handle thousands of student records and load data instantly, the system utilizes several DB optimizations:

1.  **Clustered Primary Indexes**: Primary keys (`id` columns) are automatically indexed as B-Trees by MySQL, ensuring that queries like `findById()` are resolved in $O(\log N)$ time.
2.  **Unique Indexes**: Critical lookup columns like `users.email` and `colleges.unique_slug` are defined with unique constraints, enabling near-instantaneous indexing and retrieval during login and URL mapping.
3.  **JPA Lazy Fetching (`FetchType.LAZY`)**: Relational mappings in entities like `Application.java` (`student`, `course`, `reviewedBy`) use lazy fetching. This prevents Hibernate from executing massive SQL `JOIN` operations unless the nested fields are explicitly requested by the service layer, saving network traffic.
4.  **Database Pagination (`LIMIT` & `OFFSET`)**: Page searches use Spring's `Pageable` parameters. Instead of pulling the entire table, the database queries only the requested page chunk (e.g., `LIMIT 10 OFFSET 30`), drastically reducing DB read overhead and payload sizes.
5.  **Dynamic Criteria Query Compilations**: The `ApplicationSpecification.java` builds database queries dynamically based on active filter fields. If a parameter is null, it is completely ignored, allowing MySQL to generate clean and optimized query execution plans.

---

## 6. Document Generation & Export Tools

The system uses dedicated tools to read and export documents:

1.  **PDF Report Exports (`iText PDF`)**:
    *   **Function**: In `ReportService.java`, `generatePdfReport()` creates formal PDF tables showing admission statistics and course status breakdowns.
    *   **Styling**: Structured tables, customized cell colors (e.g., Slate theme), and typography styles.
2.  **CSV Exports (`OpenCSV`)**:
    *   **Function**: In `ReportService.java`, `generateCsvReport()` uses `CSVWriter` to construct comma-separated data streams of admission performance indicators, which are lightweight and highly compatible with Microsoft Excel.
3.  **PDF Text Extraction (`iText PDF Parser`)**:
    *   **Function**: In `AiService.java`, the system decodes the uploaded prospectus PDF's base64 bytes and uses `PdfReader` and `PdfTextExtractor` to loop through all pages, extracting plain text.
    *   **AI Context**: The extracted text is then passed to the Google Generative AI API as context to dynamically answer student questions regarding that specific college.
