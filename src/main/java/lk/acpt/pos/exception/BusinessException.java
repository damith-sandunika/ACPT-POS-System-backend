package lk.acpt.pos.exception;

import org.springframework.http.HttpStatus;

public class BusinessException extends ApiException {
    public BusinessException(String message) {
        super(HttpStatus.BAD_REQUEST, "BUSINESS_RULE_VIOLATION", message);
    }
}
