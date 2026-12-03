-- =====================================================================
--  Gestion d'une Banque — Données de test
--  À exécuter APRÈS creation_base.sql :
--      mysql -u banque_user -p < sql/donnees_test.sql
--
--  Comptes de connexion (mots de passe de démonstration uniquement) :
--      admin  / Admin@123    (rôle ADMIN)
--      amine, sarra, youssef, ines, karim, leila, mehdi, rim, nour / Client@123  (rôle CLIENT)
--  Le client Omar Ferchichi n'a volontairement pas de compte de connexion.
--
--  Scénarios de démonstration (client « amine ») :
--      Compte 1  SOU-000001 : compte courant normal              -> virement accepté
--      Compte 2  SOU-000002 : solde -320, découvert 400 (joint)  -> virement de 100 refusé (règle 1)
--      Compte 3  SOU-000003 : 1 800 TND déjà virés aujourd'hui   -> virement de 300 refusé (règle 2)
--      Compte 4  SOU-000004 : statut BLOQUE                      -> toute opération refusée (règle 4)
--      Compte 12 SOU-000012 : statut FERME, solde 0
-- =====================================================================

USE banque_db;

-- ---------------------------------------------------------------------
--  Agences (3)
-- ---------------------------------------------------------------------
INSERT INTO agence (id, code, nom, ville) VALUES
    (1, 'SOU', 'Agence Sousse Centre',    'Sousse'),
    (2, 'TUN', 'Agence Tunis Lafayette',  'Tunis'),
    (3, 'MON', 'Agence Monastir Skanes',  'Monastir');

-- ---------------------------------------------------------------------
--  Clients (10)
-- ---------------------------------------------------------------------
INSERT INTO client (id, cin, nom, prenom, email, telephone, adresse, date_naissance, date_creation) VALUES
    (1,  '08123456', 'Ben Salah', 'Amine',   'amine.bensalah@mail.tn',  '22123456', '12 rue de Palestine, Sousse',        '1990-04-12', '2026-01-10 09:00:00'),
    (2,  '07234567', 'Trabelsi',  'Sarra',   'sarra.trabelsi@mail.tn',  '98234567', '5 avenue Habib Bourguiba, Tunis',    '1988-09-23', '2026-01-15 10:30:00'),
    (3,  '09345678', 'Gharbi',    'Youssef', 'youssef.gharbi@mail.tn',  '55345678', '33 rue de Marseille, Tunis',         '1995-02-03', '2026-02-02 11:00:00'),
    (4,  '11456789', 'Jaziri',    'Ines',    'ines.jaziri@mail.tn',     '24456789', '8 rue Ibn Khaldoun, Tunis',          '2001-07-18', '2026-02-20 14:15:00'),
    (5,  '06567890', 'Mansour',   'Karim',   'karim.mansour@mail.tn',   '97567890', 'Route de la Corniche, Monastir',     '1982-11-30', '2026-03-05 09:45:00'),
    (6,  '08678901', 'Hammami',   'Leila',   'leila.hammami@mail.tn',   '23678901', '12 rue de Palestine, Sousse',        '1991-06-07', '2026-03-12 16:00:00'),
    (7,  '10789012', 'Bouaziz',   'Mehdi',   'mehdi.bouaziz@mail.tn',   '50789012', '21 avenue de la République, Monastir','1999-01-25', '2026-04-01 08:30:00'),
    (8,  '07890123', 'Chaabane',  'Rim',     'rim.chaabane@mail.tn',    '92890123', 'Route de la Corniche, Monastir',     '1985-03-14', '2026-04-18 10:00:00'),
    (9,  '09901234', 'Ferchichi', 'Omar',    'omar.ferchichi@mail.tn',  '26901234', '4 rue Hannibal, Sousse',             '1993-10-09', '2026-02-25 13:20:00'),
    (10, '12012345', 'Mejri',     'Nour',    'nour.mejri@mail.tn',      '58012345', '17 rue Ali Belhouane, Sousse',       '2000-12-01', '2026-05-07 15:40:00');

