-- The automatic reading of field sheets' scans.
--
-- A field sheet's scanned PDF is read as it is submitted, and what it says is
-- stored as a suggestion, so the reviewer starts from it instead of a blank
-- form. It is kept apart from what the review confirmed: comparing both tells
-- which fields the reviewer corrected.
--
-- reading_status is the reading's lifecycle: STARTED while its attempts run,
-- DONE once read, FAILED once every attempt failed, until someone starts it
-- again. Field sheets submitted before this migration were never read: they are
-- NOT_REQUESTED until someone requests their reading, and no other field sheet
-- ever is. Only a STARTED reading counts its attempts, in reading_attempts.
-- The read_* columns and the read supplies hold what was read, and only a DONE
-- reading holds anything, which may still be nothing the scan made out.
ALTER TABLE field_sheets
    ADD COLUMN reading_status VARCHAR(13) NOT NULL DEFAULT 'NOT_REQUESTED'
        CHECK (reading_status IN ('NOT_REQUESTED', 'STARTED', 'DONE', 'FAILED')),
    ADD COLUMN reading_attempts INTEGER CHECK (reading_attempts >= 1),
    ADD COLUMN read_beneficiary_document_type VARCHAR(20),
    ADD COLUMN read_beneficiary_document_number VARCHAR(12),
    ADD COLUMN read_evaluation_date TIMESTAMP,
    ADD COLUMN read_securement_date TIMESTAMP,
    ADD CHECK ((reading_status = 'STARTED') = (reading_attempts IS NOT NULL)),
    ADD CHECK ((read_beneficiary_document_type IS NULL) = (read_beneficiary_document_number IS NULL)),
    ADD CHECK (reading_status = 'DONE' OR (read_beneficiary_document_type IS NULL AND read_evaluation_date IS NULL AND read_securement_date IS NULL));

-- The default only marks the field sheets already stored; every new one states
-- its reading.
ALTER TABLE field_sheets ALTER COLUMN reading_status DROP DEFAULT;

CREATE TABLE field_sheet_read_supplies (
    field_sheet_id UUID NOT NULL REFERENCES field_sheets (id) ON DELETE CASCADE,
    position INTEGER NOT NULL,
    name TEXT NOT NULL,
    amount NUMERIC NOT NULL CHECK (amount >= 0),
    unit VARCHAR(20) NOT NULL,
    PRIMARY KEY (field_sheet_id, position)
);
