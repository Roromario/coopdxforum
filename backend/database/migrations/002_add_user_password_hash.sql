ALTER TABLE "Users"
    ADD COLUMN IF NOT EXISTS "password_hash" VARCHAR(255);

-- Comptes existants : valeur volontairement invalide (jamais un hash BCrypt),
-- ils ne pourront pas se connecter.
UPDATE "Users" SET "password_hash" = '!' WHERE "password_hash" IS NULL;

ALTER TABLE "Users"
    ALTER COLUMN "password_hash" SET NOT NULL;
