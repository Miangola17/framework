package mg.medapp.patient;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.EnumMap;
import java.util.Map;
import javax.imageio.ImageIO;

/** Generation de QR code integree dans patient-service. */
public class QrGenerator {
    
    public static void generate(long patientId, String phpBaseUrl, Path qrDir) throws Exception {
        Path dir = qrDir.resolve(String.valueOf(patientId));
        Path file = dir.resolve(patientId + "-qrcode.jpeg");
        
        if (Files.exists(file)) return; // deja genere
        
        String content = phpBaseUrl + "/patient.php?id=" + patientId;
        Files.createDirectories(dir);
        writeQr(content, file);
    }
    
    private static void writeQr(String content, Path file) throws Exception {
        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
        hints.put(EncodeHintType.MARGIN, 2);
        BitMatrix m = new QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 400, 400, hints);
        BufferedImage img = MatrixToImageWriter.toBufferedImage(m);
        if (!ImageIO.write(img, "jpeg", file.toFile())) throw new IllegalStateException("ecriture JPEG impossible");
    }
}
