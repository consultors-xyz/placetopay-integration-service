package ec.placetopay.integration.infrastructure.webhook;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

/**
 * Verifica firmas de webhooks de PlaceToPay.
 * <p>
 * Fórmula oficial:
 * <pre>HEX(SHA-256(requestId + status.status + status.date + secretKey))</pre>
 * <p>
 * Soporta SHA-256 (prefijo {@code sha256:}) y SHA-1 (sin prefijo, legacy).
 * Si el algoritmo esperado por el prefijo falla, se intenta el otro como fallback
 * para cubrir migraciones silenciosas del emisor.
 */
@Slf4j
@Component
public class WebhookSignatureVerifier {

    /**
     * Verifica la firma del webhook contra el secretKey.
     *
     * @return {@link VerificationResult} con el resultado de la verificación.
     */
    public VerificationResult verify(String requestId, String status, String date,
            String signature, String secretKey) {

        if (signature == null || signature.isBlank()) {
            log.warn("Webhook signature is null or blank for requestId: {}", requestId);
            return VerificationResult.invalid("signature is missing");
        }

        String receivedSignature = extractSignature(signature);

        // Orden de intento: primario según prefijo, secundario como fallback
        List<String> algorithmsToTry = signature.startsWith("sha256:")
                ? List.of("SHA-256", "SHA-1")
                : List.of("SHA-1", "SHA-256");

        return algorithmsToTry.stream()
                .map(alg -> tryMatch(alg, requestId, status, date, receivedSignature, secretKey))
                .flatMap(Optional::stream)
                .findFirst()
                .map(VerificationResult::valid)
                .orElseGet(() -> {
                    log.warn("Signature verification failed for requestId: {} with both SHA-1 and SHA-256",
                            requestId);
                    return VerificationResult.invalid("signature does not match SHA-1 or SHA-256");
                });
    }

    /**
     * Extrae el hash de la firma, removiendo el prefijo {@code sha256:} si existe.
     */
    private String extractSignature(String signature) {
        return signature.startsWith("sha256:")
                ? signature.substring(7)
                : signature;
    }

    /**
     * Intenta verificar la firma con un algoritmo específico.
     *
     * @return el nombre del algoritmo si coincide, {@link Optional#empty()} si no.
     */
    private Optional<String> tryMatch(String algorithm, String requestId, String status,
            String date, String receivedSignature, String secretKey) {
        String generated = generateSignature(algorithm, requestId, status, date, secretKey);
        if (generated != null && generated.equalsIgnoreCase(receivedSignature)) {
            log.debug("Webhook signature matched with {} for requestId: {}", algorithm, requestId);
            return Optional.of(algorithm);
        }
        return Optional.empty();
    }

    /**
     * Genera la firma esperada según PlaceToPay:
     * HEX(SHA-256(requestId + status + date + secretKey)).
     * <p>
     * Expuesto para endpoints de prueba que necesitan generar firmas válidas.
     *
     * @param status valor de {@code status.status} en el webhook (ej. "APPROVED")
     */
    public String generateSignature(String requestId, String status, String date, String secretKey) {
        return generateSignature("SHA-256", requestId, status, date, secretKey);
    }

    private String generateSignature(String algorithm, String requestId,
            String status, String date, String secretKey) {
        try {
            String input = requestId + status + date + secretKey;
            MessageDigest digest = MessageDigest.getInstance(algorithm);
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            log.error("Algorithm {} not available: {}", algorithm, e.getMessage());
            return null;
        }
    }

    public record VerificationResult(boolean valid, String algorithm, String reason) {

        public static VerificationResult valid(String algorithm) {
            return new VerificationResult(true, algorithm, null);
        }

        public static VerificationResult invalid(String reason) {
            return new VerificationResult(false, null, reason);
        }
    }
}
