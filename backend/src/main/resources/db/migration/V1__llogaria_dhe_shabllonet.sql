-- Accounts, business templates, businesses.
--
-- Two walls keep businesses apart:
--   1. every query in the backend filters by biznesi_id
--   2. row level security, below, refuses the rows of any other business
--
-- The backend sets app.perdoruesi_id and app.biznesi_id for one transaction at a time.

GRANT USAGE ON SCHEMA public TO hms_app;

CREATE FUNCTION biznesi_tani() RETURNS uuid LANGUAGE sql STABLE AS
$$ SELECT nullif(current_setting('app.biznesi_id', true), '')::uuid $$;

CREATE FUNCTION perdoruesi_tani() RETURNS uuid LANGUAGE sql STABLE AS
$$ SELECT nullif(current_setting('app.perdoruesi_id', true), '')::uuid $$;

-- ---------------------------------------------------------------- accounts

CREATE TABLE perdoruesi (
    id               uuid PRIMARY KEY,
    emri             text NOT NULL CHECK (length(emri) BETWEEN 1 AND 100),
    email            text NOT NULL UNIQUE CHECK (email = lower(email)),
    fjalekalimi_hash text NOT NULL,
    krijuar_me       timestamptz NOT NULL DEFAULT now()
);

-- A signup waits here until the emailed code is entered. The account is created only then,
-- so nobody can hold an email address that is not theirs.
CREATE TABLE kerkesa_regjistrimit (
    id               uuid PRIMARY KEY,
    emri             text NOT NULL,
    email            text NOT NULL,
    fjalekalimi_hash text NOT NULL,
    kodi_hash        text NOT NULL,
    provat           int NOT NULL DEFAULT 0,
    krijuar_me       timestamptz NOT NULL DEFAULT now(),
    skadon_me        timestamptz NOT NULL,
    perdorur_me      timestamptz
);
CREATE INDEX ON kerkesa_regjistrimit (email, krijuar_me);

CREATE TABLE sesioni (
    token_hash    text PRIMARY KEY,
    perdoruesi_id uuid NOT NULL REFERENCES perdoruesi ON DELETE CASCADE,
    krijuar_me    timestamptz NOT NULL DEFAULT now(),
    skadon_me     timestamptz NOT NULL
);
CREATE INDEX ON sesioni (perdoruesi_id);

