#!/bin/bash
# Cree les 2 bases (une par service) + l'utilisateur medapp, puis charge schema + donnees de demo.
# Usage : ./scripts/db-setup.sh            (PSQL_ADMIN='psql -U postgres -h localhost' par defaut ; sous Linux : PSQL_ADMIN="sudo -u postgres psql")
#         SKIP_SEED=1 ./scripts/db-setup.sh   (sans donnees de demo)
set -uo pipefail
cd "$(dirname "$0")/.."
ADMIN="${PSQL_ADMIN:-psql -U postgres -h localhost}"
DBUSER=medapp; DBPASS=medapp
$ADMIN -qc "CREATE USER $DBUSER WITH PASSWORD '$DBPASS'" 2>/dev/null || true
for pair in "medapp_patient:patient" "medapp_auth:auth"; do
  DB="${pair%%:*}"; DIR="${pair##*:}"
  $ADMIN -qc "CREATE DATABASE $DB OWNER $DBUSER" 2>/dev/null || echo "(base $DB deja presente)"
  export PGPASSWORD=$DBPASS
  psql -q -h localhost -U $DBUSER -d "$DB" -v ON_ERROR_STOP=1 -f "sql/$DIR/schema.sql"
  if [ -z "${SKIP_SEED:-}" ]; then
    # donnees de demo seulement si la table est vide
    N=$(psql -tA -h localhost -U $DBUSER -d "$DB" -c "SELECT count(*) FROM $( [ $DIR = patient ] && echo patient || echo utilisateur )")
    [ "$N" = "0" ] && psql -q -h localhost -U $DBUSER -d "$DB" -f "sql/$DIR/seed.sql"
  fi
  echo "OK $DB"
done
