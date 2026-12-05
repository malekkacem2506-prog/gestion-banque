# Préparation de la soutenance — Gestion d'une Banque

**Équipe :** Ahmed El Barez · Malek Kacem · Ayoub Babay Rouis

> Rappel : l'oral compte pour 6/20. **Chaque membre doit pouvoir expliquer chaque partie**, et
> pas seulement la sienne. Révisez avec `docs/quiz_revision.md`.

---

## 1. Plan de présentation (10 à 12 minutes)

| # | Partie | Durée | Contenu | Support |
|---|---|---|---|---|
| 1 | Introduction | 1 min | Le problème (gestion dispersée, erreurs de solde, virements incohérents) et les objectifs | `fiche_cadrage.md` |
| 2 | **Analyse** | 2 min | Les 2 acteurs (administrateur, client), principaux cas d'utilisation, les 5 règles de gestion | diagramme de cas d'utilisation |
| 3 | **Conception des données** | 2 min | 6 tables, relation 1:N (agence → comptes), relation N:M (clients ↔ comptes, comptes joints) avec `titulaire_compte`, DECIMAL pour l'argent, contraintes CHECK et règles ON DELETE | MLD (`modele_relationnel.md`) |
| 4 | **Conception objet** | 1,5 min | Classes du modèle, interface `Dao<T>`, services, exceptions | diagramme de classes |
| 5 | **Architecture** | 2 min | 5 couches et leurs responsabilités ; pourquoi les règles sont dans le service ; Singleton de connexion ; choix Java 17, JDBC, MySQL, Maven, **Swing plutôt que JavaFX** | `architecture.md` |
| 6 | **Le virement** (point fort) | 1,5 min | Étape 1 : vérification des règles. Étape 2 : transaction `setAutoCommit(false)` → débit → crédit → historique → `commit` (ou `rollback`) | diagramme de séquence |
| 7 | **Sécurité** | 1,5 min | Injection SQL et `PreparedStatement` ; hachage BCrypt et sel | `securite.md` |
| 8 | Tests et conclusion | 0,5–1 min | 66 tests JUnit (un par règle) ; limites et améliorations possibles | résultat de `mvn test` |

