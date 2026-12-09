package org.hareshkumar.SpringRest.security;

import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

@Component
@Getter
@Slf4j
public class RsaKeyLoader {

    private final RSAPublicKey publicKey;
    private final RSAPrivateKey privateKey;

    public RsaKeyLoader(
            @Value("${rsa.public-key:}") String publicKeyBase64,
            @Value("${rsa.private-key:}") String privateKeyBase64) {

        if (publicKeyBase64 == null || publicKeyBase64.isBlank()
                || privateKeyBase64 == null || privateKeyBase64.isBlank()) {
            log.warn("RSA env vars not set. Generating ephemeral in-memory RSA keypair (DEV ONLY).");
            KeyPair kp = KeyGeneratorUtils.generateRsaKey();
            this.publicKey = (RSAPublicKey) kp.getPublic();
            this.privateKey = (RSAPrivateKey) kp.getPrivate();
            return;
        }

        try {
            KeyFactory kf = KeyFactory.getInstance("RSA");
            this.publicKey = parsePublicKey(kf, publicKeyBase64);
            this.privateKey = parsePrivateKey(kf, privateKeyBase64);
            log.info("Loaded persistent RSA keypair from environment variables.");
        } catch (Exception e) {
            throw new IllegalStateException("Failed to load RSA keys from environment variables", e);
        }
    }

    private RSAPublicKey parsePublicKey(KeyFactory kf, String base64) throws Exception {
        String pem = new String(Base64.getDecoder().decode(base64.trim()))
                .replace("-----BEGIN PUBLIC KEY-----", "")
                .replace("-----END PUBLIC KEY-----", "")
                .replaceAll("\\s+", "");
        byte[] decoded = Base64.getDecoder().decode(pem);
        return (RSAPublicKey) kf.generatePublic(new X509EncodedKeySpec(decoded));
    }

    private RSAPrivateKey parsePrivateKey(KeyFactory kf, String base64) throws Exception {
        String pem = new String(Base64.getDecoder().decode(base64.trim()))
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s+", "");
        byte[] decoded = Base64.getDecoder().decode(pem);
        return (RSAPrivateKey) kf.generatePrivate(new PKCS8EncodedKeySpec(decoded));
    }
}