-- ---------------------------------------------------------------------
--  Comptes (15)
--  Les soldes sont d'abord à 0 : ils sont recalculés à partir des opérations
--  à la fin du script, pour que solde et historique soient toujours cohérents.
-- ---------------------------------------------------------------------
INSERT INTO compte (id, numero, type, decouvert_autorise, taux_interet, statut, date_ouverture, id_agence) VALUES
    (1,  'SOU-000001', 'COURANT',  500.000, 0.0000, 'ACTIF',  '2026-01-10', 1),
    (2,  'SOU-000002', 'COURANT',  400.000, 0.0000, 'ACTIF',  '2026-03-12', 1),  -- joint Amine + Leila, proche du découvert
    (3,  'SOU-000003', 'EPARGNE',    0.000, 0.0350, 'ACTIF',  '2026-01-10', 1),  -- proche du plafond journalier
    (4,  'SOU-000004', 'COURANT',  200.000, 0.0000, 'BLOQUE', '2026-05-05', 1),  -- compte bloqué
    (5,  'TUN-000005', 'COURANT', 1000.000, 0.0000, 'ACTIF',  '2026-01-15', 2),
    (6,  'TUN-000006', 'EPARGNE',    0.000, 0.0400, 'ACTIF',  '2026-01-15', 2),
    (7,  'TUN-000007', 'COURANT',  500.000, 0.0000, 'ACTIF',  '2026-02-02', 2),
    (8,  'TUN-000008', 'COURANT',    0.000, 0.0000, 'ACTIF',  '2026-02-20', 2),
    (9,  'MON-000009', 'COURANT',  800.000, 0.0000, 'ACTIF',  '2026-04-18', 3),  -- joint Karim + Rim
    (10, 'MON-000010', 'EPARGNE',    0.000, 0.0300, 'ACTIF',  '2026-03-05', 3),
    (11, 'MON-000011', 'COURANT',  300.000, 0.0000, 'ACTIF',  '2026-04-01', 3),
    (12, 'SOU-000012', 'COURANT',  500.000, 0.0000, 'FERME',  '2026-02-25', 1),  -- compte fermé (solde 0)
    (13, 'SOU-000013', 'COURANT',  600.000, 0.0000, 'ACTIF',  '2026-05-07', 1),
    (14, 'TUN-000014', 'EPARGNE',    0.000, 0.0250, 'ACTIF',  '2026-08-25', 2),
    (15, 'MON-000015', 'COURANT', 1500.000, 0.0000, 'ACTIF',  '2026-03-12', 3);

-- ---------------------------------------------------------------------
--  Titulaires (relation N:M) — les comptes 2 et 9 sont des comptes joints
-- ---------------------------------------------------------------------
INSERT INTO titulaire_compte (id_client, id_compte) VALUES
    (1, 1), (1, 2), (1, 3), (1, 4),   -- Amine : 4 comptes dont le joint n°2
    (6, 2), (6, 15),                  -- Leila : co-titulaire du compte 2
    (2, 5), (2, 6),                   -- Sarra
    (3, 7),                           -- Youssef
    (4, 8),                           -- Ines
    (5, 9), (5, 10),                  -- Karim
    (8, 9),                           -- Rim : co-titulaire du compte 9
    (7, 11),                          -- Mehdi
    (9, 12),                          -- Omar (compte fermé)
    (10, 13), (10, 14);               -- Nour

