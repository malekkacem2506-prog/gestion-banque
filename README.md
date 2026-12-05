# Gestion d'une Banque

![Banque preview](banque-thumbnail.png)

Mini-projet de Génie Logiciel — ISITCOM Sousse, Licence 2 (2026-2027)
**Équipe :** Ahmed El Barez · Malek Kacem · Ayoub Babay Rouis

Application de gestion bancaire : clients, agences, comptes courants et épargne
(dont comptes joints), dépôts, retraits, virements, intérêts. Elle a deux espaces,
**administrateur** et **client**, et applique les règles de gestion automatiquement.

Elle existe en **deux versions** qui partagent exactement les mêmes couches service, DAO et modèle :
- **application de bureau** (Swing), la version demandée par l'énoncé ;
- **application web**, à ouvrir dans un navigateur et déployable avec Docker.

**Technologies :** Java 17 · Swing (thème FlatLaf) · JDBC (mysql-connector-j) · MySQL 8 · Maven · JUnit 5 · BCrypt ·
serveur HTTP intégré au JDK (`com.sun.net.httpserver`, sans framework) · Docker

## Essayer en ligne

L'application web est déployée sur Railway : **<https://gestion-banque-production.up.railway.app>**

<img src="livrables/QR_Code_Application.png" alt="QR code vers l'application en ligne" width="180">

Scannez le QR code avec un téléphone, puis connectez-vous avec `amine` / `Client@123` (client)
ou `admin` / `Admin@123` (administrateur). Les données sont celles de la démonstration.

---

## 1. Prérequis

| Outil | Version | Vérification |
|---|---|---|
| JDK | 17 ou plus | `java -version` |
| Maven | 3.8 ou plus | `mvn -version` |
| MySQL Server | 8.x | `mysql --version` |

### Installation sous Ubuntu / Debian
```bash
sudo apt update
sudo apt install -y openjdk-17-jdk maven mysql-server
sudo systemctl enable --now mysql
```

