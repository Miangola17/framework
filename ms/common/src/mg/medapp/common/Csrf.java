package mg.medapp.common;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import mg.framework.MySession;

/** Jeton anti-CSRF lie a la session. Formulaire : champ cache "csrf". Controleur POST : Csrf.valid(session, csrf). */
public final class Csrf {
    private static final SecureRandom RND = new SecureRandom();

    private Csrf() {}

    public static String token(MySession s) {
        Object t = s.get("csrf");
        if (t == null) {
            byte[] b = new byte[24];
            RND.nextBytes(b);
            t = Base64.getUrlEncoder().withoutPadding().encodeToString(b);
            s.add("csrf", t);
        }
        return t.toString();
    }

    public static boolean valid(MySession s, String sent) {
        Object t = s.get("csrf");
        return t != null && sent != null
                && MessageDigest.isEqual(t.toString().getBytes(StandardCharsets.UTF_8), sent.getBytes(StandardCharsets.UTF_8));
    }
}
