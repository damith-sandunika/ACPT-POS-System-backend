package lk.acpt.pos.exception;

import org.springframework.http.HttpStatus;

public class AccountDisabledException extends ApiException {
    public AccountDisabledException(String message) {
        super(HttpStatus.UNAUTHORIZED, "ACCOUNT_DISABLED", message);
    }
}
