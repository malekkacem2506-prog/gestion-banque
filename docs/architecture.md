# Architecture et choix techniques

## 1. Vue d'ensemble : architecture en couches

```
┌──────────────────────────────────────────────────────────┐
│  com.banque.vue      Fenêtres et panneaux Swing          │  affiche, saisit, contrôle le format
│                      (aucun SQL, aucune règle métier)    │
└───────────────▲──────────────────────────┬───────────────┘
                │ résultats / exceptions   │ appels de méthodes
┌───────────────┴──────────────────────────▼───────────────┐
│  com.banque.service  Logique métier et règles de gestion │  découvert, plafond, transaction,
│                      RegleMetierException                │  statut, intérêts, droits d'accès
└───────────────▲──────────────────────────┬───────────────┘
                │ objets du modèle         │
┌───────────────┴──────────────────────────▼───────────────┐
│  com.banque.dao      Interfaces + implémentations JDBC   │  SEULE couche qui contient du SQL
│                      (une par table)                     │  (toujours en PreparedStatement)
└───────────────▲──────────────────────────┬───────────────┘
                │                          │ JDBC
┌───────────────┴──────────┐     ┌─────────▼───────────────┐
│ com.banque.util          │     │       MySQL 8           │
│ ConnexionBD (singleton), │     │       banque_db         │
│ MotDePasseUtil, …        │     └─────────────────────────┘
└──────────────────────────┘
        com.banque.modele : entités (POJO) partagées par toutes les couches
```

**Règle de dépendance :** chaque couche n'appelle que la couche juste en dessous. La vue ne connaît
pas les DAO, et les DAO ne connaissent pas la vue.

| Package | Contenu | Exemples |
|---|---|---|
| `com.banque.modele` | Entités (une classe par table) et énumérations | `Client`, `Compte`, `Operation`, `TypeCompte` |
| `com.banque.dao` | Interface générique `Dao<T>`, une interface et une classe JDBC par table | `CompteDao`, `CompteDaoJdbc` |
| `com.banque.service` | Règles de gestion, transactions, contrôle des droits | `OperationService`, `CompteService` |
| `com.banque.vue` | Interface graphique Swing | `FenetreConnexion`, `PanneauComptes` |
| `com.banque.util` | Outils techniques transverses | `ConnexionBD`, `MotDePasseUtil`, `ValidationUtil` |

### Avantages de ce découpage
- **Lisibilité** : pour savoir où est calculé le plafond journalier, il suffit d'ouvrir
  `OperationService`.
- **Testabilité** : les règles sont testées avec JUnit sans ouvrir de fenêtre.
- **Évolutivité** : on pourrait remplacer Swing par une interface web sans toucher aux services,
  ou MySQL par PostgreSQL en ne réécrivant que les DAO (grâce aux interfaces).
- **Travail en équipe** : chaque membre peut travailler sur une couche différente.

## 2. Patrons de conception utilisés

| Patron | Où | Pourquoi |
|---|---|---|
| **Singleton** | `ConnexionBD` | Une seule connexion partagée ; indispensable pour que plusieurs DAO participent à la même transaction. |
| **DAO** (Data Access Object) | package `dao` | Isoler tout le SQL dans des classes dédiées. |
| **Interface + implémentation** | `CompteDao` / `CompteDaoJdbc` | Les services dépendent de l'interface, pas de JDBC. |
| **Template** (méthodes communes) | `DaoJdbcBase` | Le code répétitif (préparer, exécuter, lire) est écrit une seule fois. |
| **Exception métier** | `RegleMetierException` | Séparer les refus « normaux » (règles) des pannes techniques (`ErreurTechniqueException`). |

## 3. Choix techniques

### Java 17 (LTS)
Version à support long terme exigée par l'énoncé. Le projet utilise quelques nouveautés lisibles :
les *text blocks* (`"""…"""`) pour écrire le SQL sur plusieurs lignes, le `switch` avec flèches, et le
*pattern matching* `instanceof`. Le projet compile en Java 17 et fonctionne aussi avec Java 21.

### JDBC « pur » (mysql-connector-j), sans Hibernate
- JDBC est l'API standard de Java pour les bases relationnelles, incluse dans le JDK.
- Sans framework, chaque requête SQL est **visible et explicable** (exigence pédagogique).
- Il permet de montrer concrètement les **transactions** (`setAutoCommit(false)`, `commit`,
  `rollback`) et les **requêtes préparées**.

### MySQL 8
SGBD imposé. Il apporte ce dont le projet a besoin : moteur **InnoDB** (transactions ACID et clés
étrangères), contraintes **CHECK** (appliquées depuis MySQL 8.0.16), types `ENUM` et
`DECIMAL`, jeu de caractères `utf8mb4` pour les accents.

