#!/bin/bash
# Demonstration : on monte en charge UN SEUL service (patient-service) sans toucher aux autres.
# Prerequis : services demarres (start-all.sh) + apache/patient-balancer.conf actif (repartiteur sur :8090).
# Usage : scripts/demo-scale.sh
cd "$(dirname "$0")/.."
BAL="${BALANCER:-http://localhost:8090/patient}"
count() { # count N : N requetes via le repartiteur, compte par instance
  for i in $(seq 1 "$1"); do curl -s -m 5 "$BAL/api/ping" | sed -n 's/.*"instance":"\([^"]*\)".*/\1/p'; echo; done | grep . | sort | uniq -c | sed 's/^/    /'
}
echo "1) Une seule instance de patient-service :"; count 10
echo; echo "2) On ajoute une 2e instance du MEME service (port 8092) ; web, auth, prediction ne bougent pas :"
scripts/instance.sh start patient 8092 patient-8092
sleep 2; count 20
echo; echo "3) Panne : on arrete la 1re instance (8082) -> l'application continue sur l'autre :"
scripts/instance.sh stop patient 8082 patient-8082 >/dev/null
OK=0; for i in $(seq 1 10); do c=$(curl -s -m 5 -o /dev/null -w '%{http_code}' "$BAL/api/ping"); [ "$c" = 200 ] && OK=$((OK+1)); done
echo "    $OK/10 requetes reussies"; count 10
echo; echo "4) On relance l'instance arretee (Apache la reintegre sous ~5 s : retry=5) :"
scripts/instance.sh start patient 8082 patient-8082
sleep 6; count 10
echo; echo "Etat :"; for n in patient-8082 patient-8092 auth-8083 prediction-8084 web-8080; do echo "    $n : $( [ -f run/$n/tomcat.pid ] && kill -0 $(cat run/$n/tomcat.pid) 2>/dev/null && echo 'en marche' || echo arrete )"; done