### Installation sous Windows
Voir le guide pas à pas : [section 5, Utilisation sous Windows](#5-utilisation-sous-windows-pas-à-pas).

---

## 2. Création de la base de données

### 2.1 Créer un utilisateur MySQL dédié (une seule fois)
```bash
sudo mysql            # Windows : mysql -u root -p
```
```sql
CREATE USER 'banque_user'@'localhost' IDENTIFIED BY 'choisir_un_mot_de_passe';
GRANT ALL PRIVILEGES ON banque_db.* TO 'banque_user'@'localhost';
FLUSH PRIVILEGES;
EXIT;
```

### 2.2 Exécuter les scripts (depuis la racine du projet)
```bash
mysql -u banque_user -p < sql/creation_base.sql     # crée (ou recrée) la base banque_db et ses 6 tables
mysql -u banque_user -p < sql/donnees_test.sql      # insère les données de démonstration
```
⚠️ `creation_base.sql` supprime puis recrée la base : relancez les deux scripts pour revenir aux
données de démonstration d'origine.

---

## 3. Configuration : `db.properties`

Copier le modèle puis renseigner votre mot de passe MySQL :
```bash
cp db.properties.example db.properties          # Windows : copy db.properties.example db.properties
```
```properties
db.url=jdbc:mysql://localhost:3306/banque_db?useSSL=false&allowPublicKeyRetrieval=true
db.utilisateur=banque_user
db.mot_de_passe=VOTRE_MOT_DE_PASSE
```
`db.properties` est listé dans `.gitignore` : **le mot de passe n'est jamais publié sur Git**.
Le fichier est lu dans le dossier courant : lancez l'application depuis la racine du projet.

---

## 4. Lancer l'application

```bash
mvn compile exec:java              # lancement direct
```
ou, pour produire un JAR autonome :
```bash
mvn package                        # compile, teste et crée target/gestion-banque.jar
java -jar target/gestion-banque.jar
```

### Version web (dans le navigateur)
```bash
java -jar target/gestion-banque.jar --web      # ou : mvn compile exec:java -Dexec.args=--web
```
Ouvrir ensuite **http://localhost:8080**. Le port se change avec la variable `PORT`
(ex. `PORT=9000 java -jar target/gestion-banque.jar --web`).

### Déploiement avec Docker (base MySQL + site web, sans rien installer d'autre)
```bash
DB_PASSWORD=choisissez_un_mot_de_passe docker compose up --build
```
Docker crée la base, charge le schéma et les données de démonstration, puis démarre le site sur
**http://localhost:8080**. Le mot de passe n'est écrit dans aucun fichier du dépôt : il vient de la
variable `DB_PASSWORD`. Pour tout arrêter et effacer la base : `docker compose down -v`.

Sur un hébergeur (Render, Railway, un VPS…), le conteneur se configure avec les variables
d'environnement `DB_URL`, `DB_USER`, `DB_PASSWORD` et `PORT` : elles remplacent `db.properties`.

### Comptes de démonstration
| Login | Mot de passe | Rôle |
|---|---|---|
| `admin` | `Admin@123` | Administrateur |
| `amine` | `Client@123` | Client : 4 comptes, prévus pour la démonstration des règles |
| `sarra`, `youssef`, `ines`, `karim`, `leila`, `mehdi`, `rim`, `nour` | `Client@123` | Clients |

### Scénarios de démonstration (connecté en tant que `amine`)
| Action | Résultat attendu |
|---|---|
| Virement de 300 TND de **SOU-000001** vers SOU-000013 | ✅ accepté |
| Virement de 100 TND de **SOU-000002** (solde −320, découvert 400) | ❌ découvert dépassé (règle 1) |
| Virement de 300 TND de **SOU-000003** (1 800 TND déjà virés aujourd'hui) | ❌ plafond journalier (règle 2) |
| Virement depuis **SOU-000004** | ❌ compte bloqué (règle 4) |
| Connexion avec `' OR 1=1 --` | ❌ « Identifiants incorrects » |

---

## 5. Utilisation sous Windows (pas à pas)

Toutes les commandes ci-dessous se tapent dans l'**Invite de commandes** (`cmd`), pas dans
PowerShell : PowerShell n'accepte pas le symbole `<` utilisé à l'étape 4.

### Étape 1 : installer les outils (une seule fois)
1. **Java 17** : <https://adoptium.net>. Pendant l'installation, cocher **« Set JAVA_HOME »**.
2. **Maven** : <https://maven.apache.org/download.cgi>, télécharger le « Binary zip archive »
   et le décompresser dans `C:\maven`.
3. **MySQL 8** : <https://dev.mysql.com/downloads/installer/>, installer **MySQL Server**.
   Noter le mot de passe de l'utilisateur `root` choisi pendant l'installation.
4. **Git** : <https://git-scm.com/download/win>.
5. Ajouter Maven et MySQL au `Path` : menu Démarrer → taper « variables d'environnement » →
   **Variables d'environnement** → **Path** → **Modifier** → **Nouveau**, puis ajouter :
   - `C:\maven\bin`
   - `C:\Program Files\MySQL\MySQL Server 8.0\bin`
6. Fermer puis rouvrir l'Invite de commandes, et vérifier :
   ```cmd
   java -version
   mvn -version
   mysql --version
   ```

### Étape 2 : récupérer le projet
```cmd
git clone https://github.com/malekkacem2506-prog/gestion-banque.git
cd gestion-banque
```

### Étape 3 : créer l'utilisateur MySQL (une seule fois)
```cmd
mysql -u root -p
```
```sql
CREATE USER 'banque_user'@'localhost' IDENTIFIED BY 'choisir_un_mot_de_passe';
GRANT ALL PRIVILEGES ON banque_db.* TO 'banque_user'@'localhost';
FLUSH PRIVILEGES;
EXIT;
```

### Étape 4 : créer la base et les données de démonstration
```cmd
mysql -u banque_user -p < sql\creation_base.sql
mysql -u banque_user -p < sql\donnees_test.sql
```

### Étape 5 : créer le fichier `db.properties`
```cmd
copy db.properties.example db.properties
notepad db.properties
```
Remplacer `VOTRE_MOT_DE_PASSE` par le mot de passe choisi à l'étape 3, puis enregistrer.
Ce fichier n'est jamais envoyé sur GitHub.

### Étape 6 : construire le programme (une seule fois, puis après chaque modification du code)
```cmd
mvn package
```
Cette commande lance aussi les 66 tests : la base doit donc déjà exister (étapes 3 et 4).
Elle crée le fichier `target\gestion-banque.jar`.

### Étape 7 : lancer l'application
Toujours depuis le dossier `gestion-banque` :

| Version | Commande | Ensuite |
|---|---|---|
| Application de bureau | `java -jar target\gestion-banque.jar` | La fenêtre de connexion s'ouvre |
| Application web | `java -jar target\gestion-banque.jar --web` | Ouvrir **http://localhost:8080** dans le navigateur. Laisser la fenêtre `cmd` ouverte ; **Ctrl + C** arrête le serveur |

Se connecter avec `admin` / `Admin@123` (administrateur) ou `amine` / `Client@123` (client).

### Problèmes fréquents sous Windows
| Problème | Solution |
|---|---|
| `'mysql' n'est pas reconnu en tant que commande interne…` | Le dossier `bin` de MySQL n'est pas dans le `Path` (étape 1.5). Rouvrir `cmd` après l'avoir ajouté. |
| `'mvn' n'est pas reconnu…` | Même chose avec `C:\maven\bin`. |
| `Communications link failure` | MySQL est arrêté : `Win + R` → `services.msc` → **MySQL80** → **Démarrer**. |
| `Fichier db.properties introuvable` | Lancer la commande depuis le dossier `gestion-banque`. |
| Le port 8080 est déjà pris | `set PORT=9000` puis `java -jar target\gestion-banque.jar --web`, et ouvrir http://localhost:9000. |
| Remettre les données de démonstration à zéro | Relancer les deux commandes de l'étape 4. |

---

## 6. Tests automatisés

```bash
mvn test
```
66 tests JUnit 5 : une classe par règle de gestion (`RegleDecouvertTest`, `PlafondJournalierTest`,
`VirementAtomiqueTest`, `StatutCompteTest`, `InteretsEpargneTest`), la sécurité
(`SecuriteAuthentificationTest`), le CRUD des DAO et les validations. Les tests créent leurs propres
données puis les suppriment. Sans MySQL, les tests qui en ont besoin sont **ignorés**.

---

## 7. Fonctionnalités

**Administrateur :** CRUD clients (recherche par nom, CIN, email), agences et utilisateurs ;
ouverture de comptes (simples ou joints) ; gestion des titulaires ; dépôt, retrait et virement au
guichet ; blocage, déblocage et fermeture de comptes ; versement des intérêts ; consultation et
filtrage de toutes les opérations ; statistiques.

**Client :** consultation de **ses** comptes et soldes ; historique filtrable (période, type,
montant, compte) ; virements depuis ses comptes ; modification de ses coordonnées ; changement de mot
de passe.

**Règles de gestion** (dans `com.banque.service.OperationService` et `CompteService`) :
1. Solde et découvert autorisé ;
2. Plafond journalier de 2 000 TND (retraits + virements émis) ;
3. Virement atomique (transaction JDBC `commit` / `rollback`) ;
4. Aucune opération sur un compte bloqué ou fermé ; fermeture seulement à solde nul ;
5. Intérêts mensuels des comptes épargne (solde × taux / 12), au plus une fois par mois.

---

## 8. Documentation

| Document | Contenu |
|---|---|
| [docs/fiche_cadrage.md](docs/fiche_cadrage.md) | Fiche de cadrage validée |
| [docs/modele_relationnel.md](docs/modele_relationnel.md) | MLD, dictionnaire des données, choix ON DELETE |
| [docs/architecture.md](docs/architecture.md) | Couches, patrons, choix techniques (dont Swing vs JavaFX) |
| [docs/securite.md](docs/securite.md) | Injection SQL et hachage des mots de passe |
| [docs/uml/](docs/uml/) | Diagrammes PlantUML : cas d'utilisation, classes, séquence « virement » |
| [docs/soutenance.md](docs/soutenance.md) | Plan de présentation, script vidéo, questions probables |
| [docs/quiz_revision.md](docs/quiz_revision.md) | Quiz de révision par phase, avec réponses |

Les diagrammes `.puml` s'affichent avec l'extension « PlantUML » de VS Code / IntelliJ, ou sur
<https://www.plantuml.com/plantuml> (copier-coller le contenu du fichier).

---

## 9. Dépannage

| Problème | Solution |
|---|---|
| Web : `Address already in use` | Le port 8080 est déjà pris : `PORT=9000 java -jar target/gestion-banque.jar --web`, puis http://localhost:9000 |
| `Fichier db.properties introuvable` | Lancer depuis la racine du projet ; copier `db.properties.example`. |
| `Access denied for user 'banque_user'` | Mot de passe incorrect dans `db.properties`, ou utilisateur non créé (§ 2.1). |
| `Communications link failure` | MySQL n'est pas démarré : `sudo systemctl start mysql`. |
| `Unknown database 'banque_db'` | Exécuter `sql/creation_base.sql`. |
| `Public Key Retrieval is not allowed` | Vérifier `allowPublicKeyRetrieval=true` dans l'URL. |

---

## License

Released under the [MIT License](LICENSE.txt). You are free to use, modify and
share this project, as long as the copyright notice is kept.

## Authors

Developed as a team project at ISITCom Sousse by Malek Kacem Salem,
Ahmed El Barez and Ayoub Babay Rouis. Built with the assistance of Claude Code.

## Notes

This is an educational project. All data in the database and in the live
demo is demo data only. Third-party libraries (for example the MySQL
connector, JUnit and bcrypt) remain under their own licenses.
