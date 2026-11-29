package mg.medapp.common;

import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Hash PBKDF2 (JDK seul). Format : iterations:sel:hash (base64). */
public final class Passwords {
    private static final int ITER = 120_000;

    private Passwords() {}

    public static String hash(String mdp) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return ITER + ":" + Base64.getEncoder().encodeToString(salt) + ":" + Base64.getEncoder().encodeToString(pbkdf2(mdp, salt, ITER));
    }

    public static boolean verify(String mdp, String stored) {
        try {
            String[] p = stored.split(":");
            byte[] expected = Base64.getDecoder().decode(p[2]);
            return java.security.MessageDigest.isEqual(expected, pbkdf2(mdp, Base64.getDecoder().decode(p[1]), Integer.parseInt(p[0])));
        } catch (Exception e) {
            return false;
        }
    }

    private static byte[] pbkdf2(String mdp, byte[] salt, int iter) {
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(new PBEKeySpec(mdp.toCharArray(), salt, iter, 256)).getEncoded();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** java -cp medapp-common.jar mg.medapp.common.Passwords monMotDePasse  -> hash pour sql/auth/seed.sql */
    public static void main(String[] args) { System.out.println(hash(args[0])); }
}
