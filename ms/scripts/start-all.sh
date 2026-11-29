#!/bin/bash
# Demarre les 4 services, chacun dans son Tomcat : patient :8082, auth :8083, prediction :8084, web :8080
cd "$(dirname "$0")/.."
for m in patient auth prediction web; do scripts/instance.sh start $m || exit 1; done
echo; echo "Application : http://localhost:8080/web/   (medecin / medecin123)"
