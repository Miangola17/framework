<?php
// Configuration du endpoint PHP. Aucune valeur en dur dans le code : variables d'environnement
// (SetEnv dans Apache, ou export avant `php -S`), avec des valeurs par defaut pour le dev local.
// Memes noms que cote Java (MEDAPP_URL_PATIENT, MEDAPP_API_KEY...).
function cfg(string $k, string $def): string {
    $v = getenv($k);
    return ($v === false || $v === '') ? $def : $v;
}

// patient-service (ou le repartiteur Apache devant ses instances) : appel serveur a serveur
define('PATIENT_API_URL', rtrim(cfg('MEDAPP_URL_PATIENT', 'http://localhost:8082/patient'), '/'));
define('API_KEY',         cfg('MEDAPP_API_KEY', 'change-me-please'));
// URL publique de la plateforme web (lien "Se connecter" affiche a l'utilisateur)
define('WEB_URL',         rtrim(cfg('MEDAPP_URL_WEB', 'http://localhost:8080/web'), '/'));
