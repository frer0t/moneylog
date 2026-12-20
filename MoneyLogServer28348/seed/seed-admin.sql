-- Seeds the admin user mail+admin@frerot.dev with realistic RWF data (Sep 2026 to today).
-- Run against an empty database after the server has created the tables once:
--   psql -d 28348_money_log_db -v pw_hash="$(cat admin-hash.txt)" -f seed/seed-admin.sql
-- pw_hash is a bcrypt hash (cost 10). The script is idempotent for categories and refuses to
-- run twice for the same user.

\set ON_ERROR_STOP on
BEGIN;

SELECT setseed(0.28348);

-- Categories are shared by every user.
INSERT INTO category (name, type, icon) VALUES
    ('Salary',        'income',  'salary'),
    ('Freelance',     'income',  'income'),
    ('Gifts',         'income',  'gift'),
    ('Food',          'expense', 'food'),
    ('Transport',     'expense', 'transport'),
    ('Rent',          'expense', 'home'),
    ('Shopping',      'expense', 'shopping'),
    ('Utilities',     'expense', 'bills'),
    ('Health',        'expense', 'health'),
    ('Entertainment', 'expense', 'entertainment'),
    ('Education',     'expense', 'education')
ON CONFLICT (name) DO NOTHING;

INSERT INTO "user" (username, email, password, role, active, created_at)
VALUES ('frerot', 'mail+admin@frerot.dev', :'pw_hash', 'admin', true, TIMESTAMP '2026-09-01 08:00:00');

CREATE TEMP TABLE seed_ids ON COMMIT DROP AS
SELECT (SELECT id FROM "user" WHERE username = 'frerot') AS user_id;

INSERT INTO user_profile (user_id, full_name, currency, monthly_income, phone)
SELECT user_id, 'Frerot Admin', 'RWF', 650000, NULL FROM seed_ids;

-- Opening balances; transactions below are added on top.
INSERT INTO account (owner_id, name, type, balance)
SELECT user_id, a.name, a.type, a.opening FROM seed_ids,
    (VALUES ('Bank of Kigali', 'bank', 300000.00),
            ('MTN MoMo', 'mobile_money', 60000.00),
            ('Cash', 'cash', 25000.00)) AS a(name, type, opening);

-- Transaction plan: (date, description, category, account, type, amount, tags)
CREATE TEMP TABLE seed_tx (
    d date, description text, category text, account text, type text, amount numeric(15,2), tags text[]
) ON COMMIT DROP;

-- Monthly fixed items, Sep..Dec 2026
INSERT INTO seed_tx
SELECT m + 0,  'Monthly salary',        'Salary',    'Bank of Kigali', 'income',  650000, ARRAY['work']
FROM generate_series(DATE '2026-09-01', DATE '2026-12-01', INTERVAL '1 month') AS g(m0), LATERAL (SELECT m0::date AS m) x
UNION ALL
SELECT m + 1,  'House rent',            'Rent',      'Bank of Kigali', 'expense', 150000, ARRAY['home']
FROM generate_series(DATE '2026-09-01', DATE '2026-12-01', INTERVAL '1 month') AS g(m0), LATERAL (SELECT m0::date AS m) x
UNION ALL
SELECT m + 4,  'Internet subscription', 'Utilities', 'Bank of Kigali', 'expense', 30000,  ARRAY['home']
FROM generate_series(DATE '2026-09-01', DATE '2026-12-01', INTERVAL '1 month') AS g(m0), LATERAL (SELECT m0::date AS m) x
UNION ALL
SELECT m + 6,  'Electricity (Cash Power)', 'Utilities', 'MTN MoMo', 'expense', round((15000 + random() * 10000) / 100) * 100, ARRAY['home']
FROM generate_series(DATE '2026-09-01', DATE '2026-12-01', INTERVAL '1 month') AS g(m0), LATERAL (SELECT m0::date AS m) x
UNION ALL
SELECT m + 8,  'Water bill',            'Utilities', 'MTN MoMo',       'expense', 8000,   ARRAY['home']
FROM generate_series(DATE '2026-09-01', DATE '2026-12-01', INTERVAL '1 month') AS g(m0), LATERAL (SELECT m0::date AS m) x
UNION ALL
SELECT m + 10, 'Online course',         'Education', 'Bank of Kigali', 'expense', 20000,  ARRAY['learning']
FROM generate_series(DATE '2026-09-01', DATE '2026-12-01', INTERVAL '1 month') AS g(m0), LATERAL (SELECT m0::date AS m) x
UNION ALL
SELECT m + 12, 'Website project',       'Freelance', 'MTN MoMo',       'income',  round((90000 + random() * 60000) / 1000) * 1000, ARRAY['side']
FROM generate_series(DATE '2026-09-01', DATE '2026-12-01', INTERVAL '1 month') AS g(m0), LATERAL (SELECT m0::date AS m) x
UNION ALL
SELECT m + 24, 'Logo design',           'Freelance', 'MTN MoMo',       'income',  round((40000 + random() * 40000) / 1000) * 1000, ARRAY['side']
FROM generate_series(DATE '2026-09-01', DATE '2026-11-01', INTERVAL '1 month') AS g(m0), LATERAL (SELECT m0::date AS m) x
UNION ALL
SELECT m + 15, 'Pharmacy',              'Health',    'Cash',           'expense', round((8000 + random() * 25000) / 100) * 100, ARRAY[]::text[]
FROM generate_series(DATE '2026-09-01', DATE '2026-12-01', INTERVAL '1 month') AS g(m0), LATERAL (SELECT m0::date AS m) x
UNION ALL
SELECT m + 3,  'Cash from family',      'Gifts',     'Cash',           'income',  40000,  ARRAY['family']
FROM generate_series(DATE '2026-09-01', DATE '2026-12-01', INTERVAL '1 month') AS g(m0), LATERAL (SELECT m0::date AS m) x;

