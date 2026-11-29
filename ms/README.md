# MedApp : dossier medical, QR code, micro-services (framework maison)

Implementation de `PLAN.md` (etapes 2 a 9) avec **notre framework** (`lib/framework.jar`, jamais modifie).
Teste de bout en bout : `scripts/smoke-test.sh` = **46 verifications OK**, `scripts/demo-scale.sh` = montee en charge d'un seul service.
Environnement de test : JDK 21, Tomcat 10.1, PostgreSQL 16, Apache 2.4 + PHP 8.3.

## Architecture

```
Navigateur --> web.war :8080/web  (JSP, session, roles, CSRF)  -- aucun acces base de donnees
                 |--> auth-service.war       :8083/auth        base medapp_auth     (utilisateurs, PBKDF2, anti brute-force)
                 |--> patient-service.war    :8082/patient     base medapp_patient  (CRUD patient, API JSON)   <-- peut avoir N instances
                 '--> prediction-service.war :8084/prediction  (symptomes -> modele ; STUB tant que le vrai modele n'est pas branche)

PHP (Apache) ------> patient-service /api/public/patient       infos NON completes
autonome/QrGenerator --> patient-service /api/internal/patients ; ecrit  qrcodes/<id>/<id>-qrcode.jpeg  (servi par Apache)
Option : Apache :8090 = repartiteur devant plusieurs instances de patient-service (apache/patient-balancer.conf)
```
Chaque service est un WAR **dans son propre Tomcat** (`scripts/instance.sh`), avec **sa propre base**, sans cle etrangere entre services.
Les services parlent en HTTP + JSON (`ServiceClient` du module `common`), avec une cle de service partagee (`medapp.api.key`).

