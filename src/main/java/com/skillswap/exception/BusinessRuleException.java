package com.skillswap.exception;

/** Thrown when any other business rule is broken (wrong status change, teacher does not teach the skill...). */
public class BusinessRuleException extends SkillSwapException {
    private static final long serialVersionUID = 1L;

    public BusinessRuleException(String message) {
        super(message);
    }
}
