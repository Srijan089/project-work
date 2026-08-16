# 🔗 Shortly — URL Shortener API with Click Analytics

Shortly is a high-performance URL shortening REST API with click tracking and analytics built with **Java 17**, **Spring Boot 3**, and **PostgreSQL**.

---

## 🏗️ Architecture & Tech Stack

- **Language:** Java 17
- **Framework:** Spring Boot 3.3.6 (Web, JDBC, Validation)
- **Database:** PostgreSQL (Neon Cloud)
- **Connection Pool:** HikariCP
- **Architecture:** Layered Architecture (`Controller` -> `Service` -> `Repository` -> `Database`)

---

## 📁 Project Structure

```
url-shortener/
├── src/
│   └── main/
│       ├── java/com/shortly/urlshortener/
│       │   ├── controller/      # REST API endpoints
│       │   ├── service/         # Business logic & algorithms
│       │   ├── repository/      # Spring JDBC database operations
│       │   ├── model/           # Domain entities (Url, Click)
│       │   ├── dto/             # Request/Response payloads
│       │   ├── exception/       # Custom exceptions & global handler
│       │   ├── util/            # Base62 encoding utilities
│       │   └── UrlShortenerApplication.java
│       └── resources/
│           ├── application.properties
│           └── schema.sql       # PostgreSQL DDL & indexes
├── .env.example
├── .gitignore
└── pom.xml
```

---

## 🗄️ Database Schema & Indexes

- **`urls` Table:** Stores original long URLs and unique Base62 short codes.
  - Indexed on `short_code` (B-Tree Unique) for $O(\log N)$ fast redirects.
  - Indexed on `expires_at` for active/expired URL queries.
- **`clicks` Table:** Records each redirect event (timestamp, referrer, user agent, IP).
  - Indexed on `url_id` for fast total click counts.
  - Composite Index on `(url_id, clicked_at)` for daily analytics aggregations.

---

## 🚀 Getting Started

### 1. Prerequisites
- Java 17+
- Maven 3.8+
- PostgreSQL database (or Neon account)

### 2. Configure Environment
Copy `.env.example` to `.env` and fill in your connection string:
```bash
cp .env.example .env
```

### 3. Run Locally
```bash
./mvnw spring-boot:run
```
Server starts on `http://localhost:8080`.