| Role | Acces |
|---|---|
| public | `/home`, `/login`, page PHP du scan (infos d'urgence) |
| patient | `/mon-dossier` : son dossier seulement (id pris dans sa session, jamais dans l'URL) |
| medecin | CRUD patients, creation de comptes patient, `/prediction` |

Comptes de demo : `medecin / medecin123`, `rakoto / patient123` (patient #1). **A changer.**

## Demarrage pas a pas
1. **Prerequis** : JDK 17+, Tomcat 10.1+ (`TOMCAT_HOME`), PostgreSQL, Apache + PHP, `curl`. Le driver `lib/postgresql-42.7.2.jar` est fourni.
2. **Bases** : `PSQL_ADMIN="sudo -u postgres psql" ./scripts/db-setup.sh` (cree `medapp_patient` et `medapp_auth` + donnees de demo ; `SKIP_SEED=1` pour ne pas charger la demo).
3. **Build** : `TOMCAT_HOME=/chemin/tomcat ./build.sh`  ->  `dist/*.war`  (ou `SERVLET_API_JAR=/chemin/servlet-api.jar`).
4. **Demarrer les 4 services** : `TOMCAT_HOME=/chemin/tomcat scripts/start-all.sh`  ->  http://localhost:8080/web/  (arret : `scripts/stop-all.sh`).
5. **Apache** : copier `php/` dans `/var/www/medapp-php`, creer `/var/www/qrcodes` (ecriture pour l'utilisateur qui lance l'autonome), installer `apache/medapp.conf`
   (`a2enconf medapp`, module php actif).
6. **QR codes** : `MEDAPP_QR_DIR=/var/www/qrcodes MEDAPP_API_KEY=... ./autonome/run.sh`  (`--force` regenere tout ; `--every 60` tourne en continu).
7. **Verifier** : `scripts/smoke-test.sh` (ajouter `--with-outage` pour tester l'arret de patient-service).
8. **HTTPS (optionnel)** : `sudo ./scripts/enable-https.sh` active HTTPS sur port 443 avec certificat auto-signe (accepter l'avertissement du navigateur).

## Montee en charge d'un seul service (etape 8)
`apache/patient-balancer.conf` (modules `proxy proxy_http proxy_balancer lbmethod_byrequests`) puis `scripts/demo-scale.sh` :
repartition sur 2 instances, panne d'une instance sans interruption, reintegration automatique (`retry=5`).
Pour que `web`, PHP et l'autonome passent par le repartiteur : `medapp.url.patient=http://localhost:8090/patient`
(ou `JAVA_OPTS="-Dmedapp.url.patient=http://localhost:8090/patient" scripts/instance.sh start web`, `MEDAPP_URL_PATIENT` pour PHP/autonome).
`auth` et `prediction` restent a une instance : on ne monte que ce qui est charge.

## Configuration (rien en dur)
Priorite : `-Dmedapp.x.y` > variable `MEDAPP_X_Y` > `<module>/config/<service>.properties` (copie dans le WAR) > defaut.
Surcharge locale sans toucher au depot : `config/local/<service>.properties`. Reglages propres a un service (base de donnees...) :
`MEDAPP_PATIENT_DB_URL`, `MEDAPP_AUTH_DB_URL`... (permet plusieurs WAR dans un meme Tomcat sans conflit).

| Cle | Role |
|---|---|
| `medapp.api.key` | cle partagee services / autonome / PHP (**a changer**, la meme partout) |
| `medapp.url.patient` / `.auth` / `.prediction` | adresses des services (ou du repartiteur) |
| `medapp.php.base.url` | URL du endpoint PHP encodee dans le QR : `<base>/patient.php?id=12` |
| `medapp.qr.base.url` | ou sont servies les images (`<base>/<id>/<id>-qrcode.jpeg`) : Apache aujourd'hui, **CDN** plus tard |
| `medapp.db.*` | base du service (`url`, `user`, `password`, `pool`) |
| `medapp.predictor.class` | classe du modele de prediction |

## Brancher le vrai modele de prediction
1. Ecrire une classe qui implemente `mg.medapp.prediction.Predictor` (constructeur sans argument) : `predict(List<String>)` et `knownSymptoms()`.
2. Mettre son nom complet dans `prediction-service/config/prediction.properties` (`medapp.predictor.class=`), rebuild. Rien d'autre ne change.
`StubPredictor` est un **bouchon sans valeur medicale** (affiche "STUB" dans l'interface).

## Securite
En place : mots de passe PBKDF2, `PreparedStatement`, echappement `Html.esc` (XSS), CSRF sur tous les formulaires POST, anti brute-force (5 echecs = 60 s),
meme message pour login inconnu / mauvais mot de passe, cle de service comparee en temps constant, pas de stacktrace chez le client, pool de connexions,
infos publiques limitees (ni CIN, ni adresse, ni telephone, ni antecedents), cookie de session HttpOnly, **HTTPS** (certificat auto-signe, voir `scripts/enable-https.sh`).
A faire avant une vraie mise en production : changer `medapp.api.key` et les mots de passe de demo,
regeneration de l'id de session apres login (le framework n'expose pas la requete), compteur anti brute-force partage en base si plusieurs instances d'auth,
ne pas exposer les services internes (8082-8084) hors du reseau prive, cle de service en parametre (le framework ne donne pas acces aux en-tetes).

## Pieges du framework (respectes dans le code)
Formulaire avec objet (`Patient patient`) = `multipart/form-data` + `<multipart-config>` ; methode non REST = `ModelAndView` obligatoire ; pas de redirect natif
(`Web.redirect` + `redirect.jsp`) ; routes exactes (`?id=12`) ; `@RestAPI` sans code HTTP (`{"error":...}`) ; controleurs singletons (aucun champ modifiable) ;
`javac -parameters` ; servlet sur `/` (pas de fichiers statiques dans le WAR).

## Limites connues
- Pas de transaction distribuee : creation patient puis compte ; si le compte echoue, un bandeau le dit et la fiche permet de le recreer.
- Les controleurs `@RestAPI` renvoient HTTP 200 meme en cas d'erreur metier ; les clients (`ServiceClient`) lisent le champ `error`.
- Le nombre de WAR (4) et la separation `auth` / `patient` sont un choix de conception (voir `PLAN.md` section 0), pas une exigence verifiee du sujet.
