-- The customers of a business, and what it sells.

CREATE TABLE klienti (
    id         uuid PRIMARY KEY,
    biznesi_id uuid NOT NULL REFERENCES biznesi,
    emri       text NOT NULL CHECK (length(emri) BETWEEN 1 AND 100),
    telefoni   text,
    email      text,
    shenime    text,
    krijuar_me timestamptz NOT NULL DEFAULT now(),
    UNIQUE (biznesi_id, id)
);

CREATE TABLE kategoria (
    id         uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    biznesi_id uuid NOT NULL REFERENCES biznesi,
    emri       text NOT NULL CHECK (length(emri) BETWEEN 1 AND 60),
    UNIQUE (biznesi_id, id)
);
CREATE UNIQUE INDEX ON kategoria (biznesi_id, lower(emri));

CREATE TABLE artikulli (
    id           uuid PRIMARY KEY,
    biznesi_id   uuid NOT NULL REFERENCES biznesi,
    kategoria_id uuid,
    lloji        text NOT NULL CHECK (lloji IN ('mall', 'sherbim')),
    emri         text NOT NULL CHECK (length(emri) BETWEEN 1 AND 120),
    -- Whole number in the smallest unit in use: cents for EUR, lek for ALL.
    cmimi        bigint NOT NULL CHECK (cmimi BETWEEN 0 AND 100000000000),
    kohezgjatja_min int CHECK (kohezgjatja_min BETWEEN 5 AND 1440),
    barkodi      text,
    aktiv        boolean NOT NULL DEFAULT true,
    krijuar_me   timestamptz NOT NULL DEFAULT now(),
    -- Duration belongs to services, barcodes to goods.
    CHECK (kohezgjatja_min IS NULL OR lloji = 'sherbim'),
    CHECK (barkodi IS NULL OR lloji = 'mall'),
    UNIQUE (biznesi_id, id),
    -- With biznesi_id in the key, an item can never point at another business's category.
    FOREIGN KEY (biznesi_id, kategoria_id) REFERENCES kategoria (biznesi_id, id)
);
CREATE UNIQUE INDEX barkodi_i_biznesit ON artikulli (biznesi_id, barkodi) WHERE aktiv;

ALTER TABLE klienti ENABLE ROW LEVEL SECURITY;
ALTER TABLE kategoria ENABLE ROW LEVEL SECURITY;
ALTER TABLE artikulli ENABLE ROW LEVEL SECURITY;
CREATE POLICY i_biznesit ON klienti USING (biznesi_id = biznesi_tani());
CREATE POLICY i_biznesit ON kategoria USING (biznesi_id = biznesi_tani());
CREATE POLICY i_biznesit ON artikulli USING (biznesi_id = biznesi_tani());

GRANT SELECT, INSERT, DELETE ON klienti TO hms_app;
GRANT UPDATE (emri, telefoni, email, shenime) ON klienti TO hms_app;
GRANT SELECT, INSERT ON kategoria TO hms_app;
-- Items are archived, not deleted, so that old sales keep them.
GRANT SELECT, INSERT ON artikulli TO hms_app;
GRANT UPDATE (kategoria_id, emri, cmimi, kohezgjatja_min, barkodi, aktiv) ON artikulli TO hms_app;
