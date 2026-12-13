package edu.bjfu.senzhi.backend.module.audit.service;

import edu.bjfu.senzhi.backend.common.exception.BizException;
import edu.bjfu.senzhi.backend.common.exception.ErrorCode;
import org.springframework.stereotype.Component;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

/** 使用 JDK 自带的 AES-GCM。主密钥只从服务器环境变量读取。 */
@Component
public class ApiKeyCrypto {
    private SecretKeySpec masterKey() {
        String value = System.getenv("SENZHI_API_CONFIG_KEY");
        try {
            byte[] key = Base64.getDecoder().decode(value == null ? "" : value);
            if (key.length == 16 || key.length == 32) {
                return new SecretKeySpec(key, "AES");
            }
        } catch (IllegalArgumentException e) {
            // 不把密钥内容放进异常信息。
        }
        throw new BizException(ErrorCode.INTERNAL_ERROR, "服务器尚未正确配置接口加密主密钥");
    }

    public String encrypt(String plaintext) {
        SecretKeySpec key = masterKey();
        try {
            byte[] iv = new byte[12];
            new SecureRandom().nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(128, iv));
            byte[] encrypted = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            return "v1:" + Base64.getEncoder().encodeToString(iv) + ":"
                    + Base64.getEncoder().encodeToString(encrypted);
        } catch (Exception e) {
            throw new BizException(ErrorCode.INTERNAL_ERROR, "接口密钥加密失败");
        }
    }

    // 仅供后端调用接口时使用，不能通过 Controller 返回。
    public String decrypt(String stored) {
        SecretKeySpec key = masterKey();
        try {
            String[] parts = stored.split(":");
            if (parts.length != 3 || !"v1".equals(parts[0])) {
                throw new IllegalArgumentException();
            }
            byte[] iv = Base64.getDecoder().decode(parts[1]);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, iv));
            return new String(cipher.doFinal(Base64.getDecoder().decode(parts[2])), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new BizException(ErrorCode.INTERNAL_ERROR, "接口密钥解密失败");
        }
    }
}
