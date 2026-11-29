package mg.medapp.common;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Verification de la cle partagee entre services (comparaison en temps constant). */
public final class ServiceKey {
    private ServiceKey() {}

    public static boolean ok(String key) {
        return key != null && MessageDigest.isEqual(key.getBytes(StandardCharsets.UTF_8), AppConfig.apiKey().getBytes(StandardCharsets.UTF_8));
    }
}
