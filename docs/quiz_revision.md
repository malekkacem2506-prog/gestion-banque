# Quiz de révision — une série par phase

Mode d'emploi : **répondez d'abord à voix haute ou par écrit**, puis dépliez la réponse.
Faites-le à trois : chacun interroge les deux autres sur une partie qui n'est pas la sienne.

---

## Phase 0 — Cadrage

**Q1. Pourquoi la table `titulaire_compte` existe-t-elle ? Ne pourrait-on pas mettre `id_client` dans `compte` ?**
<details><summary>Réponse</summary>

Avec `compte.id_client`, un compte n'aurait qu'**un seul** titulaire : les comptes joints seraient
impossibles. La relation Client–Compte est N:M, ce qui exige une table d'association, avec une
ligne par couple (client, compte) et une clé primaire composée.
</details>

**Q2. Pourquoi `id_compte_destination` peut-il être NULL et pas `id_compte_source` ?**
<details><summary>Réponse</summary>

Toute opération concerne au moins un compte : le compte crédité pour un dépôt, débité pour un
retrait, ou source d'un virement. Seul un **virement** a un second compte. Pour un dépôt ou un
retrait, il n'y a pas de destination, d'où NULL. Un CHECK impose : destination renseignée ⇔ type
VIREMENT.
</details>

**Q3. Que se passerait-il sans la règle du virement atomique si l'application plantait au milieu d'un virement ?**
<details><summary>Réponse</summary>

Le compte source pourrait être débité sans que le compte destination soit crédité : l'argent
disparaîtrait. Ou l'inverse : de l'argent serait créé. La transaction garantit « tout ou rien ».
</details>

---

## Phase 1 — Projet Maven, scripts SQL, connexion

**Q1. Pourquoi `DECIMAL(15,3)` et pas `DOUBLE` ? Que donne `0.1 + 0.2` avec un `double` ?**
<details><summary>Réponse</summary>

`0.30000000000000004`. Un `double` est stocké en binaire et ne représente pas exactement les
décimaux. `DECIMAL` (et `BigDecimal` en Java) calcule exactement. Il y a 3 décimales parce que
1 dinar = 1000 millimes.
</details>

**Q2. Pourquoi `ConnexionBD` a-t-elle un constructeur privé ? Que se passerait-il si chaque DAO appelait `DriverManager.getConnection()` ?**
<details><summary>Réponse</summary>

Le constructeur privé empêche `new ConnexionBD()` : on passe obligatoirement par `getInstance()`, qui
retourne toujours la même instance (**Singleton**). Si chaque DAO ouvrait sa propre connexion :
1. ce serait lent et gaspillerait des ressources ;
2. surtout, les **transactions ne fonctionneraient plus**, car un `rollback` n'annule que les
   requêtes de sa propre connexion. Le débit (connexion A) ne serait pas annulé si le crédit
   (connexion B) échouait.
</details>

**Q3. Les 9 clients ont le même mot de passe mais 9 hashs différents. Comment `verifier()` reconnaît-il le bon mot de passe ?**
<details><summary>Réponse</summary>

Le sel est **stocké dans le hash** (les 22 caractères après `$2a$10$`). `BCrypt.checkpw` extrait ce
sel, re-hache le mot de passe saisi avec ce sel, et compare le résultat au hash stocké.
</details>

---

## Phase 2 — Modèle et DAO

**Q1. Pourquoi une interface `CompteDao` ET une classe `CompteDaoJdbc` ?**
<details><summary>Réponse</summary>

Les services dépendent de l'**interface** (le « quoi »), pas de l'implémentation JDBC (le
« comment »). On pourrait changer de base de données, ou utiliser une fausse implémentation pour
les tests, sans modifier les services. C'est le principe « programmer pour une interface ».
</details>

**Q2. Pourquoi `TitulaireCompteDao` n'hérite-t-il pas de `Dao<T>` ?**
<details><summary>Réponse</summary>

`Dao<T>` identifie une ligne par un seul `int id` (`trouverParId(int)`, `supprimer(int)`). La table
`titulaire_compte` a une **clé primaire composée** (id_client, id_compte) : il faut deux valeurs pour
identifier une ligne.
</details>

**Q3. Pourquoi `modifier(Compte)` ne met-il pas à jour le solde ? Comment le solde change-t-il alors ?**
<details><summary>Réponse</summary>

Le solde ne doit changer **que** par une opération enregistrée dans l'historique : sinon solde et
historique seraient incohérents. On utilise `modifierSolde(id, variation)`, qui exécute
`UPDATE compte SET solde = solde + ?`, toujours appelé avec l'`INSERT` de l'opération dans la même
transaction. Le calcul `solde + ?` est fait par MySQL lui-même, ce qui évite d'écraser le solde
avec une valeur périmée.
</details>

---

## Phase 3 — Services, règles de gestion, tests

**Q1. Dans `effectuerVirement`, pourquoi vérifier toutes les règles AVANT `setAutoCommit(false)` ?**
<details><summary>Réponse</summary>

