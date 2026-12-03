-- Field sheets' scan fingerprints, and their anchoring on a blockchain.
--
-- scan_fingerprint is the SHA-256 digest of a field sheet's scanned PDF, in
-- lowercase hexadecimal, taken as it is submitted. A scan whose digest no
-- longer matches it was altered afterwards. Field sheets submitted before this
-- migration were never fingerprinted and keep it null; every new one has it.
ALTER TABLE field_sheets
    ADD COLUMN scan_fingerprint VARCHAR(64) CHECK (scan_fingerprint ~ '^[0-9a-f]{64}$');

-- A batch anchors fingerprints together: one transaction, sent from sgt's
-- account on chain_id, records root, the root of the Merkle tree over the
-- batch's fingerprints in position order. status is the transaction's
-- lifecycle: SENT until mined, CONFIRMED once mined into block_number at
-- mined_at, FAILED once reverted or dropped, which leaves its field sheets to a
-- later batch. A field sheet is anchored by at most one batch that did not fail.
CREATE TABLE anchor_batches (
    id UUID PRIMARY KEY,
    root VARCHAR(64) NOT NULL CHECK (root ~ '^[0-9a-f]{64}$'),
    transaction_hash VARCHAR(66) NOT NULL UNIQUE CHECK (transaction_hash ~ '^0x[0-9a-f]{64}$'),
    chain_id BIGINT NOT NULL CHECK (chain_id > 0),
    sent_at TIMESTAMP WITH TIME ZONE NOT NULL,
    status VARCHAR(9) NOT NULL CHECK (status IN ('SENT', 'CONFIRMED', 'FAILED')),
    block_number BIGINT CHECK (block_number >= 0),
    mined_at TIMESTAMP WITH TIME ZONE,
    CHECK ((status = 'CONFIRMED') = (block_number IS NOT NULL)),
    CHECK ((block_number IS NULL) = (mined_at IS NULL))
);

CREATE INDEX anchor_batches_sent ON anchor_batches (status) WHERE status = 'SENT';

CREATE TABLE anchor_batch_fingerprints (
    anchor_batch_id UUID NOT NULL REFERENCES anchor_batches (id) ON DELETE CASCADE,
    position INTEGER NOT NULL,
    field_sheet_id UUID NOT NULL REFERENCES field_sheets (id),
    fingerprint VARCHAR(64) NOT NULL CHECK (fingerprint ~ '^[0-9a-f]{64}$'),
    PRIMARY KEY (anchor_batch_id, position),
    UNIQUE (anchor_batch_id, field_sheet_id)
);

CREATE INDEX anchor_batch_fingerprints_field_sheet ON anchor_batch_fingerprints (field_sheet_id);