**Répartition suggérée** (chacun doit tout de même maîtriser l'ensemble) :
- Malek : parties 1–3 (analyse, base de données) ;
- Ahmed : parties 4–6 (conception, architecture, virement) ;
- Ayoub : parties 7–8 et pilotage de la démonstration.

---

## 2. Script de la vidéo de démonstration (3 à 5 minutes)

**Préparation (avant d'enregistrer) :** réinitialiser les données pour que le scénario du plafond
journalier soit daté du jour.
```bash
mysql -u banque_user -p < sql/creation_base.sql
mysql -u banque_user -p < sql/donnees_test.sql
java -jar target/gestion-banque.jar
```

| # | Temps | Action à l'écran | Commentaire à dire |
|---|---|---|---|
| 1 | 0:00 | Fenêtre de connexion | « Voici notre application de gestion bancaire, en Java Swing avec MySQL. » |
| 2 | 0:10 | Connexion `amine` / `Client@123` → onglet **Mes comptes** | « Amine est client. Il ne voit que ses 4 comptes, dont un compte joint avec Leila. » |
| 3 | 0:30 | Onglet **Effectuer un virement** : SOU-000001 → `SOU-000013`, 300 TND, libellé « Loyer » → confirmer | « Un virement normal : il est accepté. » Montrer le nouveau solde dans **Mes comptes** (5 350 TND). |
| 4 | 1:00 | Virement depuis **SOU-000002** (solde −320, découvert 400) de **100 TND** | « Le compte est à −320 avec un découvert de 400. 100 TND de plus donneraient −420 : la **règle 1** refuse. » Lire le message. |
| 5 | 1:30 | Virement depuis **SOU-000003** de **300 TND** | « Ce compte a déjà émis 1 800 TND aujourd'hui. Le plafond est de 2 000 : la **règle 2** refuse et indique qu'il reste 200 TND. » |
| 6 | 2:00 | Virement depuis **SOU-000004** (statut Bloqué) | « Ce compte est bloqué : la **règle 4** interdit toute opération. » |
| 7 | 2:20 | Onglet **Historique** : filtrer Type = Virement, trier par montant | « L'historique se filtre par période, type, montant, et se trie en cliquant sur les colonnes. » |
| 8 | 2:40 | **Déconnexion**. Login `' OR 1=1 --`, mot de passe `' OR 1=1 --` | « Tentative d'**injection SQL** classique : grâce aux requêtes préparées, elle échoue avec un simple "Identifiants incorrects". » |
| 9 | 3:05 | Terminal : `mysql -u banque_user -p -t < sql/verification_securite.sql` | « Dans la base, les mots de passe sont des **hashs BCrypt**. Les 9 clients ont le même mot de passe, mais leurs hashs sont tous différents : c'est le **sel**. » |
| 10 | 3:40 | (Optionnel) Connexion `admin` / `Admin@123` → onglet **Utilisateurs**, puis **Statistiques** | « L'administrateur voit aussi uniquement les hashs, et dispose des statistiques. » |
| 11 | 4:00 | (Optionnel) Terminal : `mvn test` → BUILD SUCCESS | « Chaque règle est couverte par des tests JUnit automatisés. » |

**Conseils :** zoomer sur les messages d'erreur, parler lentement, enregistrer en 1080p, et
réinitialiser la base avant chaque prise.

---

## 3. Questions probables de l'enseignant (avec réponses courtes)

**1. Pourquoi la table `titulaire_compte` existe-t-elle ?**
Parce que Client–Compte est une relation **N:M** : un client a plusieurs comptes, et un compte joint
a plusieurs titulaires. Une simple clé étrangère ne peut représenter qu'un seul côté « plusieurs ».
On crée donc une table d'association dont la clé primaire composée `(id_client, id_compte)` empêche
les doublons.

**2. Pourquoi le virement utilise-t-il `commit` / `rollback` ?**
Un virement fait trois écritures : débit, crédit, historique. Sans transaction, une panne entre le
débit et le crédit ferait disparaître l'argent. Avec `setAutoCommit(false)`, les modifications
restent provisoires jusqu'au `commit()`. En cas d'erreur, `rollback()` annule tout : c'est
l'**atomicité** (le A de ACID). Le test `echecEnCoursDeTransactionAnnuleTout` le prouve.

**3. Pourquoi `DECIMAL` et `BigDecimal` plutôt que `double` ?**
Un `double` est stocké en binaire et ne représente pas exactement 0,1 : `0.1 + 0.2 =
0.30000000000000004`. Pour de l'argent, il faut un calcul exact au millime, ce que garantissent
`DECIMAL(15,3)` et `BigDecimal`.

**4. Pourquoi les règles métier sont-elles dans la couche service et pas dans la vue ?**
Pour qu'elles s'appliquent **quelle que soit l'interface** (Swing, web, tests). La vue fait
seulement des contrôles de format pour aider l'utilisateur, et le service refait toujours les
vérifications. On peut aussi tester les règles avec JUnit sans interface.

**5. Qu'est-ce qu'une injection SQL et comment l'empêchez-vous ?**
C'est l'insertion de code SQL dans une saisie (ex. `' OR 1=1 --`) quand la requête est construite
par concaténation. Avec `PreparedStatement`, la requête est analysée avant de recevoir les
valeurs : la saisie reste une donnée et n'est jamais exécutée.

**6. Pourquoi hacher les mots de passe ? Et pourquoi un sel ?**
Si la base fuit, l'attaquant ne lit que des empreintes, irréversibles. Le sel (aléatoire, par
utilisateur) rend les empreintes différentes pour un même mot de passe, ce qui empêche les tables
précalculées. BCrypt est en plus volontairement lent, ce qui freine la force brute.

**7. Comment vérifiez-vous le mot de passe si le hash est irréversible ?**
On re-hache le mot de passe saisi avec le **même sel**, lu dans le hash stocké, et on compare.
C'est ce que fait `BCrypt.checkpw`.

**8. Pourquoi Swing et pas JavaFX ?**
Swing est inclus dans le JDK et ne demande aucune installation. JavaFX est séparé du JDK depuis
Java 11 et demande un SDK et une configuration de modules : c'est un risque de panne le jour de la
soutenance, pour aucun gain ici. Swing fournit tout ce qu'il faut (JTable triable, onglets,
dialogues).

