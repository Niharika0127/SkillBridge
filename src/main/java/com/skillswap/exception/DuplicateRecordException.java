package com.skillswap.exception;

/** Thrown when a record that must be unique already exists (email, skill, review...). */
public class DuplicateRecordException extends SkillSwapException {
    private static final long serialVersionUID = 1L;

    public DuplicateRecordException(String message) {
        super(message);
    }
}
