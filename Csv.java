package dailynest;

import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;

/** Minimal CSV helper so the data files open cleanly in Microsoft Excel. */
final class Csv {
    private Csv() {}

    static String esc(String s) {
        if (s == null) return "";
        s = s.replace('\r', ' ').replace('\n', ' ');
        if (s.contains(",") || s.contains("\"")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    static String row(Object... fields) {
        StringJoiner j = new StringJoiner(",");
        for (Object o : fields) j.add(esc(String.valueOf(o)));
        return j.toString();
    }

    static List<String> parse(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quoted) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        sb.append('"');
                        i++;
                    } else {
                        quoted = false;
                    }
                } else {
                    sb.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == ',') {
                out.add(sb.toString());
                sb.setLength(0);
            } else {
                sb.append(c);
            }
        }
        out.add(sb.toString());
        return out;
    }
}
