package com.skillswap.exception;

/** Thrown when a teacher's time slot is already reserved. */
public class SlotUnavailableException extends SkillSwapException {
    private static final long serialVersionUID = 1L;

    public SlotUnavailableException(String message) {
        super(message);
    }
}
