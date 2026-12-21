package lk.acpt.pos.exception;

import org.springframework.http.HttpStatus;

public class DiscountLimitExceededException extends ApiException {
    public DiscountLimitExceededException(String message) {
        super(HttpStatus.BAD_REQUEST, "DISCOUNT_LIMIT_EXCEEDED", message);
    }
}
