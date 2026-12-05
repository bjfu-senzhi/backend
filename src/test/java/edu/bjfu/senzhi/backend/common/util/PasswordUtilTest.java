package edu.bjfu.senzhi.backend.common.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordUtilTest {

    private static final String RAW = "Senzhi@123";

    @Test
    void hashProducesExpectedFormat() {
        String hash = PasswordUtil.hash(RAW);
        assertTrue(hash.matches("^pbkdf2_sha256\\$65536\\$[0-9a-f]{32}\\$[0-9a-f]{64}$"),
                "摘要格式必须为 pbkdf2_sha256$65536$<saltHex>$<hashHex>，实际: " + hash);
    }

    @Test
    void hashIsSalted() {
        assertNotEquals(PasswordUtil.hash(RAW), PasswordUtil.hash(RAW), "同一口令两次摘要不得相同");
    }

    @Test
    void verifyAcceptsCorrectPassword() {
        assertTrue(PasswordUtil.verify(RAW, PasswordUtil.hash(RAW)));
    }

    @Test
    void verifyRejectsWrongPassword() {
        assertFalse(PasswordUtil.verify("wrong-password", PasswordUtil.hash(RAW)));
    }

    @Test
    void verifyRejectsNullAndEmptyInput() {
        String hash = PasswordUtil.hash(RAW);
        assertFalse(PasswordUtil.verify(null, hash));
        assertFalse(PasswordUtil.verify("", hash));
        assertFalse(PasswordUtil.verify(RAW, null));
        assertFalse(PasswordUtil.verify(RAW, ""));
    }

    @Test
    void verifyRejectsMalformedHash() {
        assertFalse(PasswordUtil.verify(RAW, "not-a-valid-hash"));
        assertFalse(PasswordUtil.verify(RAW, "md5$1$aa$bb"));
        assertFalse(PasswordUtil.verify(RAW, "pbkdf2_sha256$0$aabb$ccdd"), "迭代次数非正数必须拒绝");
        assertFalse(PasswordUtil.verify(RAW, "pbkdf2_sha256$65536$$"));
    }

    @Test
    void hashRejectsNullAndEmptyPassword() {
        assertThrows(IllegalArgumentException.class, () -> PasswordUtil.hash(null));
        assertThrows(IllegalArgumentException.class, () -> PasswordUtil.hash(""));
    }

    @Test
    void verifyAcceptsSeedHashFormatAndRejectsForgedIterations() {
        // 演示账号口令 Senzhi@123 的种子摘要（01_auth_seed.sql 使用同一格式）
        String seedHash = PasswordUtil.hash(RAW);
        assertTrue(PasswordUtil.verify(RAW, seedHash));
        String tampered = seedHash.replace("$65536$", "$65537$");
        assertFalse(PasswordUtil.verify(RAW, tampered), "迭代次数被篡改后必须校验失败");
    }
}
