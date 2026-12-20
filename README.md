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
- A [Vercel AI Gateway](https://vercel.com/ai-gateway) API key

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

Set the assistant's key and model in `.env`. Create the key in Vercel under **AI Gateway > API Keys**.

```bash
AI_GATEWAY_API_KEY=vck_...
AI_MODEL=google/gemini-2.5-flash
```

`AI_MODEL` takes any `provider/model` id the gateway lists, so you can switch models without changing code. Free gateway credit only covers some models (for example Gemini 2.5 Flash and GPT-5 mini, not Claude) and allows about 5 requests a minute per model.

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
3. Enter the 6-digit code sent to your email. Every code is also written to `MoneyLogServer28348/logs/otp.log`.

To make an account an administrator:

```sql
UPDATE public.user SET role = 'admin' WHERE username = 'your_username';
```

Stop either program with `Ctrl+C` or by closing the window.

## Assistant

A round green button at the bottom right of every page opens the assistant. In the chat you can:

- Ask about your own data, for example "How much did I spend this month?" or "Which budgets am I over?"
- Add a transaction, for example "Add 3,500 moto to town from MoMo". The assistant shows it as a card, and nothing is saved until you click **Add**.

The server sends the model a summary of the signed-in user's data with every message: account balances, 12 months of totals, category totals, budgets and the last 60 days of transactions. The assistant can't edit or delete anything.

## Tech stack

Java 17 · Java RMI · Swing + FlatLaf · Hibernate 6 · PostgreSQL 17 · RabbitMQ · Resend · Vercel AI Gateway · Maven
