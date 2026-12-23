package lk.acpt.pos.exception;

import org.springframework.http.HttpStatus;

public class TableInUseException extends ApiException {
    public TableInUseException(String message) {
        super(HttpStatus.CONFLICT, "TABLE_IN_USE", message);
    }
}
