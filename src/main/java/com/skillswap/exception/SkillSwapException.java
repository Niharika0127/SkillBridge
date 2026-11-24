package com.skillswap.exception;

/**
 * Base class of all SkillSwap business exceptions (an exception HIERARCHY).
 * It is a CHECKED exception, so callers must either catch it or declare "throws".
 */
public class SkillSwapException extends Exception {
    private static final long serialVersionUID = 1L;

    public SkillSwapException(String message) {
        super(message);
    }
}
