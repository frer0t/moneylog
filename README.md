# Money Log: Personal Finance Tracker

MoneyLog helps people record and manage their income and expenses. It is a Java RMI client–server application with a Swing client and a Hibernate + PostgreSQL server.

INSY 7312 Java Programming, final-term project. AUCA, Faculty of IT. Student ID `28348`.

| Folder | What it is |
|---|---|
| `MoneyLogServer28348/` | RMI server (port 5050) |
| `MoneyLogClient28348/` | Swing client |

## Prerequisites

- JDK 17+
- Maven 3.8+
- PostgreSQL 17
- A [CloudAMQP](https://www.cloudamqp.com) RabbitMQ instance and a [Resend](https://resend.com) API key

## Setup

Create the database:

```sql
CREATE ROLE moneylog LOGIN PASSWORD 'your_password';
CREATE DATABASE "28348_money_log_db" OWNER moneylog;
```

Create the server's `.env` from the template and fill in your values:

```bash
cd MoneyLogServer28348
cp .env.example .env
```

## Run

Server:

```bash
cd MoneyLogServer28348
mvn compile exec:java
```

Client:

```bash
cd MoneyLogClient28348
mvn compile exec:java
```

## Tech stack

Java 17 · Java RMI · Swing + FlatLaf · Hibernate 6 · PostgreSQL 17 · RabbitMQ · Resend · Maven
