package dev.kryzven.aethervisuals;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

public final class Sanitizer {
    public static final int MAX_TEXT = 24;

    public static <T> T clean(T o) {
        try {
            for (Field f : o.getClass().getFields()) {
                if (Modifier.isStatic(f.getModifiers())) continue;
                Range r = f.getAnnotation(Range.class);
                if (f.getType() == float.class) {
                    float v = f.getFloat(o);
                    if (r != null) f.setFloat(o, Float.isFinite(v) ? Math.clamp(v, r.min(), r.max()) : r.min());
                } else if (f.getType() == int.class) {
                    int v = f.getInt(o);
                    f.setInt(o, r != null ? Math.clamp(v, (int) r.min(), (int) r.max()) : v & 0xFFFFFF);
                } else if (f.getType().isEnum() && f.get(o) == null) {
                    f.set(o, f.getType().getEnumConstants()[0]);
                } else if (f.getType() == String.class) {
                    f.set(o, text((String) f.get(o)));
                }
            }
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
        return o;
    }

    /** No formatting codes, control or invisible characters. */
    public static String text(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        s.codePoints()
            .filter(c -> c != '§' && !Character.isISOControl(c) && Character.getType(c) != Character.FORMAT)
            .limit(MAX_TEXT).forEach(b::appendCodePoint);
        return b.toString().strip();
    }
}
