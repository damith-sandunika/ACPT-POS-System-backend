package lk.acpt.pos.exception;

import org.springframework.http.HttpStatus;

public class InsufficientStockException extends ApiException {
    public InsufficientStockException(String message) {
        super(HttpStatus.BAD_REQUEST, "INSUFFICIENT_STOCK", message);
    }
}
