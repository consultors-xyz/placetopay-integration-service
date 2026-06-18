package ec.placetopay.integration.infrastructure.gateway.placetopay;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;

import org.springframework.stereotype.Component;
import ec.placetopay.integration.infrastructure.gateway.placetopay.dto.PlaceToPayAuthDto;

/**
 * Construye el objeto de autenticación WS-Security requerido por PlaceToPay.
 * <p>
 * El algoritmo sigue el estándar:
 * <pre>tranKey = Base64(SHA-256(rawNonce16bytes + seedUtf8 + secretKeyUtf8))</pre>
 */
@Component
public class PlaceToPayAuthBuilder {

    private static final int NONCE_BYTES = 16;
    private static final DateTimeFormatter SEED_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssxxx");

    private final SecureRandom secureRandom = new SecureRandom();

    /**
     * Construye el DTO de autenticación para una petición a PlaceToPay.
     *
     * @param login     identificador del sitio (se aplica trim defensivo)
     * @param secretKey llave secreta del sitio (se aplica trim defensivo)
     * @return PlaceToPayAuthDto con login, tranKey, nonce y seed listos para enviar
     */
    public PlaceToPayAuthDto build(String login, String secretKey) {
        byte[] rawNonce = generateNonce();
        String seed = generateSeed();
        byte[] tranKeyInput = concatForSigning(rawNonce, seed, secretKey.trim());
        String tranKey = sha256ThenBase64(tranKeyInput);

        return new PlaceToPayAuthDto(
                login.trim(),
                tranKey,
                Base64.getEncoder().encodeToString(rawNonce),
                seed);
    }

    private byte[] generateNonce() {
        byte[] nonce = new byte[NONCE_BYTES];
        secureRandom.nextBytes(nonce);
        return nonce;
    }

    private String generateSeed() {
        return ZonedDateTime.now().format(SEED_FORMATTER);
    }

    private byte[] concatForSigning(byte[] rawNonce, String seed, String secretKey) {
        byte[] seedBytes = seed.getBytes(StandardCharsets.UTF_8);
        byte[] keyBytes = secretKey.getBytes(StandardCharsets.UTF_8);
        byte[] input = new byte[rawNonce.length + seedBytes.length + keyBytes.length];
        System.arraycopy(rawNonce, 0, input, 0, rawNonce.length);
        System.arraycopy(seedBytes, 0, input, rawNonce.length, seedBytes.length);
        System.arraycopy(keyBytes, 0, input, rawNonce.length + seedBytes.length, keyBytes.length);
        return input;
    }

    private String sha256ThenBase64(byte[] input) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(input);
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available in this JVM", e);
        }
    }
}
