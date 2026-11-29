-- Base de l'auth-service :  createdb medapp_auth
-- patient_id = simple nombre (id dans patient-service). PAS de cle etrangere entre services.
CREATE TABLE IF NOT EXISTS utilisateur (
    id            BIGSERIAL PRIMARY KEY,
    login         VARCHAR(50) UNIQUE NOT NULL,
    mot_de_passe  VARCHAR(255) NOT NULL,             -- hash PBKDF2
    role          VARCHAR(20) NOT NULL CHECK (role IN ('medecin','patient')),
    patient_id    BIGINT
);
