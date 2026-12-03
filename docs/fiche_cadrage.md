# Fiche de cadrage — Gestion d'une Banque

**Module :** Génie Logiciel — Mini-projet
**Établissement :** ISITCOM Sousse — Licence 2
**Année universitaire :** 2026-2027

**Membres du groupe :**
1. Ahmed El Barez
2. Malek Kacem
3. Ayoub Babay Rouis

**Encadrant(e) :** _Nom de l'enseignant(e)_

---

## 1. Problématique

Une petite banque gère encore ses clients, ses comptes et ses opérations de façon dispersée
(registres papier, fichiers Excel). Cela entraîne des erreurs de solde, des virements
incohérents (un compte débité sans que l'autre soit crédité), aucun contrôle automatique
des découverts ni des plafonds, et aucun espace où le client peut consulter ses comptes.

**Question :** comment fournir une application fiable qui centralise les données bancaires,
applique automatiquement les règles de gestion et sépare les droits de l'agent et du client ?

## 2. Objectifs

- Centraliser clients, agences, comptes et opérations dans une base **MySQL 8**.
- Proposer deux espaces : **Administrateur** (agent bancaire) et **Client**.
- Effectuer dépôts, retraits et virements en respectant les **règles métier**.
- Garantir la **cohérence des données** (transactions JDBC) et la **sécurité**
  (requêtes préparées contre l'injection SQL, mots de passe hachés avec BCrypt).
- Offrir recherche, filtres et tris sur les clients, comptes et opérations.

**Choix techniques :** Java 17+, JDBC (mysql-connector-j), MySQL 8, Maven, interface Swing,
architecture en couches (modèle / DAO / service / vue / util).

## 3. Acteurs

| Acteur | Droits principaux |
|---|---|
| **Administrateur** (agent bancaire) | Gestion complète des clients, comptes, agences et utilisateurs ; blocage/déblocage de comptes ; consultation de toutes les opérations ; statistiques ; versement des intérêts. |
| **Client** | Connexion ; consultation de **ses** comptes, soldes et historique ; virements depuis ses comptes ; modification de ses coordonnées. |

## 4. Entités principales

| Entité | Description | Relations |
|---|---|---|
| **Client** | Personne physique (CIN, nom, prénom, email, téléphone…) | N:M avec Compte |
| **Agence** | Agence bancaire (code, nom, ville) | 1:N avec Compte |
| **Compte** | Compte COURANT ou EPARGNE (numéro, solde, découvert, taux, statut) | appartient à 1 agence |
| **TitulaireCompte** | Table d'association Client ↔ Compte (comptes joints) | relie Client et Compte |
| **Operation** | Dépôt, retrait ou virement (montant, date, libellé) | 1 compte source (N:1), 1 compte destination facultatif |
| **Utilisateur** | Compte de connexion (login, hash du mot de passe, rôle) | lié à 0 ou 1 client |

→ **6 tables** au total, dont une relation **1:N** (Agence–Compte, Compte–Opération)
et une relation **N:M** (Client–Compte via `titulaire_compte`).

## 5. Les 3 règles métier clés

1. **Solde et découvert autorisé** : un retrait ou un virement est refusé si le solde
   devient inférieur à `−découvert autorisé` (compte COURANT) ou à `0` (compte EPARGNE).
2. **Plafond journalier** : le total des retraits et virements sortants d'un compte sur une
   même journée ne peut pas dépasser **2 000 TND**.
3. **Virement atomique** : un virement débite le compte source et crédite le compte
   destination dans **une seule transaction**. En cas d'erreur, rien n'est modifié (rollback).

*Règles complémentaires :* aucune opération sur un compte BLOQUE ou FERME ; un compte ne
peut être fermé que si son solde vaut exactement 0 ; calcul mensuel des intérêts des
comptes épargne (`solde × taux / 12`).

## 6. Livrables prévus

Scripts SQL (schéma + données de test), application Java Swing, tests JUnit 5 des règles
métier, diagrammes UML (cas d'utilisation, classes, séquence « virement »), modèle relationnel,
documentation d'architecture et de sécurité, rapport et support de soutenance.
