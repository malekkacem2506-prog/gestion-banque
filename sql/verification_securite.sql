-- =====================================================================
--  Gestion d'une Banque — Vérifications de sécurité (pour la démonstration)
--      mysql -u banque_user -p -t < sql/verification_securite.sql
-- =====================================================================

USE banque_db;

-- 1) Les mots de passe ne sont PAS lisibles : seule l'empreinte BCrypt est stockée.
--    Les 9 clients ont le même mot de passe (Client@123) mais des hashs tous différents (sel aléatoire).
SELECT login, role, mot_de_passe_hash, LENGTH(mot_de_passe_hash) AS longueur
FROM utilisateur
ORDER BY role, login;

-- 2) Aucun hash identique, même pour des mots de passe identiques.
SELECT COUNT(*) AS nb_utilisateurs, COUNT(DISTINCT mot_de_passe_hash) AS nb_hashs_differents
FROM utilisateur;

-- 3) Pourquoi l'injection SQL échouerait SANS requête préparée :
--    si le programme concaténait la saisie, la requête deviendrait
--      SELECT * FROM utilisateur WHERE login = '' OR 1=1 --' AND ...
--    et retournerait TOUS les utilisateurs (1=1 est toujours vrai, -- met le reste en commentaire) :
SELECT login, role FROM utilisateur WHERE login = '' OR 1=1;

-- 4) Avec une requête préparée, la saisie est une simple VALEUR : MySQL cherche un login
--    qui vaut littéralement « ' OR 1=1 -- ». Il n'en existe aucun → 0 ligne → « Identifiants incorrects ».
PREPARE recherche_login FROM 'SELECT login, role FROM utilisateur WHERE login = ?';
SET @saisie = ''' OR 1=1 --';
EXECUTE recherche_login USING @saisie;
DEALLOCATE PREPARE recherche_login;
SELECT 'La requête préparée ci-dessus ne retourne aucune ligne.' AS resultat;
