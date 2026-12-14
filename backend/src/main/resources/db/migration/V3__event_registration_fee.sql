-- EventPulse V3: Replace legacy is_paid/ticket_price_paise with registration_type (FREE/PAID) and NUMERIC(10,2) registration_fee

ALTER TABLE events ADD COLUMN IF NOT EXISTS registration_type VARCHAR(20) NOT NULL DEFAULT 'FREE';
ALTER TABLE events ADD COLUMN IF NOT EXISTS registration_fee NUMERIC(10, 2) NOT NULL DEFAULT 0.00;

UPDATE events
SET registration_type = CASE WHEN is_paid = TRUE THEN 'PAID' ELSE 'FREE' END,
    registration_fee = ROUND(CAST(ticket_price_paise AS NUMERIC(10, 2)) / 100.0, 2)
WHERE is_paid = TRUE OR ticket_price_paise <> 0;

ALTER TABLE events DROP COLUMN IF EXISTS is_paid;
ALTER TABLE events DROP COLUMN IF EXISTS ticket_price_paise;
