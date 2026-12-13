BEGIN;

ALTER TABLE public.incidents
    ADD COLUMN IF NOT EXISTS error_message TEXT;

ALTER TABLE public.incidents
    ADD COLUMN IF NOT EXISTS predicted_severity VARCHAR(20);

COMMIT;
