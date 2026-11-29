#!/bin/bash
# Demarre / arrete UNE instance Tomcat dediee a UN service (un CATALINA_BASE par instance).
# Usage : scripts/instance.sh start|stop|status <web|auth|patient|prediction> [port] [nom-instance]
#   ex  : scripts/instance.sh start patient            -> :8082/patient
#         scripts/instance.sh start patient 8092 p2    -> 2e instance du MEME service (montee en charge)
# Variables : TOMCAT_HOME (defaut /usr/share/tomcat10)  RUN_DIR (defaut ./run)
set -euo pipefail
cd "$(dirname "$0")/.."
ACTION="${1:?start|stop|status}"; MODULE="${2:?web|auth|patient|prediction}"
case "$MODULE" in
  web)        PORT=8080; CTX=web;        WAR=web.war;;
  patient)    PORT=8082; CTX=patient;    WAR=patient-service.war;;
  auth)       PORT=8083; CTX=auth;       WAR=auth-service.war;;
  prediction) PORT=8084; CTX=prediction; WAR=prediction-service.war;;
  *) echo "module inconnu : $MODULE"; exit 1;;
esac
PORT="${3:-$PORT}"; NAME="${4:-$MODULE-$PORT}"
CATALINA_HOME="${TOMCAT_HOME:-/usr/share/tomcat10}"; export CATALINA_HOME
BASE="${RUN_DIR:-$PWD/run}/$NAME"; export CATALINA_BASE="$BASE" CATALINA_PID="$BASE/tomcat.pid"
PING="/$CTX/api/ping"; [ "$MODULE" = web ] && PING="/$CTX/home"

case "$ACTION" in
  start)
    if [ -f "$CATALINA_PID" ] && kill -0 "$(cat "$CATALINA_PID")" 2>/dev/null; then echo "$NAME deja demarre (port $PORT)"; exit 0; fi
    [ -f "dist/$WAR" ] || { echo "dist/$WAR absent : lance ./build.sh"; exit 1; }
    rm -rf "$BASE"; mkdir -p "$BASE"/{conf,webapps,logs,temp,work,lib}
    CONF_SRC="$CATALINA_HOME/conf"; [ -f "$CONF_SRC/server.xml" ] || CONF_SRC=/etc/tomcat10
    cp -r "$CONF_SRC"/* "$BASE/conf/"
    # port HTTP propre ; port d'arret desactive (-1) : on arrete par le PID
    sed -i "s/<Connector port=\"8080\"/<Connector port=\"$PORT\"/; s/<Server port=\"[0-9-]*\"/<Server port=\"-1\"/" "$BASE/conf/server.xml"
    cp "dist/$WAR" "$BASE/webapps/$CTX.war"
    export JAVA_OPTS="${JAVA_OPTS:-} -Dmedapp.instance=$NAME -Djava.awt.headless=true"
    SETSID=""; command -v setsid >/dev/null 2>&1 && SETSID=setsid   # detache du terminal (survit a la fermeture du shell)
    $SETSID "$CATALINA_HOME/bin/catalina.sh" start >"$BASE/logs/start.out" 2>&1 </dev/null
    for i in $(seq 1 60); do
      if [ "$(curl -s -o /dev/null -w '%{http_code}' "http://localhost:$PORT$PING")" = "200" ]; then echo "OK $NAME  http://localhost:$PORT/$CTX/"; exit 0; fi
      sleep 1
    done
    echo "ECHEC demarrage $NAME : voir $BASE/logs"; exit 1;;
  stop)
    if [ -f "$CATALINA_PID" ] && kill -0 "$(cat "$CATALINA_PID")" 2>/dev/null; then
      kill "$(cat "$CATALINA_PID")"; for i in $(seq 1 15); do kill -0 "$(cat "$CATALINA_PID")" 2>/dev/null || break; sleep 1; done
      kill -9 "$(cat "$CATALINA_PID")" 2>/dev/null || true; echo "arrete $NAME"
    else echo "$NAME n'est pas demarre"; fi;;
  status)
    if [ -f "$CATALINA_PID" ] && kill -0 "$(cat "$CATALINA_PID")" 2>/dev/null; then echo "$NAME : en marche (port $PORT)"; else echo "$NAME : arrete"; fi;;
esac
