import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import java.awt.image.BufferedImage;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.EnumMap;
import java.util.Map;
import javax.imageio.ImageIO;

/**
 * Programme AUTONOME (main) : recupere les patients via l'API Java, genere un QR code par patient
 * et le sauvegarde dans  <QR_DIR>/<id>/<id>-qrcode.jpeg.
 * Le QR contient seulement l'URL du endpoint PHP :  <PHP_BASE_URL>/patient.php?id=<id>
 *
 * Configuration (variables d'environnement, rien en dur) :
 *   MEDAPP_URL_PATIENT   (patient-service ou repartiteur ; defaut http://localhost:8082/patient)
 *   MEDAPP_API_KEY       (la meme cle que medapp.api.key des services et que PHP)
 *   MEDAPP_PHP_BASE_URL  (defaut http://localhost/medapp-php)
 *   MEDAPP_QR_DIR        (defaut ./qrcodes ; en prod : le dossier servi par Apache)
 * Options : --force (regenere tout)   --every <secondes> (boucle : tourne en continu)
 */
public class QrGenerator {

    static String env(String k, String def) {
        String v = System.getenv(k);
        return (v == null || v.isBlank()) ? def : v.trim();
    }

    public static void main(String[] args) throws Exception {
        boolean force = false;
        int every = 0;
        for (int i = 0; i < args.length; i++) {
            if (args[i].equals("--force")) force = true;
            if (args[i].equals("--every") && i + 1 < args.length) every = Integer.parseInt(args[++i]);
        }
        String api = env("MEDAPP_URL_PATIENT", "http://localhost:8082/patient");
        String key = env("MEDAPP_API_KEY", "change-me-please");
        String php = env("MEDAPP_PHP_BASE_URL", "http://localhost/medapp-php");
        Path qrDir = Paths.get(env("MEDAPP_QR_DIR", "./qrcodes"));

        do {
            try {
                int n = runOnce(api, key, php, qrDir, force);
                System.out.println("[QR] termine : " + n + " nouveau(x) QR code(s).");
            } catch (Exception e) {
                System.err.println("[QR] erreur : " + e.getMessage());
                if (every == 0) System.exit(1);
            }
            force = false; // en mode boucle, --force ne vaut que pour le 1er passage
            if (every > 0) Thread.sleep(every * 1000L);
        } while (every > 0);
    }

    static int runOnce(String api, String key, String php, Path qrDir, boolean force) throws Exception {
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        String url = api + "/api/internal/patients?key=" + URLEncoder.encode(key, StandardCharsets.UTF_8);
        HttpResponse<String> resp = http.send(
                HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(15)).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (resp.statusCode() != 200) throw new IllegalStateException("API HTTP " + resp.statusCode());
        JsonElement root = JsonParser.parseString(resp.body());
        if (!root.isJsonArray()) throw new IllegalStateException("reponse API inattendue : " + resp.body());

        int created = 0;
        JsonArray patients = root.getAsJsonArray();
        for (JsonElement el : patients) {
            JsonObject p = el.getAsJsonObject();
            long id = p.get("id").getAsLong();
            Path dir = qrDir.resolve(String.valueOf(id));
            Path file = dir.resolve(id + "-qrcode.jpeg");
            if (Files.exists(file) && !force) continue;       // deja genere

            String content = php + "/patient.php?id=" + id;   // l'info du QR : juste l'URL PHP + id
            Files.createDirectories(dir);                      // repertoire = id du patient
            writeQr(content, file);
            System.out.println("[QR] " + file + "  ->  " + content);
            created++;
        }
        return created;
    }

    static void writeQr(String content, Path file) throws Exception {
        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
        hints.put(EncodeHintType.MARGIN, 2);
        BitMatrix m = new QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 400, 400, hints);
        BufferedImage img = MatrixToImageWriter.toBufferedImage(m);   // RGB -> compatible JPEG
        if (!ImageIO.write(img, "jpeg", file.toFile())) throw new IllegalStateException("ecriture JPEG impossible");
    }
}
