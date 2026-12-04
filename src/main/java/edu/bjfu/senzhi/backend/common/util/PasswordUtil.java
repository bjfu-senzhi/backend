package edu.bjfu.senzhi.backend.common.util;

// 格式：pbkdf2_sha256$65536$<saltHex>$<hashHex>
//（`PBKDF2WithHmacSHA256`、`65536` 迭代、16 字节随机盐，兼容 `01_auth_seed.sql` 摘要格式，使用 `MessageDigest.isEqual` 比对）

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class PasswordUtil {
    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final String FORMAT_PREFIX = "pbkdf2_sha256";
    private static final int ITERATIONS = 65536;
    private static final int SALT_BYTES = 16;
    private static final int HASH_BYTES = 256;

    private static final SecureRandom RANDOM = new SecureRandom();
//    private static final char[] HEX_CHARS = "0123456789abcdef".toCharArray();

    private PasswordUtil() {}

    public static String hash(String rawPassword) {
        if (rawPassword == null || rawPassword.isEmpty()) {
            throw new IllegalArgumentException("rawPassword is null or empty");
        }
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        byte[] hash = pbkdf2(rawPassword, salt, ITERATIONS, HASH_BYTES);
        return FORMAT_PREFIX + "$" + ITERATIONS + "$" + toHex(salt) + "$" + toHex(hash);
    }

    public static boolean verify(String rawPassword, String hashedPassword) {
        if (rawPassword == null || rawPassword.isEmpty() ||  hashedPassword == null || hashedPassword.isEmpty()) {
            return false;
        }
        String[] temp = hashedPassword.split("\\$");
        if (temp.length != 4 || !FORMAT_PREFIX.equals(temp[0])) {
            return false;
        }
        try {
            int iterations = Integer.parseInt(temp[1]);
            if (iterations <= 0) {
                return false;
            }

            byte[] salt = fromHex(temp[2]);
            byte[] expectedHash = fromHex(temp[3]);
            if (salt.length == 0 || expectedHash.length == 0) {
                return false;
            }

            byte[] hash = pbkdf2(rawPassword, salt, iterations, expectedHash.length * 8);

            return MessageDigest.isEqual(expectedHash, hash);
        } catch (IllegalArgumentException e) {
            return false;
        }

    }

    private static byte[] pbkdf2(String password, byte[] salt, int iterations, int keyLengthBits) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, keyLengthBits);
        try {
            SecretKeyFactory skf = SecretKeyFactory.getInstance(ALGORITHM);
            return skf.generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("PBKDF2 hashing failed", e);
        } finally {
            spec.clearPassword();
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder stringBuilder = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            stringBuilder.append(String.format("%02x", b));
        }
        return stringBuilder.toString();
    }

    private static byte[] fromHex(String hex) {
        byte[] bytes = new byte[hex.length() / 2];
        for (int i = 0; i < hex.length(); i += 2) {
            int high = Character.digit(hex.charAt(i), 16);
            int low  = Character.digit(hex.charAt(i + 1), 16);
            bytes[i >> 1] = (byte) (high << 4 | low);
        }
        return bytes;
    }
}
