-- Base du patient-service :  createdb medapp_patient  (voir scripts/db-setup.sh)
CREATE TABLE IF NOT EXISTS patient (
    id              BIGSERIAL PRIMARY KEY,          -- id unique (celui du QR code)
    nom             VARCHAR(100) NOT NULL,
    prenom          VARCHAR(100) NOT NULL,
    date_naissance  VARCHAR(10)  NOT NULL,          -- yyyy-MM-dd
    sexe            VARCHAR(1)   NOT NULL DEFAULT 'M',
    cin             VARCHAR(30),
    adresse         VARCHAR(255),
    telephone       VARCHAR(30),
    groupe_sanguin  VARCHAR(5),
    allergies       TEXT,
    antecedents     TEXT
);
