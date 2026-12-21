package lk.acpt.pos.exception;

import org.springframework.http.HttpStatus;

public class CategoryInUseException extends ApiException {
    public CategoryInUseException(String message) {
        super(HttpStatus.CONFLICT, "CATEGORY_IN_USE", message);
    }
}
