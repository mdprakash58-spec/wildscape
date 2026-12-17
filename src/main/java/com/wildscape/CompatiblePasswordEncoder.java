package com.wildscape;

import org.bouncycastle.crypto.generators.SCrypt;
import org.bouncycastle.crypto.generators.PKCS5S2ParametersGenerator;
import org.bouncycastle.crypto.digests.SHA256Digest;
import org.bouncycastle.crypto.params.KeyParameter;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

/** Accepts existing Werkzeug scrypt hashes and upgrades successful logins to BCrypt. */
public class CompatiblePasswordEncoder implements PasswordEncoder {
    private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder();

    @Override
    public String encode(CharSequence rawPassword) { return bcrypt.encode(rawPassword); }

    @Override
    public boolean matches(CharSequence rawPassword, String encodedPassword) {
        if (encodedPassword == null) return false;
        if (encodedPassword.startsWith("$2a$") || encodedPassword.startsWith("$2b$") || encodedPassword.startsWith("$2y$")) {
            return bcrypt.matches(rawPassword, encodedPassword);
        }
        try {
            String[] parts = encodedPassword.split("\\$", -1);
            if (parts.length != 3) return false;
            byte[] expected = HexFormat.of().parseHex(parts[2]);
            if (expected.length < 16 || expected.length > 64) return false;

            if (parts[0].startsWith("pbkdf2:")) {
                String[] parameters = parts[0].split(":");
                if (parameters.length != 3 || !parameters[1].equalsIgnoreCase("sha256")) return false;
                int iterations = Integer.parseInt(parameters[2]);
                if (iterations < 1 || iterations > 2_000_000) return false;
                PKCS5S2ParametersGenerator generator = new PKCS5S2ParametersGenerator(new SHA256Digest());
                generator.init(rawPassword.toString().getBytes(StandardCharsets.UTF_8),
                    parts[1].getBytes(StandardCharsets.UTF_8), iterations);
                byte[] actual = ((KeyParameter) generator.generateDerivedParameters(expected.length * 8)).getKey();
                return MessageDigest.isEqual(expected, actual);
            }
            if (!parts[0].startsWith("scrypt:")) return false;
            String[] parameters = parts[0].substring("scrypt:".length()).split(":");
            if (parameters.length != 3) return false;
            int n = Integer.parseInt(parameters[0]);
            int r = Integer.parseInt(parameters[1]);
            int p = Integer.parseInt(parameters[2]);
            if (n < 2 || n > (1 << 20) || Integer.bitCount(n) != 1 || r < 1 || r > 32 || p < 1 || p > 16) {
                return false;
            }
            byte[] actual = SCrypt.generate(rawPassword.toString().getBytes(StandardCharsets.UTF_8),
                parts[1].getBytes(StandardCharsets.UTF_8), n, r, p, expected.length);
            return MessageDigest.isEqual(expected, actual);
        } catch (RuntimeException exception) {
            return false;
        }
    }

    @Override
    public boolean upgradeEncoding(String encodedPassword) {
        return encodedPassword == null || !encodedPassword.startsWith("$2a$");
    }
}