-- ---------------------------------------------------------------------
--  Utilisateurs (1 admin + 9 clients)
--  Hashs BCrypt générés avec com.banque.util.GenerateurHash.
--  Les 9 clients ont le MÊME mot de passe mais des hashs DIFFÉRENTS : c'est l'effet du sel.
-- ---------------------------------------------------------------------
INSERT INTO utilisateur (login, mot_de_passe_hash, role, id_client) VALUES
    ('admin',   '$2a$10$rp1fkCyJr1Zg/u91tIRp8uBiFeez.HOU984MefeIOVVTvoWGQEPNe', 'ADMIN',  NULL),
    ('amine',   '$2a$10$KUWoaEFGNmDJ5B78IFAqN.Adgi6QLsDSeGBkVSP0A8U9c/pTmdLNC', 'CLIENT', 1),
    ('sarra',   '$2a$10$pFq7Vvzi6Pm5pAXYY12cLef05ZIqEoRBMEs9qgYvRWTfsSWQ2/peO', 'CLIENT', 2),
    ('youssef', '$2a$10$atjvIJQygMTxALiIkBu3Du3YqbPDQk9VfB.pmsHqwGz7jXZol14zK', 'CLIENT', 3),
    ('ines',    '$2a$10$mnxmn0V/1Qj/dSpGneUA6.oDqKLpRyaDkBfpDBnsCO2Um3JZCBkwu', 'CLIENT', 4),
    ('karim',   '$2a$10$bxBzRzlftf8AFNF6yCZbmut6GQB5kOB/lvfkCuvnvrnXKq5t4z6im', 'CLIENT', 5),
    ('leila',   '$2a$10$PfrpUunxuaZiishDTHSzvOuSm2lG8Qa4XaKEqPiEsHz.h44DFwF4S', 'CLIENT', 6),
    ('mehdi',   '$2a$10$Zp3P9CtjcjoTR9rtH/7EKeaHxFfEYb97L0K6kYONbpJvBVIBCXRtq', 'CLIENT', 7),
    ('rim',     '$2a$10$IVjskHhp14SQWicfUlRb6.fuwPaHh22UAJxNmxEIF0Fz1un3V3AKC', 'CLIENT', 8),
    ('nour',    '$2a$10$q0HyarYLBTD5HaRirBmoI.97cz6ZLEqNd7qwCrdyMpd3DNPb7wyb2', 'CLIENT', 10);

