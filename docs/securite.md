# Sécurité de l'application

L'énoncé ne l'exige pas, mais une application bancaire doit se protéger contre les deux attaques
les plus courantes : **l'injection SQL** et **le vol de mots de passe** en cas de fuite de la base.

---

## 1. Injection SQL

### Qu'est-ce que c'est ?
L'injection SQL consiste à taper, dans un champ de saisie, du texte qui sera interprété **comme du
code SQL** par la base de données.

Imaginons un programme naïf qui construit sa requête en collant la saisie dans le texte SQL :

```java
// ⚠️ CODE VULNÉRABLE — n'existe PAS dans le projet
String sql = "SELECT * FROM utilisateur WHERE login = '" + login + "'";
```

Si l'attaquant tape comme login : `' OR 1=1 --`

la requête envoyée à MySQL devient :

```sql
SELECT * FROM utilisateur WHERE login = '' OR 1=1 --'
```

- `'` ferme la chaîne de caractères ;
- `OR 1=1` est **toujours vrai** : la condition est remplie pour toutes les lignes ;
- `--` transforme la fin de la requête en commentaire.

Résultat : la requête retourne **tous** les utilisateurs, et l'attaquant entre sans connaître aucun
mot de passe. Avec d'autres saisies, il pourrait aussi lire ou supprimer des données
(`'; DROP TABLE client; --`).

### Comment le projet s'en protège : `PreparedStatement`
**Toutes** les requêtes du projet sont des requêtes préparées. Les valeurs sont remplacées par
des `?` :

```java
// UtilisateurDaoJdbc.trouverParLogin()
String sql = "SELECT … FROM utilisateur WHERE login = ?";
PreparedStatement ps = connexion.prepareStatement(sql);
ps.setString(1, login);          // la saisie est transmise SÉPARÉMENT
```

**Pourquoi c'est efficace :** le texte SQL est envoyé et analysé par MySQL **avant** de connaître
les valeurs. La structure de la requête est donc figée. Ensuite, la saisie est transmise comme une
simple **donnée**. Quels que soient les caractères qu'elle contient (`'`, `--`, `OR`…), MySQL ne
l'exécute jamais. Il cherche un utilisateur dont le login vaut *littéralement*
`' OR 1=1 --`, n'en trouve aucun, et l'application répond « Identifiants incorrects ».

Même les requêtes construites dynamiquement (filtres de recherche) suivent cette règle : seuls des
morceaux de SQL **écrits par nous** sont concaténés (`" AND c.type = ?"`), les valeurs restent
des `?`.

### Démonstration
1. Lancer l'application, saisir `' OR 1=1 --` comme login **et** comme mot de passe → message
   « Identifiants incorrects. »
2. Lancer `mysql -u banque_user -p -t < sql/verification_securite.sql` : la requête concaténée
   renvoie les 10 utilisateurs, la requête préparée n'en renvoie aucun.
3. Tests automatiques : `SecuriteAuthentificationTest` (injection dans le login et dans le mot de
   passe) et `GestionClientsComptesTest.recherche` (injection dans la recherche de clients).

---

## 2. Stockage des mots de passe : hachage BCrypt avec sel

### Le problème
Si les mots de passe étaient stockés en clair, toute personne ayant accès à la base (fuite,
sauvegarde volée, employé malveillant) les lirait directement. Comme beaucoup de gens réutilisent
le même mot de passe ailleurs (email, réseaux sociaux), les dégâts dépasseraient notre application.

### Le hachage
Une **fonction de hachage** transforme un mot de passe en une empreinte de taille fixe. Elle est
**à sens unique** : on peut calculer l'empreinte à partir du mot de passe, mais pas retrouver le
mot de passe à partir de l'empreinte.

À la connexion, on ne « déchiffre » rien. On **re-hache** le mot de passe saisi et on compare les
deux empreintes (`MotDePasseUtil.verifier` → `BCrypt.checkpw`).

### Le sel
Un hachage simple ne suffit pas : deux utilisateurs ayant le même mot de passe auraient la même
empreinte, et un attaquant pourrait utiliser des **tables précalculées** (des milliards d'empreintes
de mots de passe courants calculées à l'avance).

BCrypt ajoute donc un **sel** : une valeur aléatoire différente pour chaque utilisateur, mélangée au
mot de passe avant le hachage. Le sel est stocké dans le hash lui-même :

```
$2a$10$KUWoaEFGNmDJ5B78IFAqN.Adgi6QLsDSeGBkVSP0A8U9c/pTmdLNC
 │  │  └──────── sel (22 car.) ──────┘└──── empreinte (31 car.) ───┘
 │  └ coût : 2^10 = 1024 itérations
 └ version de l'algorithme
