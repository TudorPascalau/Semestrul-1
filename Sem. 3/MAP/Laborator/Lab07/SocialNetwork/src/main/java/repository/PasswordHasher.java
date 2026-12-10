package repository;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

public final class PasswordHasher {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int ITERATIONS = 600_000;

    private PasswordHasher() {
    }

    /**
     * Derives a password hash with PBKDF2 and a fresh random salt.
     * @param password password to hash
     * @return the Base64-encoded salt and derived hash, separated by a colon
     * @throws NullPointerException if the password is null
     * @throws RepositoryException if the derived hash cannot be computed
     */
    public static String hash(String password) {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);

        Base64.Encoder encoder = Base64.getEncoder();
        return encoder.encodeToString(salt) + ":"
                + encoder.encodeToString(derive(password, salt));
    }

    /**
     * Checks a password against the salt and hash stored for an account.
     * @param password candidate password
     * @param storedHash encoded salt and hash to verify against
     * @return true if the password matches, or false if it differs or either input is missing or the stored value is malformed
     * @throws RepositoryException if the derived hash cannot be computed
     */
    public static boolean matches(String password, String storedHash) {
        if (password == null || storedHash == null) {
            return false;
        }

        String[] parts = storedHash.split(":", -1);
        if (parts.length != 2) {
            return false;
        }

        try {
            Base64.Decoder decoder = Base64.getDecoder();
            byte[] salt = decoder.decode(parts[0]);
            byte[] expected = decoder.decode(parts[1]);

            return salt.length == 16 && expected.length == 32
                    && MessageDigest.isEqual(expected, derive(password, salt));
        }
        catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static byte[] derive(String password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(
                password.toCharArray(), salt, ITERATIONS, 256);

        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec)
                    .getEncoded();
        }
        catch (GeneralSecurityException e) {
            throw new RepositoryException("Could not hash the password.", e);
        }
        finally {
            spec.clearPassword();
        }
    }
}
