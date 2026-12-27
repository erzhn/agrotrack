package io.github.erzhn.agrotrack.common;

/** Данные верны сами по себе, но мешают тем, что уже есть в базе. */
public class ConflictException extends RuntimeException {

    private final String field;

    /** @param field поле формы, рядом с которым нужно показать ошибку */
    public ConflictException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
