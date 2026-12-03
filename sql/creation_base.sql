-- =====================================================================
--  Gestion d'une Banque — Script de création de la base de données
--  SGBD : MySQL 8   |   Montants en dinars tunisiens (TND, 3 décimales)
--
--  Exécution (depuis la racine du projet) :
--      mysql -u banque_user -p < sql/creation_base.sql
--
--  ATTENTION : ce script SUPPRIME puis recrée la base banque_db.
-- =====================================================================

DROP DATABASE IF EXISTS banque_db;
CREATE DATABASE banque_db
    CHARACTER SET utf8mb4          -- gère tous les caractères (accents, arabe…)
    COLLATE utf8mb4_unicode_ci;    -- comparaisons insensibles à la casse
USE banque_db;

-- ---------------------------------------------------------------------
--  Table AGENCE : les agences de la banque
-- ---------------------------------------------------------------------
CREATE TABLE agence (
    id    INT          NOT NULL AUTO_INCREMENT,
    code  VARCHAR(10)  NOT NULL,
    nom   VARCHAR(100) NOT NULL,
    ville VARCHAR(50)  NOT NULL,
    CONSTRAINT pk_agence      PRIMARY KEY (id),
    CONSTRAINT uq_agence_code UNIQUE (code)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
--  Table CLIENT : les personnes physiques clientes de la banque
-- ---------------------------------------------------------------------
CREATE TABLE client (
    id             INT          NOT NULL AUTO_INCREMENT,
    cin            CHAR(8)      NOT NULL,
    nom            VARCHAR(50)  NOT NULL,
    prenom         VARCHAR(50)  NOT NULL,
    email          VARCHAR(100) NOT NULL,
    telephone      VARCHAR(8)   NOT NULL,
    adresse        VARCHAR(200),
    date_naissance DATE         NOT NULL,
    date_creation  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_client        PRIMARY KEY (id),
    CONSTRAINT uq_client_cin    UNIQUE (cin),
    CONSTRAINT uq_client_email  UNIQUE (email),
    -- La CIN tunisienne comporte exactement 8 chiffres
    CONSTRAINT ck_client_cin       CHECK (cin REGEXP '^[0-9]{8}$'),
    -- Numéro de téléphone tunisien : 8 chiffres
    CONSTRAINT ck_client_telephone CHECK (telephone REGEXP '^[0-9]{8}$'),
    -- Contrôle minimal du format de l'email (le contrôle complet est fait en Java)
    CONSTRAINT ck_client_email     CHECK (email LIKE '%_@_%._%')
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
--  Table COMPTE : comptes bancaires (courant ou épargne)
--  Relation 1:N : une agence possède plusieurs comptes.
-- ---------------------------------------------------------------------
CREATE TABLE compte (
    id                 INT            NOT NULL AUTO_INCREMENT,
    numero             VARCHAR(20)    NOT NULL,
    type               ENUM('COURANT', 'EPARGNE')        NOT NULL,
    solde              DECIMAL(15, 3) NOT NULL DEFAULT 0.000,
    decouvert_autorise DECIMAL(15, 3) NOT NULL DEFAULT 0.000,
    taux_interet       DECIMAL(5, 4)  NOT NULL DEFAULT 0.0000,  -- taux annuel : 0.0350 = 3,5 %
    statut             ENUM('ACTIF', 'BLOQUE', 'FERME')  NOT NULL DEFAULT 'ACTIF',
    date_ouverture     DATE           NOT NULL DEFAULT (CURRENT_DATE),
    id_agence          INT            NOT NULL,
    CONSTRAINT pk_compte        PRIMARY KEY (id),
    CONSTRAINT uq_compte_numero UNIQUE (numero),
    -- ON DELETE RESTRICT : impossible de supprimer une agence qui gère encore des comptes
    CONSTRAINT fk_compte_agence FOREIGN KEY (id_agence) REFERENCES agence (id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT ck_compte_decouvert_positif CHECK (decouvert_autorise >= 0),
    CONSTRAINT ck_compte_taux              CHECK (taux_interet >= 0 AND taux_interet <= 1),
    -- Filet de sécurité de la règle 1 : le solde ne descend jamais sous le découvert autorisé
    CONSTRAINT ck_compte_solde_min         CHECK (solde >= -decouvert_autorise),
    -- Un compte épargne n'a pas de découvert ; un compte courant ne rapporte pas d'intérêts
    CONSTRAINT ck_compte_epargne_sans_decouvert CHECK (type = 'COURANT' OR decouvert_autorise = 0),
    CONSTRAINT ck_compte_courant_sans_interet   CHECK (type = 'EPARGNE' OR taux_interet = 0),
    -- Filet de sécurité de la règle 4 : un compte fermé a forcément un solde nul
    CONSTRAINT ck_compte_ferme_solde_nul        CHECK (statut <> 'FERME' OR solde = 0)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
--  Table TITULAIRE_COMPTE : table d'association Client <-> Compte
--  Relation N:M : un client peut avoir plusieurs comptes, et un compte
--  peut avoir plusieurs titulaires (compte joint).
-- ---------------------------------------------------------------------
CREATE TABLE titulaire_compte (
    id_client INT NOT NULL,
    id_compte INT NOT NULL,
    -- Clé primaire composée : un même client ne peut pas être titulaire deux fois du même compte
    CONSTRAINT pk_titulaire_compte PRIMARY KEY (id_client, id_compte),
    -- RESTRICT : on ne supprime pas un client qui est encore titulaire d'un compte
    CONSTRAINT fk_titulaire_client FOREIGN KEY (id_client) REFERENCES client (id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    -- CASCADE : si un compte est supprimé, ses liens de titulaires n'ont plus de sens
    CONSTRAINT fk_titulaire_compte FOREIGN KEY (id_compte) REFERENCES compte (id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
--  Table UTILISATEUR : comptes de connexion à l'application
--  ADMIN = agent bancaire (id_client NULL) ; CLIENT = lié à une fiche client.
-- ---------------------------------------------------------------------
CREATE TABLE utilisateur (
    id                INT          NOT NULL AUTO_INCREMENT,
    login             VARCHAR(50)  NOT NULL,
    mot_de_passe_hash CHAR(60)     NOT NULL,   -- hash BCrypt (toujours 60 caractères), jamais le mot de passe en clair
    role              ENUM('ADMIN', 'CLIENT') NOT NULL,
    id_client         INT          NULL,
    CONSTRAINT pk_utilisateur        PRIMARY KEY (id),
    CONSTRAINT uq_utilisateur_login  UNIQUE (login),
    -- Un client possède au plus un compte de connexion
    CONSTRAINT uq_utilisateur_client UNIQUE (id_client),
    -- CASCADE : si la fiche client est supprimée, son accès à l'application disparaît aussi
    CONSTRAINT fk_utilisateur_client FOREIGN KEY (id_client) REFERENCES client (id)
        ON DELETE CASCADE ON UPDATE CASCADE
    -- La cohérence rôle/id_client (ADMIN => NULL, CLIENT => NON NULL) est vérifiée dans la
    -- couche service : MySQL interdit un CHECK sur une colonne ayant une action ON DELETE CASCADE.
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
--  Table OPERATION : historique des mouvements d'argent
--  Relation 1:N : un compte a plusieurs opérations.
--
--  Signification de id_compte_source selon le type :
--    DEPOT, INTERET : compte crédité
--    RETRAIT        : compte débité
--    VIREMENT       : compte débité ; id_compte_destination = compte crédité
-- ---------------------------------------------------------------------
CREATE TABLE operation (
    id                    INT            NOT NULL AUTO_INCREMENT,
    type                  ENUM('DEPOT', 'RETRAIT', 'VIREMENT', 'INTERET') NOT NULL,
    montant               DECIMAL(15, 3) NOT NULL,
    date_operation        DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_compte_source      INT            NOT NULL,
    id_compte_destination INT            NULL,
    libelle               VARCHAR(150),
    CONSTRAINT pk_operation PRIMARY KEY (id),
    -- RESTRICT (comportement par défaut) : l'historique bancaire ne doit jamais être effacé.
    -- Un compte qui a des opérations ne peut pas être supprimé : on le passe au statut FERME.
    CONSTRAINT fk_operation_source      FOREIGN KEY (id_compte_source)      REFERENCES compte (id),
    CONSTRAINT fk_operation_destination FOREIGN KEY (id_compte_destination) REFERENCES compte (id),
    CONSTRAINT ck_operation_montant_positif CHECK (montant > 0),
    -- Un virement a toujours un destinataire différent de la source ; les autres types n'en ont pas
    CONSTRAINT ck_operation_destination CHECK (
        (type = 'VIREMENT' AND id_compte_destination IS NOT NULL
                           AND id_compte_destination <> id_compte_source)
        OR (type <> 'VIREMENT' AND id_compte_destination IS NULL)
    ),
    -- Accélère le calcul du plafond journalier (somme des débits d'un compte pour une date)
    INDEX idx_operation_source_date (id_compte_source, date_operation)
) ENGINE = InnoDB;