-- ---------------------------------------------------------------------
--  Opérations (41)
--  Les opérations « d'aujourd'hui » utilisent CURDATE() pour que le scénario
--  du plafond journalier fonctionne quel que soit le jour de la démonstration.
-- ---------------------------------------------------------------------
INSERT INTO operation (type, montant, date_operation, id_compte_source, id_compte_destination, libelle) VALUES
    -- Compte 1 (Amine, courant)
    ('DEPOT',    3000.000, '2026-01-10 09:10:00', 1, NULL, 'Dépôt initial'),
    ('DEPOT',    2500.000, '2026-07-01 08:00:00', 1, NULL, 'Versement salaire juillet'),
    ('RETRAIT',   400.000, '2026-07-10 18:25:00', 1, NULL, 'Retrait DAB'),
    ('DEPOT',    2500.000, '2026-08-01 08:00:00', 1, NULL, 'Versement salaire août'),
    ('VIREMENT',  600.000, '2026-08-03 12:40:00', 1, 7,    'Remboursement prêt Youssef'),
    ('RETRAIT',  1000.000, '2026-09-15 17:05:00', 1, NULL, 'Retrait guichet'),
    ('VIREMENT',  350.000, '2026-10-05 10:00:00', 1, 2,    'Alimentation compte joint'),
    -- Compte 2 (joint Amine + Leila) : solde final -320 pour 400 de découvert
    ('DEPOT',     500.000, '2026-03-12 16:10:00', 2, NULL, 'Dépôt initial compte joint'),
    ('RETRAIT',   600.000, '2026-09-02 11:30:00', 2, NULL, 'Retrait courses rentrée'),
    ('RETRAIT',   570.000, '2026-11-20 19:00:00', 2, NULL, 'Retrait DAB'),
    -- Compte 3 (Amine, épargne) : 1 800 TND sortis aujourd'hui
    ('DEPOT',    6000.000, '2026-01-10 09:20:00', 3, NULL, 'Dépôt initial épargne'),
    ('INTERET',    17.500, '2026-10-31 23:00:00', 3, NULL, 'Intérêts mensuels'),
    ('VIREMENT', 1800.000, TIMESTAMP(CURDATE(), '09:15:00'), 3, 13, 'Avance achat voiture'),
    -- Compte 4 (Amine, bloqué)
    ('DEPOT',    1200.000, '2026-05-05 10:00:00', 4, NULL, 'Dépôt initial'),
    ('RETRAIT',   450.000, '2026-06-20 15:45:00', 4, NULL, 'Retrait guichet'),
    -- Compte 5 (Sarra, courant)
    ('DEPOT',    4000.000, '2026-01-15 10:40:00', 5, NULL, 'Dépôt initial'),
    ('RETRAIT',   800.000, '2026-07-07 13:00:00', 5, NULL, 'Retrait DAB'),
    ('VIREMENT', 1500.000, '2026-08-15 09:00:00', 5, 6,    'Mise en épargne'),
    ('DEPOT',    2200.000, '2026-09-01 08:00:00', 5, NULL, 'Versement salaire septembre'),
    ('RETRAIT',   300.000, TIMESTAMP(CURDATE(), '10:00:00'), 5, NULL, 'Retrait DAB'),
    -- Compte 6 (Sarra, épargne)
    ('DEPOT',   10000.000, '2026-01-15 10:45:00', 6, NULL, 'Dépôt initial épargne'),
    ('INTERET',    38.333, '2026-10-31 23:00:00', 6, NULL, 'Intérêts mensuels'),
    -- Compte 7 (Youssef)
    ('DEPOT',    1800.000, '2026-02-02 11:10:00', 7, NULL, 'Dépôt initial'),
    ('RETRAIT',   700.000, '2026-09-09 16:20:00', 7, NULL, 'Retrait guichet'),
    -- Compte 8 (Ines, sans découvert)
    ('DEPOT',    1500.000, '2026-02-20 14:30:00', 8, NULL, 'Dépôt initial'),
    ('RETRAIT',   520.000, '2026-10-12 12:10:00', 8, NULL, 'Retrait DAB'),
    -- Compte 9 (joint Karim + Rim)
    ('DEPOT',    3000.000, '2026-04-18 10:10:00', 9, NULL, 'Dépôt initial compte joint'),
    ('DEPOT',    1500.000, '2026-08-20 09:30:00', 9, NULL, 'Versement prime'),
    ('VIREMENT', 1000.000, '2026-09-10 14:00:00', 9, 10,   'Épargne familiale'),
    ('RETRAIT',   900.000, '2026-10-02 17:45:00', 9, NULL, 'Retrait guichet'),
    -- Compte 10 (Karim, épargne)
    ('DEPOT',    4000.000, '2026-03-05 10:00:00', 10, NULL, 'Dépôt initial épargne'),
    ('INTERET',    12.500, '2026-10-31 23:00:00', 10, NULL, 'Intérêts mensuels'),
    -- Compte 11 (Mehdi)
    ('DEPOT',     900.000, '2026-04-01 08:45:00', 11, NULL, 'Dépôt initial'),
    ('RETRAIT',   260.000, '2026-11-02 18:30:00', 11, NULL, 'Retrait DAB'),
    -- Compte 12 (Omar, fermé : solde ramené à 0 avant la fermeture)
    ('DEPOT',     400.000, '2026-02-25 13:30:00', 12, NULL, 'Dépôt initial'),
    ('RETRAIT',   400.000, '2026-06-30 11:00:00', 12, NULL, 'Retrait du solde avant clôture'),
    -- Compte 13 (Nour, courant)
    ('DEPOT',    2000.000, '2026-05-07 15:50:00', 13, NULL, 'Dépôt initial'),
    ('RETRAIT',   500.000, '2026-10-20 10:15:00', 13, NULL, 'Retrait guichet'),
    -- Compte 14 (Nour, épargne)
    ('DEPOT',    3000.000, '2026-08-25 09:00:00', 14, NULL, 'Dépôt initial épargne'),
    -- Compte 15 (Leila, courant)
    ('DEPOT',    6000.000, '2026-03-12 16:20:00', 15, NULL, 'Dépôt initial'),
    ('RETRAIT',  1200.000, '2026-10-25 14:00:00', 15, NULL, 'Retrait guichet');

-- ---------------------------------------------------------------------
--  Calcul des soldes à partir de l'historique :
--  solde = crédits (dépôts, intérêts, virements reçus) - débits (retraits, virements émis)
-- ---------------------------------------------------------------------
UPDATE compte c
SET c.solde = (
        SELECT COALESCE(SUM(o.montant), 0) FROM operation o
        WHERE (o.type IN ('DEPOT', 'INTERET') AND o.id_compte_source = c.id)
           OR (o.type = 'VIREMENT' AND o.id_compte_destination = c.id)
    ) - (
        SELECT COALESCE(SUM(o.montant), 0) FROM operation o
        WHERE o.type IN ('RETRAIT', 'VIREMENT') AND o.id_compte_source = c.id
    );