```

Dans nos données de test, les 9 clients ont **le même mot de passe** (`Client@123`) et pourtant
**9 hashs différents** : c'est l'effet du sel.

### Pourquoi BCrypt (et pas MD5 ou SHA-256) ?
MD5 et SHA sont conçus pour être **rapides**, ce qui aide un attaquant : il peut tester des
milliards de mots de passe par seconde. BCrypt est **volontairement lent**, et son coût est
réglable (ici 2^10 itérations). Une vérification prend quelques millisecondes pour l'utilisateur,
mais une attaque par force brute devient des milliers de fois plus longue.

### Si la base de données fuit…
L'attaquant obtient seulement des hashs BCrypt. Pour retrouver un mot de passe, il doit essayer
des candidats un par un, compte par compte (le sel empêche de réutiliser les calculs d'un compte
à l'autre), et chaque essai est lent. Les mots de passe solides restent hors de portée.

### Démonstration
- Onglet **Utilisateurs** (administrateur) : la colonne « Hash du mot de passe » n'affiche que des
  empreintes `$2a$10$…`.
- `SELECT login, mot_de_passe_hash FROM utilisateur;` dans MySQL.
- Test `SecuriteAuthentificationTest.motsDePasseHachesEnBase`.

---

## 3. Autres mesures
| Mesure | Détail |
|---|---|
| Message d'échec unique | « Identifiants incorrects » que le login existe ou non : un attaquant ne peut pas deviner quels logins existent. |
| Cloisonnement des données | Les méthodes de l'espace client reçoivent l'utilisateur connecté et filtrent selon **son** identifiant client, dans le service. Un client ne peut ni voir les comptes d'un autre, ni virer depuis un compte dont il n'est pas titulaire (testé). |
| Secrets hors du code | Les identifiants MySQL sont dans `db.properties`, exclu de Git (`.gitignore`). Seul `db.properties.example` est publié. |
| Utilisateur MySQL dédié | `banque_user` n'a des droits que sur `banque_db`, pas sur tout le serveur. |
| Contraintes en base | Les CHECK et clés étrangères bloquent les données incohérentes, même en cas de bug Java. |

## 4. Sécurité de la version web

| Risque | Protection |
|---|---|
| Injection SQL | Identique à la version Swing : le web appelle les mêmes services et DAO (`PreparedStatement`). |
| **XSS** (injection de JavaScript dans une page) | Toute donnée affichée passe par `Html.e()`, qui remplace `< > & " '` par leurs codes HTML. Rechercher `<script>alert(1)</script>` affiche ce texte au lieu de l'exécuter (testé). |
| Vol de session | Identifiant de session aléatoire de 256 bits (`SecureRandom`), dans un cookie `HttpOnly` (illisible par JavaScript). Un **nouvel** identifiant est créé à chaque connexion. La session expire après 30 minutes d'inactivité. |
| **CSRF** (un autre site déclenche une action à votre insu) | Cookie `SameSite=Strict` : le navigateur ne l'envoie pas lors d'une requête venant d'un autre site. Toute action qui modifie des données utilise POST, jamais un lien GET. |
| Accès aux pages d'un autre rôle | Contrôle centralisé dans `Routeur` : `/admin/…` réservé aux administrateurs, `/client/…` aux clients (réponse 403 sinon, testé). |
| Accès aux données d'un autre client | L'utilisateur vient toujours de la session, jamais de l'URL. Modifier `?compte=5` dans l'adresse donne « Vous n'avez pas accès à ce compte » (le service vérifie). |
| Double soumission (double virement) | Après un formulaire réussi, redirection 303 vers une page GET (*Post/Redirect/Get*) : actualiser la page ne rejoue pas le virement. |
| Clickjacking, cache | En-têtes `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Cache-Control: no-store`. |
| Lecture de fichiers du serveur | Seuls deux fichiers statiques sont servis (liste blanche) : `style.css` et `tri.js`. |

### Limites connues (pistes d'amélioration)
- La version web n'utilise pas HTTPS par elle-même : en production, il faut la placer derrière un
  proxy HTTPS (l'hébergeur le fournit en général) et ajouter l'attribut `Secure` au cookie.
- Pas de verrouillage du compte après plusieurs échecs de connexion.
- Les mots de passe de démonstration (`Admin@123`, `Client@123`) doivent être changés en production.
- La connexion à MySQL n'est pas chiffrée (`useSSL=false`) : acceptable en local, pas sur un réseau.
