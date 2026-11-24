package com.skillswap.exception;

/** Thrown when a name, email, password or other user input is invalid. */
public class InvalidUserException extends SkillSwapException {
    private static final long serialVersionUID = 1L;

    public InvalidUserException(String message) {
        super(message);
    }
}
