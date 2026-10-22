package dev.jarlens.util;

/** Small formatting helpers shared by the CLI and the reports. */
public final class Format {

    private Format() {}

    /** Human-readable byte count, e.g. "12.4 MB". */
    public static String bytes(long n) {
        if (n < 0) {
            return "n/a";
        }
        if (n < 1024) {
            return n + " B";
        }
        double v = n;
        String[] units = {"KB", "MB", "GB", "TB"};
        String unit = "B";
        for (String u : units) {
            v /= 1024.0;
            unit = u;
            if (v < 1024.0) {
                break;
            }
        }
        return String.format("%.1f %s", v, unit);
    }

    /** Parse "10KB", "2MB", "512" into bytes. */
    public static long parseSize(String text) {
        String t = text.trim().toUpperCase();
        long mult = 1;
        if (t.endsWith("KB")) {
            mult = 1024L;
            t = t.substring(0, t.length() - 2);
        } else if (t.endsWith("MB")) {
            mult = 1024L * 1024L;
            t = t.substring(0, t.length() - 2);
        } else if (t.endsWith("GB")) {
            mult = 1024L * 1024L * 1024L;
            t = t.substring(0, t.length() - 2);
        } else if (t.endsWith("B")) {
            t = t.substring(0, t.length() - 1);
        }
        return Long.parseLong(t.trim()) * mult;
    }
}
