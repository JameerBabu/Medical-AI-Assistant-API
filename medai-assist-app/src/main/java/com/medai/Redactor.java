package com.medai;

import java.util.regex.Pattern;

/** Safety net only. It cannot detect names or addresses. */
public final class Redactor {
    private static final Pattern EMAIL = Pattern.compile("[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+");
    private static final Pattern ID = Pattern.compile(
            "(?i)\\b(MRN|UHID|IP ?No|OP ?No|Aadhaar|SSN)\\b\\.?\\s*[:#-]?\\s*[A-Z]{0,4}\\d[\\w/-]*");
    private static final Pattern PHONE = Pattern.compile("(?<![\\w.])\\+?\\d(?:[ -]?\\d){9,12}(?![\\w.])");

    private Redactor() {}

    public static String clean(String text) {
        if (text == null) return null;
        String out = EMAIL.matcher(text).replaceAll("[email removed]");
        out = ID.matcher(out).replaceAll("[ID removed]");
        return PHONE.matcher(out).replaceAll("[number removed]");
    }
}
