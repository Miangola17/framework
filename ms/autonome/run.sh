#!/bin/bash
# Usage : MEDAPP_API_KEY=... MEDAPP_QR_DIR=/var/www/html/qrcodes ./run.sh [--force] [--every 60]
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p out
javac -encoding UTF-8 -cp "lib/*" -d out QrGenerator.java
exec java -Djava.awt.headless=true -cp "out:lib/*" QrGenerator "$@"
