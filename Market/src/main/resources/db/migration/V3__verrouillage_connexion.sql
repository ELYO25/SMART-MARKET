ALTER TABLE utilisateur
    ADD COLUMN echecs_connexion INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN verrouille_jusqua TIMESTAMPTZ;