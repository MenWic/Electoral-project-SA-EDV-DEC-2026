package gt.edu.cunoc.electoral.elections.domain;

import java.util.Locale;

// Los códigos de elección, centro y mesa se guardan en mayúsculas: "gt-2027" y "GT-2027" son la misma elección.
public final class Codes {
    private Codes() { }

    public static String normalize(String code) {
        return code.strip().toUpperCase(Locale.ROOT);
    }
}
