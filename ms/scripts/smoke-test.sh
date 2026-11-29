#!/bin/bash
# Test de fumee de bout en bout : login, roles (401/403), CRUD, CSRF, API, QR, PHP, prediction, panne d'un service.
# Prerequis : services demarres (scripts/start-all.sh), Apache configure (apache/medapp.conf), bases chargees.
# Usage : scripts/smoke-test.sh [--with-outage]       Variables : WEB PATIENT PHP QR_DIR QR_URL KEY
cd "$(dirname "$0")/.."
WEB="${WEB:-http://localhost:8080/web}";  PATIENT="${PATIENT:-http://localhost:8082/patient}"
PHP="${PHP:-http://localhost/medapp-php}"; QR_DIR="${QR_DIR:-/var/www/qrcodes}"; QR_URL="${QR_URL:-http://localhost/qrcodes}"
KEY="${KEY:-change-me-please}"
J1=$(mktemp); J2=$(mktemp); trap 'rm -f $J1 $J2' EXIT
PASS=0; FAIL=0
check() { # check "description" valeur_attendue valeur_obtenue
  if [ "$2" = "$3" ]; then PASS=$((PASS+1)); echo "  ok   $1"; else FAIL=$((FAIL+1)); echo "  FAIL $1   (attendu '$2', obtenu '$3')"; fi; }
has() { # has "description" "texte" "contenu"
  if printf '%s' "$3" | grep -q -F -- "$2"; then PASS=$((PASS+1)); echo "  ok   $1"; else FAIL=$((FAIL+1)); echo "  FAIL $1   (introuvable : $2)"; fi; }
hasnt() {
  if printf '%s' "$3" | grep -q -F -- "$2"; then FAIL=$((FAIL+1)); echo "  FAIL $1   (present : $2)"; else PASS=$((PASS+1)); echo "  ok   $1"; fi; }
code() { curl -s -o /dev/null -w '%{http_code}' "$@"; }
redir() { curl -s -o /dev/null -w '%{http_code} %{redirect_url}' "$@"; }
csrf() { curl -s -b "$1" -c "$1" "$2" | grep -o 'name="csrf" value="[^"]*"' | head -1 | sed 's/.*value="//; s/"$//'; }

echo "== 1. Services"
for u in "$PATIENT" "${AUTH:-http://localhost:8083/auth}" "${PRED:-http://localhost:8084/prediction}"; do check "ping $u" 200 "$(code $u/api/ping)"; done
check "web /home" 200 "$(code $WEB/home)"

echo "== 2. Acces sans login"
check "/patients -> 401" 401 "$(code $WEB/patients)"
check "/mon-dossier -> 401" 401 "$(code $WEB/mon-dossier)"
check "/prediction -> 401" 401 "$(code $WEB/prediction)"
has   "API patient sans cle refusee" 'cle invalide' "$(curl -s $PATIENT/api/patients)"

echo "== 3. Login medecin (via auth-service)"
T=$(csrf $J1 $WEB/login)
has   "jeton CSRF present sur /login" "" "$T"
R=$(redir -b $J1 -c $J1 -d "login=medecin&mdp=faux&csrf=$T" $WEB/login); has "mauvais mot de passe -> /login?err=1" "/login?err=1" "$R"
R=$(redir -b $J1 -c $J1 -d "login=medecin&mdp=medecin123&csrf=FAUX" $WEB/login); has "CSRF invalide -> refuse" "/login?err=1" "$R"
R=$(redir -b $J1 -c $J1 -d "login=medecin&mdp=medecin123&csrf=$T" $WEB/login); has "login medecin -> /patients" "/patients" "$R"
has   "liste des patients (patient-service)" "Rakoto" "$(curl -s -b $J1 $WEB/patients)"

echo "== 4. CRUD patient (formulaires multipart + CSRF)"
T=$(csrf $J1 $WEB/patients/nouveau)
check "creation sans CSRF refusee" "Formulaire expire" "$(curl -s -b $J1 -F 'patient.nom=X' -F 'patient.prenom=Y' $WEB/patients/creer | grep -o 'Formulaire expire' | head -1)"
has   "creation invalide -> erreurs affichees" "Nom obligatoire" "$(curl -s -b $J1 -F csrf=$T -F 'patient.nom=' -F 'patient.prenom=X' -F 'patient.dateNaissance=abc' -F 'patient.sexe=M' $WEB/patients/creer)"
R=$(redir -b $J1 -F csrf=$T -F 'patient.nom=Smoke' -F 'patient.prenom=Test' -F 'patient.dateNaissance=2000-01-05' -F 'patient.sexe=F' -F 'patient.groupeSanguin=B+' \
     --form-string 'patient.allergies=<script>alert(1)</script>' -F 'patient.antecedents=Diabete type 2 (SECRET-ANTECEDENT)' -F 'patient.cin=999 888' -F loginCompte=smoke.user -F mdpCompte=secret12 $WEB/patients/creer)
