package ec.placetopay.integration.infrastructure.gateway.placetopay;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Representa un error de autenticación devuelto por PlaceToPay.
 * @see <a href="https://docs.placetopay.dev/checkout/authentication/">PlaceToPay Authentication Docs</a>
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PlaceToPayAuthError(
        String status,
        String reason,
        String message,
        String date) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AuthErrorBody(
            @JsonProperty("status") PlaceToPayAuthError status) {
    }

    /**
     * Mapea el código de error (reason) a un mensaje descriptivo en español.
     */
    public String toDescriptiveMessage() {
        if (reason == null) return message != null ? message : "Error desconocido";

        return switch (reason) {
            case "100" -> "[100] UsernameToken no proporcionado — encabezado de autorización mal formado";
            case "101" -> "[101] Login no existe — el identificador de sitio no se encuentra en el ambiente";
            case "102" -> "[102] TranKey no coincide — el hash SHA-256 es incorrecto. Verifica: rawNonce + seed + secretKey";
            case "103" -> "[103] Seed expirada — la fecha tiene más de 5 minutos de diferencia con el servidor. Usa NTP.";
            case "104" -> "[104] Sitio inactivo — el comercio está deshabilitado";
            case "105" -> "[105] Sitio expirado — el contrato del comercio ha vencido";
            case "106" -> "[106] Credenciales expiradas — login y/o secretKey han caducado";
            case "107" -> "[107] UsernameToken mal definido — no cumple con el encabezado WSSE";
            case "200" -> "[200] Omitir autenticación SOAP";
            case "10001" -> "[10001] Error interno — contacte a Soporte PlaceToPay";
            default  -> "[" + reason + "] " + (message != null ? message : "Error de autenticación");
        };
    }

    /**
     * Sugiere una acción correctiva según el código de error.
     */
    public String toSuggestion() {
        if (reason == null) return "Verifica las credenciales y la generación del auth.";

        return switch (reason) {
            case "100", "107" -> "Verifica que el Content-Type sea application/json y que los 4 campos auth (login, tranKey, nonce, seed) estén presentes.";
            case "101" -> "Confirma que el login sea correcto y corresponda al ambiente (test o producción).";
            case "102" -> "Revisa el algoritmo: tranKey = Base64(SHA-256(rawNonce + seed + secretKey)). El rawNonce es el valor sin codificar.";
            case "103" -> "Sincroniza el reloj del servidor con NTP. El seed debe estar en ISO 8601 con zona horaria.";
            case "104", "105", "106" -> "Contacta a PlaceToPay para reactivar el comercio o renovar credenciales.";
            case "200" -> "No aplica — este código indica omitir auth SOAP.";
            case "10001" -> "Contacta a soporte@placetopay.com con el requestId y seed enviados.";
            default  -> "Revisa los logs de auth generados y compáralos con el dashboard de PlaceToPay.";
        };
    }
}
