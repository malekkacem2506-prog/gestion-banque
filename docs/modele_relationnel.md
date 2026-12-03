# Modèle relationnel (MLD) — Gestion d'une Banque

Convention : **clé primaire soulignée**, `#clé_étrangère` précédée d'un dièse.

```
AGENCE           (_id_, code, nom, ville)
CLIENT           (_id_, cin, nom, prenom, email, telephone, adresse, date_naissance, date_creation)
COMPTE           (_id_, numero, type, solde, decouvert_autorise, taux_interet, statut, date_ouverture, #id_agence)
TITULAIRE_COMPTE (_#id_client_, _#id_compte_)
OPERATION        (_id_, type, montant, date_operation, #id_compte_source, #id_compte_destination, libelle)
UTILISATEUR      (_id_, login, mot_de_passe_hash, role, #id_client)
```

## 1. Relations entre les tables

| Relation | Cardinalités | Réalisation |
|---|---|---|
| Agence — Compte | **1:N** (une agence gère plusieurs comptes ; un compte appartient à une seule agence) | clé étrangère `compte.id_agence` |
| Client — Compte | **N:M** (un client a plusieurs comptes ; un compte **joint** a plusieurs titulaires) | table d'association `titulaire_compte` |
| Compte — Opération (source) | **1:N** | `operation.id_compte_source` (NOT NULL) |
| Compte — Opération (destination) | **1:N**, facultative | `operation.id_compte_destination` (NULL sauf virement) |
| Client — Utilisateur | **1:0..1** (un client a au plus un accès ; un admin n'a pas de fiche client) | `utilisateur.id_client` NULL + UNIQUE |

**Pourquoi une table `titulaire_compte` ?** Une relation N:M ne peut pas être représentée par
une simple clé étrangère. Une colonne `compte.id_client` n'autoriserait qu'un titulaire par compte,
donc pas de compte joint. Une colonne `client.id_compte` n'autoriserait qu'un compte par client.
La table d'association contient une ligne par couple (client, compte), et sa clé primaire composée
`(id_client, id_compte)` interdit les doublons.

## 2. Dictionnaire des données

### AGENCE
| Colonne | Type | Contraintes |
|---|---|---|
| id | INT | PK, AUTO_INCREMENT |
| code | VARCHAR(10) | NOT NULL, UNIQUE |
| nom | VARCHAR(100) | NOT NULL |
| ville | VARCHAR(50) | NOT NULL |

### CLIENT
| Colonne | Type | Contraintes |
|---|---|---|
| id | INT | PK, AUTO_INCREMENT |
| cin | CHAR(8) | NOT NULL, UNIQUE, CHECK 8 chiffres |
| nom, prenom | VARCHAR(50) | NOT NULL |
| email | VARCHAR(100) | NOT NULL, UNIQUE, CHECK format minimal |
| telephone | VARCHAR(8) | NOT NULL, CHECK 8 chiffres |
| adresse | VARCHAR(200) | facultatif |
| date_naissance | DATE | NOT NULL (majorité vérifiée en Java) |
| date_creation | DATETIME | NOT NULL, DEFAULT CURRENT_TIMESTAMP |

### COMPTE
| Colonne | Type | Contraintes |
|---|---|---|
| id | INT | PK |
| numero | VARCHAR(20) | NOT NULL, UNIQUE (ex. `SOU-000001`) |
| type | ENUM('COURANT','EPARGNE') | NOT NULL |
| solde | DECIMAL(15,3) | NOT NULL, CHECK `solde >= -decouvert_autorise` |
| decouvert_autorise | DECIMAL(15,3) | NOT NULL, ≥ 0, = 0 pour un compte épargne |
| taux_interet | DECIMAL(5,4) | NOT NULL, entre 0 et 1, = 0 pour un compte courant |
| statut | ENUM('ACTIF','BLOQUE','FERME') | NOT NULL, CHECK `statut <> 'FERME' OR solde = 0` |
| date_ouverture | DATE | NOT NULL |
| id_agence | INT | FK → agence(id) ON DELETE RESTRICT |

### TITULAIRE_COMPTE
| Colonne | Type | Contraintes |
|---|---|---|
| id_client | INT | PK, FK → client(id) **ON DELETE RESTRICT** |
| id_compte | INT | PK, FK → compte(id) **ON DELETE CASCADE** |

### OPERATION
| Colonne | Type | Contraintes |
|---|---|---|
| id | INT | PK |
| type | ENUM('DEPOT','RETRAIT','VIREMENT','INTERET') | NOT NULL |
| montant | DECIMAL(15,3) | NOT NULL, CHECK > 0 |
| date_operation | DATETIME | NOT NULL |
| id_compte_source | INT | NOT NULL, FK → compte(id) RESTRICT |
| id_compte_destination | INT | NULL, FK → compte(id) RESTRICT ; CHECK : renseignée et différente de la source **si et seulement si** type = VIREMENT |
| libelle | VARCHAR(150) | facultatif |

Index `(id_compte_source, date_operation)` : accélère le calcul du plafond journalier.

### UTILISATEUR
| Colonne | Type | Contraintes |
|---|---|---|
| id | INT | PK |
| login | VARCHAR(50) | NOT NULL, UNIQUE |
| mot_de_passe_hash | CHAR(60) | NOT NULL (hash BCrypt, jamais le mot de passe) |
| role | ENUM('ADMIN','CLIENT') | NOT NULL |
| id_client | INT | NULL, UNIQUE, FK → client(id) ON DELETE CASCADE |

## 3. Justification des règles ON DELETE

| Clé étrangère | Règle | Raison |
|---|---|---|
| compte → agence | RESTRICT | On ne supprime pas une agence qui gère encore des comptes. |
| titulaire_compte → client | RESTRICT | On ne supprime pas un client encore titulaire d'un compte. |
| titulaire_compte → compte | CASCADE | Si un compte (sans historique) est supprimé, ses liens n'ont plus de sens. |
| operation → compte | RESTRICT | **L'historique bancaire ne s'efface jamais** : un compte avec opérations est fermé, pas supprimé. |
| utilisateur → client | CASCADE | Si la fiche client disparaît, son accès à l'application aussi. |

## 4. Écarts par rapport au schéma proposé dans l'énoncé (et pourquoi)

1. **Type `INTERET` ajouté** à `operation.type` : les intérêts versés par la banque ne sont pas des
   dépôts du client. Ce type distinct permet de les repérer dans l'historique et les statistiques,
   et d'empêcher un double versement dans le même mois.
2. **Contraintes CHECK supplémentaires** (solde minimum, compte fermé à solde nul, cohérence
   virement/destination, formats CIN et téléphone). Les règles sont appliquées dans la couche
   service, et la base sert de **deuxième ligne de défense** si un bug ou un script SQL tentait
   d'enregistrer une donnée incohérente.
3. **`UNIQUE(id_client)` sur `utilisateur`** : un client a au plus un login.
4. La cohérence « ADMIN ⇒ id_client NULL, CLIENT ⇒ id_client renseigné » est vérifiée en Java :
   MySQL interdit un CHECK sur une colonne qui porte une action `ON DELETE CASCADE`.
