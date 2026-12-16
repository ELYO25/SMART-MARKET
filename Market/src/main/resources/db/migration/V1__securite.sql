CREATE TABLE IF NOT EXISTS parametre_application (
    cle VARCHAR(100) PRIMARY KEY,
    valeur VARCHAR(2000) NOT NULL,
    description VARCHAR(500),
    modifie_le TIMESTAMPTZ NOT NULL
);
CREATE TABLE IF NOT EXISTS journal_audit (
    id UUID PRIMARY KEY,
    cree_le TIMESTAMPTZ NOT NULL,
    acteur VARCHAR(150) NOT NULL,
    action VARCHAR(100) NOT NULL,
    type_entite VARCHAR(150) NOT NULL,
    identifiant_entite VARCHAR(150),
    details VARCHAR(2000)
);
CREATE INDEX IF NOT EXISTS idx_journal_audit_cree_le
    ON journal_audit (cree_le DESC);
CREATE INDEX IF NOT EXISTS idx_journal_audit_entite_cree_le
    ON journal_audit (type_entite, identifiant_entite, cree_le DESC);