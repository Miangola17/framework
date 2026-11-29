#!/bin/bash
# Active la configuration HTTPS pour MedApp
# Necessite sudo pour activer les modules Apache et la configuration

set -e

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
PROJECT_DIR="$(dirname "$SCRIPT_DIR")"

echo "Activation des modules Apache SSL, proxy et headers..."
sudo a2enmod ssl proxy proxy_http headers

echo "Copie de la configuration HTTPS vers Apache..."
sudo cp "$PROJECT_DIR/apache/https.conf" /etc/apache2/sites-available/medapp-https.conf

echo "Activation du site HTTPS..."
sudo a2ensite medapp-https

echo "Test de la configuration Apache..."
sudo apache2ctl configtest

echo "Rechargement d'Apache..."
sudo systemctl reload apache2

echo ""
echo "HTTPS active ! Acces : https://localhost/web/"
echo "Note : le certificat est auto-signe, le navigateur affichera un avertissement."
