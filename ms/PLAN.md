# PLAN.md : Projet « Antécédents médicaux » (framework maison, QR code, micro-services)

> À mettre à la racine du repo. Destiné à l'équipe **et** à Devin. Lire en entier avant de coder.
> Chaque étape a un critère « Terminé quand… » : ne pas passer à la suivante tant qu'il n'est pas vérifié.

## 0. Prompt à copier dans Devin

```
Lis PLAN.md à la racine du repo et exécute les étapes dans l'ordre, une branche + une PR par étape.
Respecte la section "Règles non négociables". À la fin de chaque étape, lance les commandes de
vérification indiquées et colle leur sortie dans la PR. Si une décision de la section "Questions
ouvertes" bloque, arrête-toi et pose la question au lieu de deviner. Ne modifie jamais lib/framework.jar.
```

## 0. Hypothèses non vérifiées (à confirmer avec l'enseignant avant de trop avancer)

- Le **barème** n'est pas connu. Le découpage en 4 WAR est un **choix de conception**, pas une exigence écrite : le sujet demande
  « plusieurs .war qui communiquent par API ». Le minimum raisonnable est peut-être **2 ou 3 WAR** (ex. patients + prédiction, avec le web/login dans l'un d'eux).
  Si le nombre attendu est connu, **adapter les étapes 3 à 5** avant de coder.
- Le monolithe seul (étape 1) ne satisfait probablement **pas** la consigne micro-services.

## 1. Le projet en bref

Dossier médical des patients : état civil + antécédents. Chaque patient a un **id unique** associé à un **QR code**
qui pointe vers une **URL PHP** (`.../patient.php?id=12`).

