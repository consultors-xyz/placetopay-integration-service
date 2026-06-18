package ec.placetopay.integration.shared.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDateTime;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
        boolean success,
        T data,
        List<ErrorDetail> errors,
        Metadata metadata) {

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, data, null, Metadata.now());
    }

    public static <T> ApiResponse<T> error(List<ErrorDetail> errors) {
        return new ApiResponse<>(false, null, errors, Metadata.now());
    }

    public static <T> ApiResponse<T> error(String code, String message) {
        return error(List.of(new ErrorDetail(code, message)));
    }

    public record ErrorDetail(String code, String message) {}

    public record Metadata(LocalDateTime timestamp) {
        public static Metadata now() {
            return new Metadata(LocalDateTime.now());
        }
    }
}
