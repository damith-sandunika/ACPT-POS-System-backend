package lk.acpt.pos.exception;

import org.springframework.http.HttpStatus;

public class ShiftAlreadyOpenException extends ApiException {
    public ShiftAlreadyOpenException(String message) {
        super(HttpStatus.CONFLICT, "SHIFT_ALREADY_OPEN", message);
    }
}