- Scan du QR **sans login** : le PHP appelle un web service Java et n'affiche que des infos **non complètes** (urgence).
- Scan **puis connexion** à la plateforme : infos **complètes**.
- Un service de **prédiction/classification** à partir de symptômes (**origine du modèle à confirmer** : fourni, entraîné par l'équipe, ou interrogé via une API).
- Application protégée (login/mot de passe), **3 rôles minimum** : public, médecin, patient.
- **Architecture micro-services** : plusieurs `.war` qui communiquent par API, chacun montant en charge indépendamment.
- Un **programme autonome** (`main`) génère les QR codes ; **Apache simple** sert le PHP et les images.

**Contrainte du sujet : utiliser notre framework maison** (`lib/framework.jar`). Si c'est impossible, repli sur Spring Boot
**avec barème réduit** (décision humaine uniquement, voir §6).

## 2. État actuel (étape 1 déjà faite et testée)

`medapp.zip` = **monolithe MVP** (un seul WAR), testé sur Tomcat 10 / PostgreSQL 16 / PHP 8.3 / JDK 21 :
login + rôles (medecin, patient), CRUD patient, API JSON (`/api/patients`, `/api/patient`, `/api/internal/patients`,
`/api/public/patient`), programme autonome `autonome/QrGenerator`, `php/patient.php`, `apache/medapp.conf`, `build.sh`,
`sql/schema.sql` + `sql/seed.sql` (comptes démo `medecin/medecin123`, `rakoto/patient123`). Voir `README.md`.

Reste à faire : **micro-services** (étapes 2 à 6), **prédiction** (étape 7), **montée en charge** (étape 8), **finitions** (étape 9).

## 3. Règles non négociables

1. **Framework maison obligatoire** : `mg.framework` (`@Controller`, `@UrlMapping`, `@RestAPI`, `@Authenticated`, `ModelAndView`,
   `MySession`, `MapFile`). Ne pas le modifier, ne pas introduire Spring/Jakarta MVC/autre framework web.
2. **Tomcat 10+** (jakarta), JDK 17+, compilation avec **`javac -parameters`** (le framework lit les noms d'arguments).
3. **Rien en dur** : URLs, ports, clés API, accès BDD, dossier des QR → `-Dmedapp.x.y` > variable `MEDAPP_X_Y` > `medapp.properties` > défaut
   (voir `AppConfig`). Aucun `localhost` dans le code métier.
4. **Pièges du framework à respecter** :
   - Paramètre objet (`Patient patient`) ⇒ formulaire **`multipart/form-data`** + `<multipart-config>` dans `web.xml`, champs `patient.nom`.
   - Une méthode non REST **doit retourner un `ModelAndView`** (sinon page de debug texte).
   - Pas de redirect natif : utiliser `Web.redirect(...)` (vue `redirect.jsp`).
   - Routes **exactes** : pas de `/patient/12`, utiliser `?id=12`.
   - `@RestAPI` ne pose pas de code HTTP : erreurs en `{"error":"..."}`.
   - Contrôleurs **singletons** : **aucun champ modifiable** (état partagé entre requêtes).
   - Servlet mappé sur `/` : pas de fichiers statiques dans le WAR (CSS inline).
   - Capturer les exceptions dans les contrôleurs (sinon la stacktrace est affichée au client).
5. **Sécurité** : `PreparedStatement` partout, mots de passe PBKDF2 (`Passwords`), sortie JSP via `Html.esc`, comparaison de clé API en temps
   constant, **aucune donnée médicale complète** dans les endpoints publics.
6. **Un service = un domaine = ses propres tables** (pas de jointure SQL entre services, pas de clé étrangère inter-services).
7. **Petits commits, une PR par étape**, message clair. Mettre à jour `README.md` à chaque étape.
8. Ne pas committer de secrets (`config/medapp.properties` est dans `.gitignore`).

## 4. Architecture cible

```
Navigateur ──► web.war (JSP, session, login, rôles) ──┬──► auth-service.war     (utilisateurs, mots de passe, rôles)
                                                       ├──► patient-service.war  (CRUD patient, API JSON)
                                                       └──► prediction-service.war (symptômes → modèle)
PHP (Apache) ──► patient-service /api/public/patient          (infos non complètes)
autonome/QrGenerator ──► patient-service /api/internal/patients ; écrit qrcodes/<id>/<id>-qrcode.jpeg (servi par Apache)
```

| Composant | Contexte / port dev | Données propres | Qui l'appelle |
|---|---|---|---|
| `web.war` | `:8080/web` | aucune (session HTTP seulement) | navigateur |
| `auth-service.war` | `:8083/auth` | table `utilisateur` (`patient_id` = simple nombre, **sans FK**) | web |
| `patient-service.war` | `:8082/patient` | table `patient` | web, PHP, autonome |
| `prediction-service.war` | `:8084/prediction` | selon le modèle | web |

Appels service à service : **HTTP + JSON** (`java.net.http` + Gson) avec une **clé de service** en paramètre (le framework ne donne pas accès aux en-têtes
depuis un contrôleur). Les données sensibles passent en **POST**, pas dans l'URL.
Le `web.war` fait respecter les rôles (`@Authenticated`) ; un patient ne reçoit que **son** `patientId` (pris dans sa session, jamais dans le formulaire).

Structure du repo (monorepo) :
```
common/              # code partagé -> medapp-common.jar : AppConfig, ServiceClient (HTTP+JSON), Passwords, Html, Web
web/  auth-service/  patient-service/  prediction-service/     # chacun : src/, webapp/WEB-INF/web.xml, config
autonome/  php/  apache/  sql/  lib/  build.sh (construit tous les WAR)  PLAN.md  README.md
```

## 5. Étapes

### Étape 1 : Monolithe MVP ✅ (déjà fait)
Vérifier seulement que ça tourne : `psql medapp -f sql/schema.sql -f sql/seed.sql`, `TOMCAT_HOME=... ./build.sh`, puis
`curl -i localhost:8080/medapp/patients` → **401** ; login médecin → liste visible ; login patient → `/patients` en **403**.
**Terminé quand** : ces trois résultats sont obtenus.

### Étape 2 : Module commun + client inter-services
- Créer `common/` : déplacer `AppConfig`, `Passwords`, `Html`, `Web` ; ajouter `ServiceClient` (méthodes `getJson(url)`, `postForm(url, Map)` avec timeout 5 s,
  retour `JsonElement`, erreur claire si service injoignable ou `{"error":...}`).
- `build.sh` : construire `medapp-common.jar` puis l'inclure dans `WEB-INF/lib` de chaque WAR.
- **Terminé quand** : le monolithe se recompile avec `common` et passe encore les tests de l'étape 1.

### Étape 3 : `patient-service.war`
- Déplacer `PatientDao`, `Patient`, et les endpoints JSON dans `patient-service` (pas de JSP).
- API (toutes protégées par `key` de service, sauf mention) :
  `GET /api/patients`, `GET /api/patient?id=`, `POST /api/patient/create`, `POST /api/patient/update`, `POST /api/patient/delete`,
  `GET /api/internal/patients` (id, nom, prénom), `GET /api/public/patient?id=` (**infos non complètes**).
- Retirer la FK `utilisateur.patient_id → patient` du schéma ; scripts SQL séparés par service.
- **Terminé quand** : `curl` sur chaque endpoint renvoie le JSON attendu avec la bonne clé, `{"error":"cle invalide"}` sans clé, et le service démarre seul.

### Étape 4 : `auth-service.war`
- Déplacer `UtilisateurDao`, `Utilisateur`. Endpoints : `POST /api/auth/verify` (login, mdp → `{login, role, patientId}` ou `{"error":...}`),
  `POST /api/auth/create` (création d'un compte, rôle `patient` ou `medecin`).
- Même message d'erreur pour login inconnu et mot de passe faux. Ajouter un **anti brute-force** simple (compteur d'échecs par login, délai).
- **Terminé quand** : vérification OK/KO testée par `curl`, et aucun hash de mot de passe n'apparaît jamais dans une réponse.

### Étape 5 : `web.war` (JSP + session)
- Garder les contrôleurs/JSP actuels, mais ils **n'accèdent plus à la BDD** : ils appellent `patient-service` et `auth-service` via `ServiceClient`.
- Login : `web` appelle `auth/verify`, puis met `user`, `role`, `patientId` en session (`MySession`).
- Création de patient avec compte : `patient/create` puis `auth/create` (si le 2ᵉ échoue, afficher l'erreur et proposer de réessayer ; pas de transaction distribuée).
- Si un service est **arrêté**, afficher une page d'erreur propre (pas de stacktrace).
- **Terminé quand** : le scénario complet de l'étape 1 marche à travers les 3 WAR, et arrêter `patient-service` donne une erreur propre dans `web`.

### Étape 6 : QR autonome + PHP + Apache sur les services
- `autonome/QrGenerator` appelle `patient-service /api/internal/patients` (variable `MEDAPP_API_URL` → patient-service).
- `php/patient.php` appelle `patient-service /api/public/patient` ; le lien « Se connecter » pointe vers `web`.
- Apache : `Alias /medapp-php`, `Alias /qrcodes` (voir `apache/medapp.conf`), valeurs via `SetEnv`.
- Fiche patient : afficher l'image `qrcodes/<id>/<id>-qrcode.jpeg` (déjà prévu) ; s'il n'existe pas encore, message « QR non généré ».
- **Terminé quand** : après `./autonome/run.sh`, `qrcodes/<id>/<id>-qrcode.jpeg` existe pour chaque patient, le décodage du QR donne
  `<PHP_BASE_URL>/patient.php?id=<id>`, la page PHP n'affiche **ni antécédents ni CIN**, et la fiche (connecté) affiche tout + l'image.

### Étape 7 : `prediction-service.war` (⚠️ dépend du modèle, à clarifier)
- **Ne pas inventer de modèle.** Demander le format du modèle (voir §6). Tant qu'il est inconnu : créer l'interface
  `Predictor { Prediction predict(List<String> symptomes); }` et une implémentation **bouchon** clairement marquée `STUB`.
- Endpoint : `POST /api/predict` (symptômes → `{classe, score}`) ; le `web` expose une page de saisie de symptômes réservée au médecin.
- Une prédiction est une **aide**, jamais un diagnostic : le dire à l'écran.
- **Terminé quand** : l'appel passe de bout en bout (web → prediction-service) avec le bouchon, et le vrai modèle se branche en changeant **une seule classe**.

### Étape 8 : Montée en charge indépendante
- Lancer **deux instances** de `patient-service` (deux `CATALINA_BASE`, ports 8082 et 8092) derrière un **répartiteur** Apache
  (`mod_proxy_balancer`, config dans `apache/`), pendant que `auth-service` et `prediction-service` restent à **une** instance.
- Les services étant sans état (la session est dans `web`), rien d'autre à changer. Documenter la démonstration dans `README.md` :
  tuer une instance → l'appli continue.
- **Terminé quand** : requêtes réparties sur les deux instances (visible dans les logs) et script `scripts/demo-scale.sh` reproductible.

### Étape 9 : Finitions et soutenance
- Tests `curl` automatisés (`scripts/smoke-test.sh`) : login, rôles (401/403), CRUD, API, QR, PHP, arrêt d'un service.
- `README.md` : schéma d'architecture, démarrage pas à pas, ports, variables d'environnement, comptes de démo.
- Sécurité : HTTPS (au moins documenté), pool de connexions (HikariCP ou pool simple dans `common`), CSRF sur les formulaires, changer tous les mots de passe de démo.
- **Terminé quand** : un nouveau venu démarre tout avec le README seul, et `smoke-test.sh` est vert.

## 6. Questions ouvertes (ne pas deviner : demander à l'humain)

1. **Origine et format du modèle de prédiction/classification** (fourni ? à entraîner ? API à interroger ? langage ?) et la liste des symptômes attendus.
   Hypothèse non vérifiée : le sujet dit seulement « on interroge le modèle et il répond ».
2. Un schéma/une base **par service** (conseillé) ou une seule base avec tables séparées ?
3. Le framework suffit-il pour le sujet ? Sinon, **repli Spring Boot = barème réduit** : décision humaine uniquement.
4. Ce que doit contenir exactement le dossier « complet » (antécédents, documents, historique de consultations ?) et le champ « document caché » cité dans le sujet.
5. Le QR/les photos seront-ils vraiment mis sur un **CDN** (à quelle URL) ou restent-ils servis par Apache pour la soutenance ?

## 7. Check-list de démonstration

- [ ] Création d'un patient → id unique visible → QR généré par le programme autonome → image dans `qrcodes/<id>/`.
- [ ] Scan du QR (sans login) → infos non complètes ; connexion → infos complètes.
- [ ] Médecin : CRUD complet ; patient : lecture de son seul dossier ; public : accueil et page de scan.
- [ ] 4 WAR démarrés séparément ; arrêt d'un service → erreur propre ; montée en charge d'un seul service.
- [ ] Prédiction : symptômes → résultat (bouchon ou vrai modèle).
- [ ] Aucune URL, clé ou mot de passe en dur dans le code.

## 8. Statut d'implementation

| Etape | Etat | Verification |
|---|---|---|
| 1 Monolithe MVP | remplace par les services (le monolithe n'est plus dans ce depot) | |
| 2 Module commun `common/` | fait | `build.sh` |
| 3 patient-service | fait | `smoke-test.sh` + curl (cle, validation, CRUD) |
| 4 auth-service (+ anti brute-force) | fait | `smoke-test.sh` + curl |
| 5 web (JSP + session, appelle les services) | fait | `smoke-test.sh` (sections 3 a 5, 8, 9) |
| 6 QR autonome + PHP + Apache | fait | `smoke-test.sh` section 7 (QR decode = URL PHP) |
| 7 prediction-service | fait avec **STUB** (modele reel a brancher, voir README) | `smoke-test.sh` section 6 |
| 8 Montee en charge | fait | `scripts/demo-scale.sh` |
| 9 Finitions | fait : smoke-test (46 OK), README, CSRF, pool, anti brute-force ; HTTPS implemente (certif auto-signe + script enable-https.sh) | `scripts/smoke-test.sh` + `scripts/enable-https.sh` |

Ecarts par rapport au plan : les WAR s'appellent `web.war`, `auth-service.war`, `patient-service.war`, `prediction-service.war` (deployes sous les contextes
`/web`, `/auth`, `/patient`, `/prediction`) ; le compteur anti brute-force est en memoire (par instance).
