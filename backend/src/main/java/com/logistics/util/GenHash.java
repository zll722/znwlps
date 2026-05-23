package com.logistics.util;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * 临时工具：生成BCrypt hash用于数据库初始化
 */
public class GenHash {
    public static void main(String[] args) {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        String[] passwords = {"admin123", "user123", "driver123"};
        for (String pwd : passwords) {
            System.out.println(pwd + " -> " + encoder.encode(pwd));
        }
        // 验证SQL中现有hash
        String existingHash = "$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBpwTpyYMGcyCa";
        System.out.println("existing hash matches admin123: " + encoder.matches("admin123", existingHash));
        System.out.println("existing hash matches 123456: " + encoder.matches("123456", existingHash));
        System.out.println("existing hash matches password: " + encoder.matches("password", existingHash));
    }
}
