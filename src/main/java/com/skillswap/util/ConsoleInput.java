package com.skillswap.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * Safe console reading. Bad input (letters instead of numbers, wrong date format...)
 * never crashes the program: the user is simply asked again.
 */
public class ConsoleInput {
    private final Scanner scanner = new Scanner(System.in);

    public String readLine(String prompt) {
        System.out.print(prompt);
        try {
            return scanner.nextLine().trim();
        } catch (NoSuchElementException e) {        // input stream closed (Ctrl+D / piped input ended)
            System.out.println("\nInput closed. Goodbye!");
            System.exit(0);
            return "";
        }
    }

    public int readInt(String prompt) {
        while (true) {
            String text = readLine(prompt);
            try {
                return Integer.parseInt(text);      // wrapper class parsing
            } catch (NumberFormatException e) {
                System.out.println("[X]  Please enter a whole number.");
            }
        }
    }

    public int readInt(String prompt, int min, int max) {
        while (true) {
            int value = readInt(prompt);
            if (value >= min && value <= max) {
                return value;
            }
            System.out.println("[X]  Please enter a number between " + min + " and " + max + ".");
        }
    }

    /** Returns defaultValue when the user just presses Enter. */
    public double readDouble(String prompt, double defaultValue) {
        while (true) {
            String text = readLine(prompt);
            if (text.isEmpty()) {
                return defaultValue;
            }
            try {
                return Double.parseDouble(text);
            } catch (NumberFormatException e) {
                System.out.println("[X]  Please enter a number such as 1 or 1.5.");
            }
        }
    }

    public LocalDateTime readDateTime(String prompt) {
        while (true) {
            String text = readLine(prompt + " (" + DateUtil.PATTERN + "): ");
            try {
                return LocalDateTime.parse(text, DateUtil.FORMAT);
            } catch (DateTimeParseException e) {
                System.out.println("[X]  Use the format " + DateUtil.PATTERN + ", e.g. 2026-12-18 16:00");
            }
        }
    }

    public boolean readYesNo(String prompt) {
        while (true) {
            String text = readLine(prompt + " (y/n): ").toLowerCase();
            if (text.equals("y") || text.equals("yes")) return true;
            if (text.equals("n") || text.equals("no")) return false;
            System.out.println("[X]  Please type y or n.");
        }
    }
}
