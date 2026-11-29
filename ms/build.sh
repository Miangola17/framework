#!/bin/bash
# Usage : ./build.sh [module ...]      modules : web auth-service patient-service prediction-service (defaut : tous)
# Prerequis : JDK 17+, Tomcat 10+ (servlet-api.jar) -> TOMCAT_HOME=/chemin/tomcat   ou   SERVLET_API_JAR=/chemin/servlet-api.jar
# Sortie : dist/<module>.war   (le deploiement se fait avec scripts/instance.sh ou scripts/start-all.sh)
set -euo pipefail
cd "$(dirname "$0")"
ALL="web auth-service patient-service prediction-service"
MODULES="${*:-$ALL}"
SERVLET_API="${SERVLET_API_JAR:-${TOMCAT_HOME:-}/lib/servlet-api.jar}"
[ -f "$SERVLET_API" ] || { echo "servlet-api.jar introuvable : definis TOMCAT_HOME (Tomcat 10+) ou SERVLET_API_JAR."; exit 1; }
ls lib/postgresql*.jar >/dev/null 2>&1 || { echo "Il manque lib/postgresql-XX.jar (https://jdbc.postgresql.org/download/)."; exit 1; }

rm -rf build/common dist && mkdir -p build/common dist
# 1) module commun -> medapp-common.jar   (-parameters : le framework lit les noms des arguments)
CP_LIBS="$SERVLET_API:$(ls lib/*.jar | tr '\n' ':')"
find common/src -name '*.java' > build/common.txt
javac -encoding UTF-8 -parameters -cp "$CP_LIBS" -d build/common @build/common.txt
jar cf build/medapp-common.jar -C build/common .

# 2) un WAR par module
for M in $MODULES; do
  W="build/$M"; rm -rf "$W"; mkdir -p "$W/WEB-INF/classes" "$W/WEB-INF/lib"
  find "$M/src" -name '*.java' > "build/$M.txt"
  javac -encoding UTF-8 -parameters -cp "$CP_LIBS:build/medapp-common.jar" -d "$W/WEB-INF/classes" "@build/$M.txt"
  cp lib/framework.jar lib/gson-*.jar build/medapp-common.jar "$W/WEB-INF/lib/"
  case "$M" in auth-service|patient-service) cp lib/postgresql*.jar "$W/WEB-INF/lib/";; esac   # JDBC seulement la ou il y a une base
  case "$M" in patient-service) cp lib/zxing-*.jar "$W/WEB-INF/lib/";; esac   # QR generation
  cp -r "$M/webapp/"* "$W/"
  # config : <module>/config/*.properties  ->  WEB-INF/classes/medapp.properties (un fichier local config/local/<service>.properties a priorite)
  PROP=$(ls "$M"/config/*.properties | head -1)
  SVC=$(basename "$PROP" .properties)
  if [ -f "config/local/$SVC.properties" ]; then PROP="config/local/$SVC.properties"; fi
  cp "$PROP" "$W/WEB-INF/classes/medapp.properties"
  (cd "$W" && jar cf "../../dist/$M.war" .)
  echo "OK  dist/$M.war"
done
