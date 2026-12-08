-- Drop tables in reverse dependency order so this script can be re-run cleanly
DROP TABLE IF EXISTS transfers;
DROP TABLE IF EXISTS recipients;
DROP TABLE IF EXISTS customers;

-- 1. Customers table
CREATE TABLE customers (
    id          BIGSERIAL PRIMARY KEY,
    full_name   VARCHAR(120) NOT NULL,
    email       VARCHAR(150) NOT NULL UNIQUE,
    phone       VARCHAR(30)  NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- 2. Recipients table (each belongs to one customer)
CREATE TABLE recipients (
    id          BIGSERIAL PRIMARY KEY,
    customer_id BIGINT       NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    full_name   VARCHAR(120) NOT NULL,
    phone       VARCHAR(30)  NOT NULL,
    country     VARCHAR(60)  NOT NULL DEFAULT 'Zimbabwe',
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- Index on foreign key for faster lookups when listing a customer's recipients
CREATE INDEX idx_recipients_customer_id ON recipients(customer_id);

-- 3. Transfers table
CREATE TABLE transfers (
    id           BIGSERIAL PRIMARY KEY,
    customer_id  BIGINT         NOT NULL REFERENCES customers(id),
    recipient_id BIGINT         NOT NULL REFERENCES recipients(id),
    amount       NUMERIC(12, 2) NOT NULL CHECK (amount >= 10.00 AND amount <= 1000.00),
    fee          NUMERIC(12, 2) NOT NULL CHECK (fee >= 2.00),
    total        NUMERIC(12, 2) NOT NULL CHECK (total = amount + fee),
    status       VARCHAR(20)    NOT NULL DEFAULT 'PENDING'
                 CHECK (status IN ('PENDING', 'PAID', 'FAILED', 'CANCELLED')),
    created_at   TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

-- Indexes to speed up common queries (filtering by customer, status, and date)
CREATE INDEX idx_transfers_customer_id ON transfers(customer_id);
CREATE INDEX idx_transfers_status_created_at ON transfers(status, created_at);

-- ============================================================================
-- SAMPLE DATA (4 customers, 5 recipients, 11 transfers)
-- ============================================================================

INSERT INTO customers (full_name, email, phone) VALUES
    ('Tendai Moyo',       'tendai.moyo@example.com',    '+263771000001'),
    ('Chiedza Ndlovu',    'chiedza.ndlovu@example.com', '+263772000002'),
    ('Farai Sibanda',     'farai.sibanda@example.com',  '+263773000003'),
    ('Rumbidzai Chirwa',  'rumbi.chirwa@example.com',   '+263774000004'); -- Customer 4 has 0 transfers

INSERT INTO recipients (customer_id, full_name, phone, country) VALUES
    (1, 'Grace Moyo',       '+263712111111', 'Zimbabwe'),
    (1, 'Tinashe Moyo',     '+263712222222', 'Zimbabwe'),
    (2, 'Kudakwashe Dube',  '+263713333333', 'Zimbabwe'),
    (3, 'Nyasha Gumbo',     '+263714444444', 'Zimbabwe'),
    (3, 'Tatenda Phiri',    '+263715555555', 'South Africa');

-- Fee rule: 3% of amount, minimum $2.00. Total = amount + fee.
INSERT INTO transfers (customer_id, recipient_id, amount, fee, total, status, created_at) VALUES
    -- Customer 1 (Tendai) transfers
    (1, 1, 100.00,  3.00, 103.00, 'PAID',      NOW() - INTERVAL '10 days'),
    (1, 2, 250.00,  7.50, 257.50, 'PAID',      NOW() - INTERVAL '3 days'),
    (1, 1,  50.00,  2.00,  52.00, 'PENDING',   NOW() - INTERVAL '3 hours'),   -- Pending > 1 hour
    (1, 2,  20.00,  2.00,  22.00, 'CANCELLED', NOW() - INTERVAL '1 day'),

    -- Customer 2 (Chiedza) transfers
    (2, 3, 500.00, 15.00, 515.00, 'PAID',      NOW() - INTERVAL '5 days'),
    (2, 3,  66.67,  2.00,  68.67, 'PENDING',   NOW() - INTERVAL '90 minutes'), -- Pending > 1 hour
    (2, 3,  10.00,  2.00,  12.00, 'PENDING',   NOW() - INTERVAL '15 minutes'), -- Pending < 1 hour (should NOT show in query a)
    (2, 3, 150.00,  4.50, 154.50, 'FAILED',    NOW() - INTERVAL '2 days'),

    -- Customer 3 (Farai) transfers
    (3, 4, 1000.00, 30.00, 1030.00, 'PAID',    NOW() - INTERVAL '2 days'),
    (3, 5,  300.00,  9.00,  309.00, 'PAID',    NOW() - INTERVAL '40 days'),  -- Last month (tests monthly filter in query b)
    (3, 4,   40.00,  2.00,   42.00, 'PENDING', NOW() - INTERVAL '5 hours');    -- Pending > 1 hour