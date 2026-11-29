package mg.medapp.auth.controllers;

import java.util.concurrent.ConcurrentHashMap;
import mg.medapp.common.AppConfig;

/**
 * Anti brute-force en memoire : apres N echecs sur un login, blocage pendant X secondes.
 * (Par instance : avec plusieurs instances d'auth-service, mettre le compteur en base.)
 */
final class LoginGuard {
    private static final ConcurrentHashMap<String, long[]> STATE = new ConcurrentHashMap<>(); // login -> {echecs, finBlocageMs}

    private LoginGuard() {}

    private static int max() { try { return Integer.parseInt(AppConfig.get("medapp.auth.max.failures", "5")); } catch (NumberFormatException e) { return 5; } }
    private static long lockMs() { try { return Long.parseLong(AppConfig.get("medapp.auth.lock.seconds", "60")) * 1000L; } catch (NumberFormatException e) { return 60_000L; } }

    static boolean locked(String login) {
        long[] s = STATE.get(login);
        return s != null && s[1] > System.currentTimeMillis();
    }

    static void failure(String login) {
        if (STATE.size() > 10_000) STATE.clear(); // borne la memoire
        STATE.compute(login, (k, s) -> {
            if (s == null || (s[1] != 0 && s[1] <= System.currentTimeMillis())) s = new long[]{0, 0};
            s[0]++;
            if (s[0] >= max()) { s[0] = 0; s[1] = System.currentTimeMillis() + lockMs(); }
            return s;
        });
    }

    static void success(String login) { STATE.remove(login); }
}
