package clinicqueuesystem.service;

import clinicqueuesystem.errors.InvalidInputException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

/** Converts text typed in the GUI into checked values, so wrong input never reaches the data structures. */
public final class Validator {

    private Validator() { }

    public static int parseId(String text, String field) {
        if (text == null || text.trim().isEmpty()) throw new InvalidInputException(field + " is required");
        int value;
        try {
            value = Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new InvalidInputException(field + " must be a whole number, not \"" + text.trim() + "\"");
        }
        if (value <= 0) throw new InvalidInputException(field + " must be a positive number");
        return value;
    }

    public static String parseName(String text) {
        if (text == null || text.trim().isEmpty()) throw new InvalidInputException("Patient name cannot be empty");
        String name = text.trim();
        if (name.length() > 60) throw new InvalidInputException("Patient name must be at most 60 characters");
        return name;
    }

    public static int parsePriority(String text) {
        if (text == null) throw new InvalidInputException("Priority is required");
        String t = text.trim();
        if (t.startsWith("1")) return 1;
        if (t.startsWith("2")) return 2;
        throw new InvalidInputException("Priority must be 1 (urgent) or 2 (regular)");
    }

    public static LocalDate parseDate(String text) {
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException | NullPointerException e) {
            throw new InvalidInputException("Date must be in the form yyyy-mm-dd");
        }
    }

    public static LocalTime parseTime(String text) {
        try {
            return LocalTime.parse(text.trim());
        } catch (DateTimeParseException | NullPointerException e) {
            throw new InvalidInputException("Time must be in the form hh:mm");
        }
    }
}