-- Weekly groceries (Saturdays)
INSERT INTO seed_tx
SELECT d::date, 'Groceries at Simba', 'Food', 'Bank of Kigali', 'expense',
       round((15000 + random() * 30000) / 100) * 100, ARRAY['weekend']
FROM generate_series(DATE '2026-09-05', DATE '2026-12-19', INTERVAL '7 days') AS d;

-- Weekday lunches (Mon, Wed, Fri)
INSERT INTO seed_tx
SELECT d::date, 'Lunch', 'Food', CASE WHEN random() < 0.8 THEN 'MTN MoMo' ELSE 'Cash' END, 'expense',
       round((2500 + random() * 4500) / 100) * 100, ARRAY[]::text[]
FROM generate_series(DATE '2026-09-01', DATE '2026-12-19', INTERVAL '1 day') AS d
WHERE extract(isodow FROM d) IN (1, 3, 5);

-- Moto rides (Tue, Thu)
INSERT INTO seed_tx
SELECT d::date, 'Moto to town', 'Transport', 'MTN MoMo', 'expense',
       round((2000 + random() * 4500) / 100) * 100, ARRAY[]::text[]
FROM generate_series(DATE '2026-09-01', DATE '2026-12-19', INTERVAL '1 day') AS d
WHERE extract(isodow FROM d) IN (2, 4);

-- Shopping and entertainment, twice a month
INSERT INTO seed_tx
SELECT m + off, 'Clothes', 'Shopping', 'Bank of Kigali', 'expense',
       round((15000 + random() * 45000) / 10) * 10, ARRAY[]::text[]
FROM generate_series(DATE '2026-09-01', DATE '2026-12-01', INTERVAL '1 month') AS g(m0),
     LATERAL (SELECT m0::date AS m) x, (VALUES (8), (21)) AS o(off)
UNION ALL
SELECT m + off, CASE WHEN off < 15 THEN 'Cinema night' ELSE 'Dinner with friends' END, 'Entertainment',
       'MTN MoMo', 'expense', round((6000 + random() * 20000) / 100) * 100, ARRAY['friends']
FROM generate_series(DATE '2026-09-01', DATE '2026-12-01', INTERVAL '1 month') AS g(m0),
     LATERAL (SELECT m0::date AS m) x, (VALUES (13), (26)) AS o(off);

-- Nothing in the future
DELETE FROM seed_tx WHERE d > DATE '2026-12-19';

-- Insert transactions and remember which plan row each one came from (for tags).
CREATE TEMP TABLE seed_tx_ids ON COMMIT DROP AS
WITH numbered AS (SELECT row_number() OVER (ORDER BY d, description) AS n, * FROM seed_tx),
inserted AS (
    INSERT INTO transaction (amount, date, description, type, account_id, category_id)
    SELECT n.amount, n.d, n.description, n.type, a.id, c.id
    FROM numbered n
    JOIN seed_ids s ON true
    JOIN account a ON a.owner_id = s.user_id AND a.name = n.account
    JOIN category c ON c.name = n.category
    ORDER BY n.n
    RETURNING id, date, description, amount
)
SELECT i.id, n.tags
FROM inserted i
JOIN numbered n ON n.d = i.date AND n.description = i.description AND n.amount = i.amount;

INSERT INTO tag (name)
SELECT DISTINCT unnest(tags) FROM seed_tx
ON CONFLICT (name) DO NOTHING;

INSERT INTO transaction_tag (transaction_id, tag_id)
SELECT DISTINCT t.id, tag.id
FROM seed_tx_ids t, unnest(t.tags) AS tn(name)
JOIN tag ON tag.name = tn.name;

-- Apply transactions to account balances.
UPDATE account a
SET balance = a.balance + coalesce((
    SELECT sum(CASE WHEN t.type = 'income' THEN t.amount ELSE -t.amount END)
    FROM transaction t WHERE t.account_id = a.id), 0)
FROM seed_ids s
WHERE a.owner_id = s.user_id;

-- Budgets for Oct..Dec 2026. Entertainment and Shopping are tight on purpose so some show as near or over the limit.
INSERT INTO budget (user_id, category_id, month, year, limit_amount)
SELECT s.user_id, c.id, m.month, 2026, b.limit_amount
FROM seed_ids s,
     (VALUES (10), (11), (12)) AS m(month),
     (VALUES ('Food', 200000.00), ('Transport', 45000.00), ('Shopping', 70000.00),
             ('Entertainment', 30000.00), ('Utilities', 70000.00)) AS b(category, limit_amount)
JOIN category c ON c.name = b.category;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM account a JOIN "user" u ON u.id = a.owner_id
               WHERE u.username = 'frerot' AND a.balance < 0) THEN
        RAISE EXCEPTION 'Seed would leave a negative account balance';
    END IF;
END $$;

COMMIT;
