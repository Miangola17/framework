<?php
// Endpoint ouvert par le scan du QR :  /patient.php?id=12
// Role : appeler patient-service (Java) (infos NON completes) et afficher les infos d'urgence.
// Le dossier complet n'est accessible qu'apres connexion sur la plateforme Java.
require __DIR__ . '/config.php';

function h($v): string { return htmlspecialchars((string)($v ?? ''), ENT_QUOTES, 'UTF-8'); }

$id = $_GET['id'] ?? '';
$data = null; $erreur = null;

if (!ctype_digit($id)) {
    http_response_code(400);
    $erreur = 'Identifiant invalide.';
} else {
    $url = PATIENT_API_URL . '/api/public/patient?id=' . urlencode($id) . '&key=' . urlencode(API_KEY);
    $ctx = stream_context_create(['http' => ['timeout' => 5, 'ignore_errors' => true]]);
    $raw = @file_get_contents($url, false, $ctx);
    if ($raw === false) {
        http_response_code(502);
        $erreur = 'Service patient indisponible.';
    } else {
        $data = json_decode($raw, true);
        if (!is_array($data) || isset($data['error'])) {
            http_response_code(404);
            $erreur = 'Patient introuvable.';
            $data = null;
        }
    }
}
?><!DOCTYPE html>
<html lang="fr"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>Infos patient</title>
<style>
 body{font:17px/1.5 system-ui,sans-serif;max-width:520px;margin:24px auto;padding:0 16px;background:#f5f7fa;color:#1f2933}
 .card{background:#fff;border:1px solid #d9e0e7;border-radius:10px;padding:20px} .err{color:#c92a2a}
 .allergie{background:#fff3bf;border-radius:6px;padding:8px} a.btn{display:inline-block;margin-top:12px;padding:8px 14px;background:#0b7285;color:#fff;border-radius:6px;text-decoration:none}
 @media (prefers-color-scheme:dark){body{background:#12181f;color:#e6ebf0}.card{background:#1a232c;border-color:#2c3945}.allergie{background:#5c4a00}}
</style></head><body>
<div class="card">
<?php if ($erreur): ?>
  <h2 class="err"><?= h($erreur) ?></h2>
<?php else: ?>
  <h2><?= h($data['nom']) ?> <?= h($data['prenom']) ?> <small>#<?= h($data['id']) ?></small></h2>
  <p><b>Naissance :</b> <?= h($data['dateNaissance']) ?> &nbsp; <b>Sexe :</b> <?= h($data['sexe']) ?></p>
  <p><b>Groupe sanguin :</b> <?= h($data['groupeSanguin'] ?: 'non renseigne') ?></p>
  <p class="allergie"><b>Allergies :</b> <?= h($data['allergies'] ?: 'aucune connue') ?></p>
  <p><small>Informations d'urgence uniquement. Le dossier complet (antecedents...) necessite une connexion.</small></p>
  <a class="btn" href="<?= h(WEB_URL) ?>/login">Se connecter pour le dossier complet</a>
<?php endif; ?>
</div></body></html>