### DECIMAL / BigDecimal pour l'argent
Un `double` stocke les nombres en binaire : `0.1 + 0.2` donne `0.30000000000000004`. Pour de
l'argent, ces erreurs d'arrondi sont inacceptables. `DECIMAL(15,3)` en base et `BigDecimal` en Java
sont exacts au millime près (1 TND = 1000 millimes, d'où 3 décimales).

### Maven
Il télécharge les dépendances (pilote MySQL, jBCrypt, JUnit), compile, lance les tests et produit un
JAR exécutable (`mvn package` → `target/gestion-banque.jar`) avec une seule commande, sur n'importe
quelle machine.

### Interface : Java Swing plutôt que JavaFX
| Critère | Swing | JavaFX |
|---|---|---|
| Installation | **Inclus dans le JDK**, rien à installer | SDK séparé depuis Java 11 (OpenJFX) |
| Configuration | Aucune | Modules (`--module-path`, `--add-modules`) ou plugin Maven dédié |
| Accepté par l'énoncé | Oui | Oui |
| Composants nécessaires (JTable triable, formulaires, dialogues) | Tous disponibles | Tous disponibles |

**Décision : Swing.** JavaFX n'est plus livré avec le JDK depuis Java 11. Il faudrait donc
installer un SDK séparé et configurer les modules sur chaque machine (celles du groupe et celle de
la soutenance), ce qui crée un risque de panne le jour J pour aucun bénéfice fonctionnel ici.
Swing fournit tout ce dont le projet a besoin (`JTable` avec tri par colonne, `JTabbedPane`,
`JOptionPane` pour les confirmations) et fonctionne partout où Java est installé.

**Apparence moderne : FlatLaf.** Le thème par défaut de Swing paraît daté. Le projet utilise
**FlatLaf** (dépendance Maven `com.formdev:flatlaf`), un *look and feel* pour Swing : ce n'est pas
un autre framework, le code reste du Swing standard (`JFrame`, `JTable`…), seule l'apparence change
(coins arrondis, couleur d'accent, tableaux aérés, navigation latérale). Les couleurs sont les
mêmes que celles de la version web (indigo `#4f46e5`). Si FlatLaf était absent, l'application se
rabattrait sur le thème Nimbus, inclus dans le JDK.

### JUnit 5
66 tests automatisés : une classe par règle de gestion, plus des tests de sécurité, de CRUD et de
validation. Les tests créent leurs propres données et les suppriment ensuite : ils ne modifient
jamais les données de démonstration. Si MySQL n'est pas disponible, ils sont ignorés au lieu
d'échouer.

## 4. Gestion des erreurs

```
Saisie invalide (vue)          → message immédiat, rien n'est envoyé au service
Règle métier violée (service)  → RegleMetierException  → boîte « Opération refusée » (avertissement)
Problème technique (DAO/BD)    → SQLException → ErreurTechniqueException → boîte « Erreur technique »
```
Toutes les actions de la vue passent par `OutilsVue.executer(...)`, le seul endroit qui transforme
une exception en message pour l'utilisateur.

## 5. Transactions

Les opérations qui modifient plusieurs lignes sont exécutées dans une transaction JDBC :

| Opération | Requêtes regroupées |
|---|---|
| Virement | débit source + crédit destination + INSERT opération |
| Dépôt / retrait | mise à jour du solde + INSERT opération |
| Ouverture de compte | INSERT compte + INSERT titulaire(s) |
| Création d'un client avec accès | INSERT client + INSERT utilisateur |
| Versement des intérêts | pour chaque compte épargne : crédit + INSERT opération |

Cela fonctionne parce que **tous les DAO partagent la même connexion** (singleton). Une
transaction est propre à une connexion : si chaque DAO ouvrait la sienne, le `rollback` ne
pourrait pas annuler les requêtes des autres.

## 6. Deux interfaces pour un même cœur : Swing et web

La version web a été ajoutée **sans modifier une seule ligne** des couches service, DAO et modèle :
seul un nouveau package de présentation, `com.banque.web`, a été écrit. C'est la meilleure preuve
que le découpage en couches fonctionne.

```
        vue (Swing)          web (navigateur)
              \                 /
               └──> service <──┘      règles de gestion, transactions
                       │
                      dao             SQL (PreparedStatement)
                       │
                     MySQL
```

| Classe (`com.banque.web`) | Rôle |
|---|---|
| `ServeurWeb` | Démarre le serveur HTTP inclus dans le JDK (`com.sun.net.httpserver`), sans framework. |
| `Routeur` | Associe chaque adresse à une action et contrôle les droits (admin / client) en un seul endroit. |
| `Requete` | Lit les paramètres et le cookie de session, répond par une page ou une redirection. |
| `Sessions` | Mémorise qui est connecté (identifiant aléatoire, expiration après 30 min). |
| `Html` | Gabarit commun des pages, tableaux et formulaires ; échappe toutes les données (anti-XSS). |
| `PagesConnexion`, `PagesClient`, `PagesAdmin…`, `VueOperations` | Les pages, qui appellent uniquement la couche service. |

Les requêtes sont traitées **une par une**, car toute l'application partage une seule connexion
JDBC (singleton) : deux transactions en parallèle sur la même connexion se mélangeraient. Pour un
vrai site à fort trafic, on utiliserait un *pool* de connexions (une connexion par requête).

La configuration de la base vient de `db.properties` ou, sur un serveur, des variables
d'environnement `DB_URL`, `DB_USER`, `DB_PASSWORD`. Le `Dockerfile` et le `docker-compose.yml`
permettent de lancer la base et le site en une commande.

## 7. Arborescence du projet

```
├── pom.xml                       configuration Maven
├── db.properties.example         modèle de configuration (db.properties est ignoré par Git)
├── sql/
│   ├── creation_base.sql         schéma (6 tables, contraintes)
│   ├── donnees_test.sql          jeu de données de démonstration
│   ├── verification_securite.sql requêtes pour la démonstration sécurité
│   └── droits_docker.sql         droits de banque_user (utilisé par docker-compose)
├── src/main/java/com/banque/
│   ├── Application.java          point d'entrée (Swing, ou web avec --web)
│   ├── modele/  dao/  service/  vue/  web/  util/
├── src/main/resources/web/       style.css et tri.js de la version web
├── Dockerfile, docker-compose.yml  déploiement de la version web
├── src/test/java/com/banque/     tests JUnit 5
└── docs/                         documentation (UML, MLD, architecture, sécurité, soutenance)
```
