# Money Log: Personal Finance Tracker

Money Log helps people record and manage their income and expenses. It is a Java RMI client–server application with a Swing client and a Hibernate + PostgreSQL server.

| Folder | What it is |
|---|---|
| `MoneyLogServer28348/` | RMI server (port 5050) |
| `MoneyLogClient28348/` | Swing client |

## Prerequisites

- JDK 17+
- Maven 3.8+
- PostgreSQL 17
- A [CloudAMQP](https://www.cloudamqp.com) RabbitMQ instance
- A [Resend](https://resend.com) API key

## Setup

Create the database:

```sql
CREATE DATABASE "28348_money_log_db" OWNER moneylog;
```

Create the server's `.env` from the template and fill in your values:

```bash
cd MoneyLogServer28348
cp .env.example .env
```

## Run

Make sure PostgreSQL is running, then start the server and the client in two terminals.

**1. Server** (start it first and wait for `Money Log Server ready on localhost:5050`):

```bash
cd MoneyLogServer28348
mvn compile exec:java
```

**2. Client:**

```bash
cd MoneyLogClient28348
mvn compile exec:java
```

To connect to a server on another machine, pass its address:

```bash
mvn compile exec:java -Dmoneylog.host=192.168.1.10 -Dmoneylog.port=5050
```

The server must then set `RMI_HOST` in its `.env` to its own address.

**3. Sign in:**

1. Click **Create one** to register an account.
2. Sign in with your username and password.
3. Enter the 6-digit code sent to your email. If the email cannot be sent, the code is written to `MoneyLogServer28348/logs/otp.log`.

To make an account an administrator:

```sql
UPDATE public.user SET role = 'admin' WHERE username = 'your_username';
```

Stop either program with `Ctrl+C` or by closing the window.

## Tech stack

Java 17 · Java RMI · Swing + FlatLaf · Hibernate 6 · PostgreSQL 17 · RabbitMQ · Resend · Maven
