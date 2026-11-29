#!/bin/bash
cd "$(dirname "$0")/.."
for d in run/*/; do n=$(basename "$d"); [ -f "$d/tomcat.pid" ] && { CATALINA_BASE="$PWD/$d" CATALINA_PID="$PWD/$d/tomcat.pid" ; kill "$(cat "$d/tomcat.pid")" 2>/dev/null && echo "arrete $n"; }; done
