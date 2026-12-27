package qmm;

import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Password hashing for the local QMM demonstration. Legacy demo credentials are upgraded only after exact verification. */
final class PasswordSecurity {
    private static final int ITERATIONS = 600_000;
    private static final SecureRandom RANDOM = new SecureRandom();

    static String hash(String password) {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
        return "pbkdf2$" + ITERATIONS + "$" + encoder.encodeToString(salt)
            + "$" + encoder.encodeToString(derive(password, salt));
    }

    static boolean verify(String password, String encoded) {
        if (password == null || encoded == null) return false;
        try {
            String[] fields = encoded.split("\\$", -1);
            if (fields.length != 4 || !fields[0].equals("pbkdf2")
                    || !fields[1].equals(Integer.toString(ITERATIONS))) return false;
            byte[] salt = Base64.getUrlDecoder().decode(fields[2]);
            byte[] expected = Base64.getUrlDecoder().decode(fields[3]);
            if (salt.length != 16 || expected.length != 32) return false;
            return MessageDigest.isEqual(expected, derive(password, salt));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** Transitional login: never accept an encoded hash as a password. */
    static boolean verifyAndUpgrade(Connection connection, int id, String password, String stored) throws SQLException {
        if (password == null || stored == null) return false;
        if (stored.startsWith("pbkdf2$")) return verify(password, stored);
        if (!MessageDigest.isEqual(password.getBytes(StandardCharsets.UTF_8), stored.getBytes(StandardCharsets.UTF_8))) return false;
        // Compare the old value byte-for-byte, not with the database's case-insensitive collation.
        // Concurrent credential changes must not be overwritten.
        try (PreparedStatement update = connection.prepareStatement(
                "UPDATE users SET password = ? WHERE id = ? AND BINARY password = BINARY ?")) {
            update.setString(1, hash(password));
            update.setInt(2, id);
            update.setString(3, stored);
            return update.executeUpdate() == 1;
        }
    }

    private static byte[] derive(String password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, ITERATIONS, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (java.security.GeneralSecurityException e) {
            throw new IllegalStateException("Password hashing unavailable", e);
        } finally {
            spec.clearPassword();
        }
    }

    static boolean validAmount(double amount) {
        return Double.isFinite(amount) && amount > 0 && amount <= 1_000_000_000;
    }
}