**9. Qu'est-ce que le patron Singleton et pourquoi l'utiliser pour la connexion ?**
Une classe qui n'a qu'une seule instance (constructeur privé + `getInstance()`). Ici, tous les DAO
partagent la même connexion. C'est économique, et c'est **indispensable aux transactions** : un
`rollback` n'annule que les requêtes de sa propre connexion.

**10. Comment calculez-vous le plafond journalier ?**
Avec une requête `SUM(montant)` sur les opérations de type RETRAIT et VIREMENT émises par le compte
entre aujourd'hui 00:00 et demain 00:00. On ajoute le nouveau montant, et s'il dépasse 2 000 TND
l'opération est refusée. Les dépôts et virements reçus ne comptent pas. Un index sur
`(id_compte_source, date_operation)` accélère la requête.

**11. Que se passe-t-il si on supprime un client ou une agence ?**
La suppression est refusée s'ils ont encore des comptes (ON DELETE RESTRICT, et un message clair
du service). L'accès du client est supprimé en cascade. Un compte avec opérations n'est jamais
supprimé, il est **fermé**, car l'historique bancaire doit être conservé.

**12. Pourquoi un compte ne peut-il être fermé que si son solde vaut 0 ?**
Un solde positif appartient au client : il faut le lui rendre. Un solde négatif est une dette.
Fermer le compte ferait « disparaître » cet argent. La règle est vérifiée dans
`CompteService.fermer`, et par un CHECK en base.

**13. Comment un client est-il empêché de voir les comptes des autres ?**
Les méthodes de l'espace client (`mesComptes`, `rechercherPourClient`, `effectuerVirement`) reçoivent
l'utilisateur connecté et filtrent selon **son** identifiant client, dans le service. Ce n'est
jamais une valeur saisie. Le test `confidentialiteDesDonnees` le vérifie.

**14. Comment avez-vous testé votre application ?**
Avec 66 tests JUnit 5 : une classe par règle de gestion, la sécurité, le CRUD de chaque DAO et les
validations. Les tests créent leurs propres données et les suppriment ensuite, donc ils sont
reproductibles et ne modifient pas la démonstration.

**15. Quelle est la différence entre `RegleMetierException` et `ErreurTechniqueException` ?**
La première est un refus **normal et prévu** (solde insuffisant…). Elle est vérifiée par le
compilateur, et la vue l'affiche comme un avertissement. La seconde est une **panne** (base
inaccessible, contrainte SQL). Elle enveloppe la `SQLException`, pour que la vue ne manipule
jamais de classes JDBC.

**16. Quelles améliorations proposeriez-vous ?**
Verrouiller un compte après plusieurs échecs de connexion, exporter les relevés en PDF, verser
les intérêts automatiquement chaque mois, chiffrer la connexion MySQL (SSL), ajouter un journal
d'audit des actions de l'administrateur.

**17. Pourquoi ne pas utiliser Hibernate ou Spring ?**
L'énoncé impose JDBC. C'est aussi pédagogique : chaque requête SQL est visible et explicable, et
on voit concrètement les transactions et les requêtes préparées.

**18. Pourquoi existe-t-il aussi une version web ? Avez-vous tout réécrit ?**
Non. L'énoncé demande Swing, qui reste la version principale. Grâce à l'architecture en couches,
la version web n'est qu'une **deuxième couche de présentation** (package `web`) qui appelle les
mêmes services : les règles de gestion, les transactions et la sécurité SQL sont partagées, et
aucune ligne des couches service, DAO ou modèle n'a changé.

**19. Comment le site sait-il qui est connecté ?**
Après la connexion, le serveur crée une session et envoie un identifiant aléatoire dans un cookie
`HttpOnly` et `SameSite=Strict`. Le navigateur le renvoie à chaque page. L'utilisateur est toujours
lu dans la session, jamais dans l'adresse : changer un numéro dans l'URL ne donne pas accès aux
comptes d'un autre client.

**20. Qu'est-ce qu'une faille XSS et comment l'évitez-vous ?**
C'est l'injection de code JavaScript dans une page, par exemple un nom de client
`<script>…</script>`. Toutes les données affichées passent par `Html.e()`, qui transforme `<` en
`&lt;` : le navigateur affiche le texte au lieu de l'exécuter.
