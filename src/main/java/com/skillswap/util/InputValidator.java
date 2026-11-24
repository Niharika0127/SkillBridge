package com.skillswap.util;

import com.skillswap.exception.BusinessRuleException;
import com.skillswap.exception.InvalidUserException;

/**
 * Validates and normalises text input using plain String methods
 * (trim, isBlank, toLowerCase, indexOf, lastIndexOf, contains, substring, replaceAll...).
 * Every method returns the CLEANED value or throws a meaningful exception.
 */
public final class InputValidator {
    private InputValidator() { }

    public static String normalizeName(String raw) throws InvalidUserException {
        if (raw == null || raw.isBlank()) {
            throw new InvalidUserException("Name must not be blank.");
        }
        String name = raw.trim().replaceAll("\\s+", " ");      // collapse repeated spaces
        if (name.length() < 2 || name.length() > 80) {
            throw new InvalidUserException("Name must be between 2 and 80 characters.");
        }
        for (char c : name.toCharArray()) {
            boolean allowed = Character.isLetter(c) || c == ' ' || c == '.' || c == '\'' || c == '-';
            if (!allowed) {
                throw new InvalidUserException("Name may contain only letters, spaces, '.', '-' and apostrophes.");
            }
        }
        return name;
    }

    public static String normalizeEmail(String raw) throws InvalidUserException {
        if (raw == null || raw.isBlank()) {
            throw new InvalidUserException("Email must not be blank.");
        }
        String email = raw.trim().toLowerCase();                // emails are case-insensitive
        int at = email.indexOf('@');
        if (email.contains(" ") || at <= 0 || at != email.lastIndexOf('@')) {
            throw new InvalidUserException("Invalid email '" + raw.trim() + "'. Example: asha@college.edu");
        }
        String domain = email.substring(at + 1);
        int dot = domain.lastIndexOf('.');
        if (dot <= 0 || dot == domain.length() - 1 || email.length() > 120) {
            throw new InvalidUserException("Invalid email '" + raw.trim() + "'. Example: asha@college.edu");
        }
        return email;
    }

    public static String normalizeDepartment(String raw) throws InvalidUserException {
        if (raw == null || raw.isBlank()) {
            throw new InvalidUserException("Department must not be blank (e.g. CSE, IT, ECE).");
        }
        String dept = raw.trim().toUpperCase();
        if (dept.length() > 60) {
            throw new InvalidUserException("Department must be at most 60 characters.");
        }
        return dept;
    }

    public static String normalizeBio(String raw) throws InvalidUserException {
        String bio = raw == null ? "" : raw.trim();
        if (bio.length() > 500) {
            throw new InvalidUserException("Bio must be at most 500 characters.");
        }
        return bio;
    }

    public static void validatePassword(String password) throws InvalidUserException {
        if (password == null || password.length() < 6) {
            throw new InvalidUserException("Password must be at least 6 characters.");
        }
    }

    public static String normalizeSkillName(String raw) throws BusinessRuleException {
        if (raw == null || raw.isBlank()) {
            throw new BusinessRuleException("Skill name must not be blank.");
        }
        String name = raw.trim().replaceAll("\\s+", " ");
        if (name.length() > 80) {
            throw new BusinessRuleException("Skill name must be at most 80 characters.");
        }
        return name;
    }

    public static String normalizeCategory(String raw) {
        return (raw == null || raw.isBlank()) ? "General" : raw.trim();
    }

    /** Rating is an Integer (wrapper) because it may be null when parsing fails. */
    public static int validateRating(Integer rating) throws BusinessRuleException {
        if (rating == null || rating < 1 || rating > 5) {
            throw new BusinessRuleException("Rating must be a whole number from 1 to 5.");
        }
        return rating;      // auto-unboxing
    }

    public static String normalizeText(String raw, String label, int maxLength) throws BusinessRuleException {
        if (raw == null || raw.isBlank()) {
            throw new BusinessRuleException(label + " must not be blank.");
        }
        String text = raw.trim();
        if (text.length() > maxLength) {
            throw new BusinessRuleException(label + " must be at most " + maxLength + " characters.");
        }
        return text;
    }
}