CREATE TABLE hyrje_e_deshtuar (
    email text NOT NULL,
    koha  timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX ON hyrje_e_deshtuar (email, koha);

-- While a transaction works for a business, it cannot see any account.
ALTER TABLE perdoruesi ENABLE ROW LEVEL SECURITY;
ALTER TABLE kerkesa_regjistrimit ENABLE ROW LEVEL SECURITY;
ALTER TABLE sesioni ENABLE ROW LEVEL SECURITY;
ALTER TABLE hyrje_e_deshtuar ENABLE ROW LEVEL SECURITY;
CREATE POLICY pa_biznes ON perdoruesi USING (biznesi_tani() IS NULL);
CREATE POLICY pa_biznes ON kerkesa_regjistrimit USING (biznesi_tani() IS NULL);
CREATE POLICY pa_biznes ON sesioni USING (biznesi_tani() IS NULL);
CREATE POLICY pa_biznes ON hyrje_e_deshtuar USING (biznesi_tani() IS NULL);

GRANT SELECT, INSERT, UPDATE ON perdoruesi TO hms_app;
GRANT SELECT, INSERT, UPDATE, DELETE ON kerkesa_regjistrimit, sesioni, hyrje_e_deshtuar TO hms_app;

-- --------------------------------------------------------------- templates

CREATE TABLE moduli (
    kodi       text PRIMARY KEY,
    emri       text NOT NULL,
    pershkrimi text NOT NULL,
    renditja   int NOT NULL,
    -- Offered in signup and settings. Others are listed as coming later.
    i_hapur    boolean NOT NULL
);

CREATE TABLE lloji_biznesit (
    kodi          text PRIMARY KEY,
    emri          text NOT NULL,
    renditja      int NOT NULL,
    -- Businesses of this type can sign up.
    i_hapur       boolean NOT NULL,
    -- Whether the catalogue mostly holds goods or services.
    lloji_artikullit text NOT NULL CHECK (lloji_artikullit IN ('mall', 'sherbim')),
    -- The three first steps shown at the end of signup.
    hapat         text[] NOT NULL CHECK (cardinality(hapat) = 3)
);

CREATE TABLE lloji_moduli (
    lloji  text NOT NULL REFERENCES lloji_biznesit,
    moduli text NOT NULL REFERENCES moduli,
    -- true: turned on by itself. false: only suggested.
    ndizet boolean NOT NULL,
    PRIMARY KEY (lloji, moduli)
);

GRANT SELECT ON moduli, lloji_biznesit, lloji_moduli TO hms_app;

INSERT INTO moduli (kodi, emri, pershkrimi, renditja, i_hapur) VALUES
    ('terminet',    'Terminet',            'Kalendar, pa mbivendosje', 1, true),
    ('stoku',       'Stoku',               'Sasi, blerje, furnitorë',  2, true),
    ('tavolinat',   'Tavolinat dhe kuzhina', 'Porosi në sallë',        3, true),
    ('punet',       'Punët',               'Ofertë, punë, faturë',     4, false),
    ('abonimet',    'Abonimet',            'Pagesë që përsëritet',     5, false),
    ('qiraja',      'Qiraja',              'Dhoma, mjete, data',       6, false),
    ('orari',       'Orari i punonjësve',  'Turnet dhe mungesat',      7, false),
    ('fiskalizimi', 'Fiskalizimi',         'Kuponi dhe tatimet',       8, false);

-- The plan suggests starting with the salon and the small shop. To open another type:
-- UPDATE lloji_biznesit SET i_hapur = true WHERE kodi = '...';
INSERT INTO lloji_biznesit (kodi, emri, renditja, i_hapur, lloji_artikullit, hapat) VALUES
    ('sallon',    'Sallon, berber',      1, true,  'sherbim', '{artikulli,punonjesi,termini}'),
    ('dyqan',     'Dyqan, market',       2, true,  'mall',    '{artikulli,punonjesi,shitja}'),
    ('kafene',    'Kafene, bar',         3, false, 'mall',    '{artikulli,punonjesi,tavolina}'),
    ('restorant', 'Restorant',           4, false, 'mall',    '{artikulli,punonjesi,tavolina}'),
    ('klinike',   'Klinikë',             5, false, 'sherbim', '{artikulli,punonjesi,termini}'),
    ('servis',    'Servis makinash',     6, false, 'sherbim', '{artikulli,klienti,puna}'),
    ('instalime', 'Instalime, ndërtim',  7, false, 'sherbim', '{artikulli,klienti,puna}'),
    ('agjenci',   'Agjenci, zyrë',       8, false, 'sherbim', '{artikulli,klienti,puna}'),
    ('palester',  'Palestër',            9, false, 'sherbim', '{artikulli,klienti,abonimi}'),
    ('kurse',     'Kurse, kopsht',      10, false, 'sherbim', '{artikulli,klienti,abonimi}'),
    ('hotel',     'Hotel, apartamente', 11, false, 'sherbim', '{artikulli,klienti,qiraja}'),
    ('makina',    'Makina me qira',     12, false, 'sherbim', '{artikulli,klienti,qiraja}');

INSERT INTO lloji_moduli (lloji, moduli, ndizet) VALUES
    ('dyqan', 'stoku', true),
    ('kafene', 'stoku', false), ('kafene', 'tavolinat', true),
    ('restorant', 'stoku', true), ('restorant', 'tavolinat', true),
    ('sallon', 'stoku', false), ('sallon', 'terminet', true),
    ('klinike', 'stoku', false), ('klinike', 'terminet', true),
    ('servis', 'stoku', true), ('servis', 'terminet', false), ('servis', 'punet', true),
    ('instalime', 'stoku', false), ('instalime', 'punet', true),
    ('agjenci', 'punet', true),
    ('palester', 'stoku', false), ('palester', 'terminet', false), ('palester', 'abonimet', true),
    ('kurse', 'abonimet', true),
    ('hotel', 'stoku', false), ('hotel', 'tavolinat', false), ('hotel', 'qiraja', true),
    ('makina', 'qiraja', true);

-- -------------------------------------------------------------- businesses

CREATE TABLE biznesi (
    id              uuid PRIMARY KEY,
    emri            text NOT NULL CHECK (length(emri) BETWEEN 1 AND 120),
    vendi           text NOT NULL CHECK (vendi IN ('AL', 'XK')),
    qyteti          text NOT NULL,
    lloji           text NOT NULL REFERENCES lloji_biznesit,
    monedha         text NOT NULL CHECK (monedha IN ('ALL', 'EUR')),
    prova_deri      timestamptz NOT NULL,
    -- Asked for before the first invoice, not at signup.
    numri_tatimor   text,
    numri_tatimor_verifikuar_me timestamptz,
    emri_ligjor     text,
    adresa          text,
    ne_tvsh         boolean,
    llogaria_bankare text,
    krijuar_me      timestamptz NOT NULL DEFAULT now()
);
-- Anyone can type a tax number, but only one business can hold it once it is verified.
CREATE UNIQUE INDEX numri_tatimor_i_verifikuar ON biznesi (vendi, numri_tatimor)
    WHERE numri_tatimor_verifikuar_me IS NOT NULL;

CREATE FUNCTION hiq_verifikimin() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    NEW.numri_tatimor_verifikuar_me := NULL;
    RETURN NEW;
END $$;
CREATE TRIGGER numri_tatimor_ndryshoi BEFORE UPDATE ON biznesi
    FOR EACH ROW WHEN (OLD.numri_tatimor IS DISTINCT FROM NEW.numri_tatimor)
    EXECUTE FUNCTION hiq_verifikimin();

CREATE TABLE dega (
    id         uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    biznesi_id uuid NOT NULL REFERENCES biznesi,
    emri       text NOT NULL,
    qyteti     text NOT NULL,
    krijuar_me timestamptz NOT NULL DEFAULT now(),
    UNIQUE (biznesi_id, id)
);

-- A person in a business. An employee can have no account (perdoruesi_id is null);
-- every other role always has one.
CREATE TABLE anetari (
    id            uuid PRIMARY KEY,
    biznesi_id    uuid NOT NULL REFERENCES biznesi,
    perdoruesi_id uuid REFERENCES perdoruesi,
    emri          text NOT NULL CHECK (length(emri) BETWEEN 1 AND 100),
    roli          text NOT NULL CHECK (roli IN ('pronar', 'menaxher', 'punonjes', 'kontabilist')),
    aktiv         boolean NOT NULL DEFAULT true,
    krijuar_me    timestamptz NOT NULL DEFAULT now(),
    CHECK (perdoruesi_id IS NOT NULL OR roli = 'punonjes'),
    UNIQUE (biznesi_id, id),
    UNIQUE (biznesi_id, perdoruesi_id)
);
CREATE INDEX ON anetari (perdoruesi_id);

CREATE TABLE biznesi_moduli (
    biznesi_id uuid NOT NULL REFERENCES biznesi,
    moduli     text NOT NULL REFERENCES moduli,
    ndezur     boolean NOT NULL,
    PRIMARY KEY (biznesi_id, moduli)
);

-- Who did what. Rows are only ever added.
CREATE TABLE regjistri (
    id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    biznesi_id  uuid NOT NULL REFERENCES biznesi,
    anetari_id  uuid NOT NULL,
    veprimi     text NOT NULL,
    objekti_id  uuid,
    detajet     jsonb NOT NULL DEFAULT '{}',
    koha        timestamptz NOT NULL DEFAULT now(),
    FOREIGN KEY (biznesi_id, anetari_id) REFERENCES anetari (biznesi_id, id)
);
CREATE INDEX ON regjistri (biznesi_id, koha);

-- Messages for the admin backend, which collects them later. A signup never waits for it.
CREATE TABLE dergesa (
    id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    biznesi_id uuid NOT NULL REFERENCES biznesi,
    lloji      text NOT NULL,
    permbajtja jsonb NOT NULL,
    krijuar_me timestamptz NOT NULL DEFAULT now(),
    marre_me   timestamptz
);

ALTER TABLE biznesi ENABLE ROW LEVEL SECURITY;
ALTER TABLE dega ENABLE ROW LEVEL SECURITY;
ALTER TABLE anetari ENABLE ROW LEVEL SECURITY;
ALTER TABLE biznesi_moduli ENABLE ROW LEVEL SECURITY;
ALTER TABLE regjistri ENABLE ROW LEVEL SECURITY;
ALTER TABLE dergesa ENABLE ROW LEVEL SECURITY;

CREATE POLICY i_biznesit ON biznesi USING (id = biznesi_tani());
CREATE POLICY i_biznesit ON dega USING (biznesi_id = biznesi_tani());
CREATE POLICY i_biznesit ON anetari USING (biznesi_id = biznesi_tani());
CREATE POLICY i_biznesit ON biznesi_moduli USING (biznesi_id = biznesi_tani());
CREATE POLICY i_biznesit ON regjistri USING (biznesi_id = biznesi_tani());
CREATE POLICY i_biznesit ON dergesa USING (biznesi_id = biznesi_tani());

-- Before a business is chosen, a person can list the businesses they belong to.
CREATE POLICY anetaresite_e_mia ON anetari FOR SELECT
    USING (biznesi_tani() IS NULL AND perdoruesi_id = perdoruesi_tani());
CREATE POLICY bizneset_e_mia ON biznesi FOR SELECT
    USING (biznesi_tani() IS NULL AND EXISTS (
        SELECT 1 FROM anetari a
        WHERE a.biznesi_id = biznesi.id AND a.perdoruesi_id = perdoruesi_tani() AND a.aktiv));

GRANT SELECT, INSERT ON biznesi, dega, anetari, biznesi_moduli TO hms_app;
-- numri_tatimor_verifikuar_me is left out: a business cannot verify itself.
GRANT UPDATE (emri, qyteti, numri_tatimor, emri_ligjor, adresa, ne_tvsh, llogaria_bankare)
    ON biznesi TO hms_app;
GRANT UPDATE (emri, aktiv) ON anetari TO hms_app;
GRANT UPDATE (ndezur) ON biznesi_moduli TO hms_app;
GRANT SELECT, INSERT ON regjistri TO hms_app;
GRANT INSERT ON dergesa TO hms_app;