Les vérifications ne font que lire. Si une règle est violée, on lève une `RegleMetierException`
sans rien avoir modifié : il n'y a rien à annuler. La transaction ne couvre que les trois écritures
(débit, crédit, historique), et on la garde aussi courte que possible.
</details>

**Q2. Un compte courant a un solde de 100 et un découvert de 500. Quel est le plus gros retrait possible ? Et pour un compte épargne avec 100 ?**
<details><summary>Réponse</summary>

Courant : solde après ≥ −500, donc retrait ≤ 600. Épargne : solde après ≥ 0, donc retrait ≤ 100. Il
faut aussi respecter le plafond journalier (2 000 TND moins ce qui a déjà été débité aujourd'hui).
</details>

**Q3. Comment le test `echecEnCoursDeTransactionAnnuleTout` prouve-t-il l'atomicité ?**
<details><summary>Réponse</summary>

Il passe un libellé de 200 caractères (la colonne en accepte 150). Le débit et le crédit sont déjà
exécutés quand l'`INSERT` de l'opération échoue. Le test vérifie ensuite que **les deux soldes sont
inchangés** et qu'aucune opération n'a été enregistrée : le `rollback` a bien tout annulé.
</details>

---

## Phase 4 — Interface Swing

**Q1. Pourquoi la vue n'appelle-t-elle jamais un DAO directement ?**
<details><summary>Réponse</summary>

Elle contournerait les règles métier : elle pourrait par exemple débiter un compte sans vérifier
le découvert. L'architecture en couches impose vue → service → DAO. La vue ne contient ni SQL ni
règle de gestion.
</details>

**Q2. À quoi sert `convertRowIndexToModel` dans `OutilsVue.ligneSelectionnee` ?**
<details><summary>Réponse</summary>

Quand le tableau est trié, la 1re ligne **affichée** n'est plus forcément la 1re ligne du
**modèle**. Sans conversion, on bloquerait ou fermerait le mauvais compte. Ce bug est classique
avec les JTable triables.
</details>

**Q3. Pourquoi `getColumnClass` est-il redéfini dans le modèle de tableau ?**
<details><summary>Réponse</summary>

Pour que le tri compare des **nombres** et des **dates**, et non du texte. Sinon « 900 » serait
classé après « 1000 », et « 10/12/2026 » avant « 20/01/2026 ». Le type de colonne permet aussi
d'afficher les montants à droite, en rouge s'ils sont négatifs.
</details>

---

## Phase 5 — Filtres, finitions, sécurité

**Q1. La méthode `filtrer` construit sa requête en concaténant des morceaux de SQL. Est-ce une faille d'injection ?**
<details><summary>Réponse</summary>

Non : seuls des morceaux **écrits par le programmeur** sont concaténés (`" AND c.type = ?"`). Les
valeurs saisies par l'utilisateur passent toutes par des `?` et `setObject`. Une faille n'existe
que si une saisie de l'utilisateur est concaténée dans le texte SQL.
</details>

**Q2. Pourquoi le message d'erreur de connexion est-il le même pour « login inconnu » et « mauvais mot de passe » ?**
<details><summary>Réponse</summary>

Avec deux messages différents, un attaquant pourrait d'abord découvrir quels logins existent
(« mot de passe incorrect » signifierait « ce login existe »), puis concentrer ses attaques dessus.
</details>

**Q3. Pour la période « du 01/10 au 15/10 », pourquoi la requête utilise-t-elle `date_operation < '2026-10-16 00:00'` et pas `<= '2026-10-15'` ?**
<details><summary>Réponse</summary>

`date_operation` contient aussi l'heure. `<= '2026-10-15'` équivaut à `<= '2026-10-15 00:00:00'`,
ce qui exclurait les opérations faites le 15 dans la journée. « Strictement avant le lendemain à
minuit » inclut toute la journée du 15, et permet à MySQL d'utiliser l'index.
</details>

---

## Phase 6 — Documentation et UML

**Q1. Dans le diagramme de cas d'utilisation, que signifie `<<include>>` entre « Effectuer un virement » et « Vérifier solde, découvert, plafond et statut » ?**
<details><summary>Réponse</summary>

Le cas « Effectuer un virement » **inclut toujours** la vérification des règles : elle fait
obligatoirement partie du virement. (`<<extend>>` signifierait un comportement optionnel.)
</details>

**Q2. Dans le diagramme de classes, comment est représentée la relation N:M Client–Compte ?**
<details><summary>Réponse</summary>

Par la classe d'association `TitulaireCompte`, avec deux associations 1–0..* : un client est lié
à 0..* lignes `TitulaireCompte`, et un compte à 1..* lignes (au moins un titulaire).
</details>

**Q3. Dans le diagramme de séquence du virement, que montrent les blocs `alt` ?**
<details><summary>Réponse</summary>

Les **scénarios alternatifs**. Le premier `alt` distingue « une règle est violée » (exception et
message) de « règles respectées » (transaction). Le second distingue `commit` (succès) de `rollback`
(échec SQL).
</details>