has   "creation -> redirection vers la fiche" "/patients/fiche?id=" "$R"
ID=$(printf '%s' "$R" | sed -n 's/.*id=\([0-9]*\).*/\1/p'); echo "       (patient cree : id=$ID)"
FICHE=$(curl -s -b $J1 "$WEB/patients/fiche?id=$ID")
has   "fiche : nom" "Smoke" "$FICHE"
has   "fiche : XSS echappe" "&lt;script&gt;alert(1)&lt;/script&gt;" "$FICHE"
hasnt "fiche : pas de script injecte" "<script>alert(1)" "$FICHE"
R=$(redir -b $J1 -F csrf=$T -F "patient.id=$ID" -F 'patient.nom=SmokeModifie' -F 'patient.prenom=Test' -F 'patient.dateNaissance=2000-01-05' -F 'patient.sexe=F' -F 'patient.groupeSanguin=B+' \
     -F 'patient.antecedents=Diabete type 2 (SECRET-ANTECEDENT)' -F 'patient.cin=999 888' $WEB/patients/modifier)
has   "modification -> fiche" "/patients/fiche?id=$ID" "$R"
has   "modification visible" "SmokeModifie" "$(curl -s -b $J1 "$WEB/patients/fiche?id=$ID")"

echo "== 5. Role patient (compte cree par le medecin)"
T2=$(csrf $J2 $WEB/login)
R=$(redir -b $J2 -c $J2 -d "login=smoke.user&mdp=secret12&csrf=$T2" $WEB/login); has "login patient -> /mon-dossier" "/mon-dossier" "$R"
has   "mon-dossier : son propre dossier" "SmokeModifie" "$(curl -s -b $J2 $WEB/mon-dossier)"
check "patient : /patients -> 403" 403 "$(code -b $J2 $WEB/patients)"
check "patient : fiche d'un autre -> 403" 403 "$(code -b $J2 "$WEB/patients/fiche?id=1")"
check "patient : /prediction -> 403" 403 "$(code -b $J2 $WEB/prediction)"

echo "== 6. Prediction (web -> prediction-service)"
check "page prediction" 200 "$(code -b $J1 $WEB/prediction)"
TP=$(csrf $J1 $WEB/prediction)
has   "classification" "grippe" "$(curl -s -b $J1 --data-urlencode 'symptomes=fievre, toux, courbatures' -d "csrf=$TP" $WEB/prediction/analyser)"
has   "avertissement 'pas un diagnostic'" "PAS un diagnostic" "$(curl -s -b $J1 --data-urlencode 'symptomes=fievre' -d "csrf=$TP" $WEB/prediction/analyser)"

echo "== 7. QR codes (programme autonome) + PHP + Apache"
MEDAPP_QR_DIR="$QR_DIR" MEDAPP_API_KEY="$KEY" MEDAPP_URL_PATIENT="$PATIENT" MEDAPP_PHP_BASE_URL="$PHP" ./autonome/run.sh >/dev/null 2>&1
check "fichier $QR_DIR/$ID/$ID-qrcode.jpeg" yes "$([ -s "$QR_DIR/$ID/$ID-qrcode.jpeg" ] && echo yes || echo no)"
check "image servie par Apache" "200 image/jpeg" "$(curl -s -o /dev/null -w '%{http_code} %{content_type}' $QR_URL/$ID/$ID-qrcode.jpeg)"
PAGE=$(curl -s "$PHP/patient.php?id=$ID")
has   "PHP : infos d'urgence" "SmokeModifie" "$PAGE"
has   "PHP : groupe sanguin" "B+" "$PAGE"
hasnt "PHP : PAS d'antecedents" "SECRET-ANTECEDENT" "$PAGE"
hasnt "PHP : PAS de CIN" "999 888" "$PAGE"
check "PHP : id inconnu -> 404" 404 "$(code "$PHP/patient.php?id=999999")"
check "PHP : id invalide -> 400" 400 "$(code "$PHP/patient.php?id=abc")"
has   "fiche (connecte) : image du QR" "/$ID/$ID-qrcode.jpeg" "$(curl -s -b $J1 "$WEB/patients/fiche?id=$ID")"
has   "fiche (connecte) : dossier complet" "SECRET-ANTECEDENT" "$(curl -s -b $J1 "$WEB/patients/fiche?id=$ID")"

echo "== 8. Suppression (patient-service + compte dans auth-service)"
R=$(redir -b $J1 -d "id=$ID&csrf=$T" $WEB/patients/supprimer); has "suppression -> /patients" "/patients" "$R"
has   "patient supprime" "introuvable" "$(curl -s $PATIENT/api/patient?id=$ID\&key=$KEY)"
T3=$(csrf $J2 $WEB/login); R=$(redir -b $J2 -c $J2 -d "login=smoke.user&mdp=secret12&csrf=$T3" $WEB/login); has "son compte est supprime aussi" "err=1" "$R"
rm -rf "$QR_DIR/$ID"

if [ "$1" = "--with-outage" ]; then
  echo "== 9. Panne de patient-service"
  scripts/instance.sh stop patient >/dev/null 2>&1
  OUT=$(curl -s -b $J1 -w ' HTTP%{http_code}' $WEB/patients)
  has   "message propre (pas de stacktrace)" "momentanement indisponible" "$OUT"
  hasnt "aucune stacktrace Java" "Exception" "$OUT"
  check "les pages publiques marchent encore" 200 "$(code $WEB/home)"
  scripts/instance.sh start patient >/dev/null 2>&1
  check "apres redemarrage, la liste revient" yes "$(curl -s -b $J1 $WEB/patients | grep -q Rakoto && echo yes || echo no)"
fi
echo; echo "Resultat : $PASS ok, $FAIL echec(s)"; [ "$FAIL" = 0 ]
