package com.game.util;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * 密码加密工具类
 *
 * <p>新注册/升级使用 PBKDF2WithHmacSHA256（每用户随机盐，120000 次迭代），
 * 格式：{@code pbkdf2$迭代次数$base64盐$base64哈希}；
 * 登录校验同时兼容历史 MD5 密文，保证旧数据与 SQL 脚本导入的账号仍可登录。</p>
 */
public class MD5Util {

    private static final int ITERATIONS = 120000;
    private static final int SALT_LEN = 16;
    private static final int KEY_LEN = 256;

    /** 对明文进行 MD5 加密，返回 32 位十六进制字符串（兼容旧数据） */
    public static String md5(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("MD5 算法不可用", e);
        }
    }

    /** 使用 PBKDF2 生成带随机盐的密码密文 */
    public static String encode(String plain) {
        byte[] salt = new byte[SALT_LEN];
        new SecureRandom().nextBytes(salt);
        return pbkdf2(plain, salt, ITERATIONS);
    }

    /** 校验明文密码是否匹配存储的密文（自动识别 PBKDF2 / MD5） */
    public static boolean matches(String plain, String stored) {
        if (plain == null || stored == null) {
            return false;
        }
        if (stored.startsWith("pbkdf2$")) {
            String[] parts = stored.split("\\$");
            if (parts.length != 4) {
                return false;
            }
            try {
                int iterations = Integer.parseInt(parts[1]);
                byte[] salt = Base64.getDecoder().decode(parts[2]);
                String calc = pbkdf2(plain, salt, iterations);
                return MessageDigest.isEqual(
                        calc.getBytes(StandardCharsets.UTF_8),
                        stored.getBytes(StandardCharsets.UTF_8));
            } catch (Exception e) {
                return false;
            }
        }
        return md5(plain).equals(stored);
    }

    /** 计算 PBKDF2WithHmacSHA256 密文 */
    private static String pbkdf2(String plain, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(plain.toCharArray(), salt, iterations, KEY_LEN);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            byte[] hash = factory.generateSecret(spec).getEncoded();
            return "pbkdf2$" + iterations
                    + "$" + Base64.getEncoder().encodeToString(salt)
                    + "$" + Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            throw new RuntimeException("PBKDF2 加密失败", e);
        } finally {
            spec.clearPassword();
        }
    }
}
