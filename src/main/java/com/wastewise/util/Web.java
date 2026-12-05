package com.wastewise.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.regex.Pattern;

/** Small helpers for escaping, formatting and validating web input. */
public final class Web {
    private Web() {}
    public static final DateTimeFormatter HUMAN = DateTimeFormatter.ofPattern("dd MMM, hh:mm a", Locale.ENGLISH);
    public static final DateTimeFormatter INPUT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");
    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE = Pattern.compile("^(\\+91[- ]?)?[6-9][0-9]{9}$");
    private static final Pattern PIN = Pattern.compile("^[1-9][0-9]{5}$");

    /** HTML-escape for output (prevents cross-site scripting). */
    public static String h(Object o) {
        if (o == null) return "";
        String s = o.toString();
        StringBuilder sb = new StringBuilder(s.length() + 16);
        for (char c : s.toCharArray()) {
            switch (c) {
                case '&': sb.append("&amp;"); break;
                case '<': sb.append("&lt;"); break;
                case '>': sb.append("&gt;"); break;
                case '"': sb.append("&quot;"); break;
                case '\'': sb.append("&#39;"); break;
                default: sb.append(c);
            }
        }
        return sb.toString();
    }

    public static boolean validEmail(String s) { return s != null && s.length() <= 120 && EMAIL.matcher(s).matches(); }
    public static boolean validPhone(String s) { return s != null && PHONE.matcher(s).matches(); }
    public static boolean validPin(String s) { return s != null && PIN.matcher(s).matches(); }
    public static boolean len(String s, int min, int max) { return s != null && s.length() >= min && s.length() <= max; }

    public static LocalDateTime parseDT(String s) {
        try { return (s == null || s.isBlank()) ? null : LocalDateTime.parse(s.trim()); }
        catch (DateTimeParseException e) { return null; }
    }
    public static String fmt(LocalDateTime t) { return t == null ? "-" : t.format(HUMAN); }
    public static String input(LocalDateTime t) { return t == null ? "" : t.format(INPUT); }
    public static String nowInput() { return LocalDateTime.now().format(INPUT); }
}
