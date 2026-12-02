package com.sgr.utilitytools_v1.util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Leitor/gravador de JSON pequeno e completo (RFC 8259), sem dependências.
 *
 * <p>Tipos produzidos por {@link #parse}: {@code Map<String,Object>} (ordem preservada), {@code List<Object>},
 * {@code String}, {@code Long} (inteiros), {@code Double} (demais números), {@code Boolean} e {@code null}.
 * Ao contrário de uma regex, entende chaves e barras invertidas dentro de textos ({@code "${HOME}"},
 * {@code "C:\\temp\\new"}), escapes {@code \\uXXXX} e estruturas aninhadas.
 */
public final class Json {

    /** Erro de sintaxe, com a posição aproximada no texto. */
    public static final class JsonException extends RuntimeException {
        public JsonException(String message) {
            super(message);
        }
    }

    private static final int MAX_DEPTH = 64;

    private Json() {}

    // ==================== LEITURA ====================

    public static Object parse(String text) {
        Parser p = new Parser(text);
        p.skipWhitespace();
        Object value = p.readValue(0);
        p.skipWhitespace();
        if (!p.atEnd()) {
            throw p.error("conteúdo inesperado depois do valor JSON");
        }
        return value;
    }

    private static final class Parser {
        private final String s;
        private int pos;

        Parser(String s) {
            this.s = s;
        }

        boolean atEnd() {
            return pos >= s.length();
        }

        JsonException error(String message) {
            return new JsonException(message + " (posição " + pos + ")");
        }

        void skipWhitespace() {
            while (pos < s.length()) {
                char c = s.charAt(pos);
                if (c == ' ' || c == '\t' || c == '\n' || c == '\r' || c == '\uFEFF') pos++;
                else break;
            }
        }

        Object readValue(int depth) {
            if (depth > MAX_DEPTH) throw error("JSON aninhado demais");
            if (atEnd()) throw error("fim inesperado do texto");
            char c = s.charAt(pos);
            return switch (c) {
                case '{' -> readObject(depth);
                case '[' -> readArray(depth);
                case '"' -> readString();
                case 't' -> literal("true", Boolean.TRUE);
                case 'f' -> literal("false", Boolean.FALSE);
                case 'n' -> literal("null", null);
                default -> {
                    if (c == '-' || (c >= '0' && c <= '9')) yield readNumber();
                    throw error("caractere inesperado '" + c + "'");
                }
            };
        }

        Object literal(String word, Object value) {
            if (!s.startsWith(word, pos)) throw error("valor inválido");
            pos += word.length();
            return value;
        }

        Map<String, Object> readObject(int depth) {
            Map<String, Object> map = new LinkedHashMap<>();
            pos++; // {
            skipWhitespace();
            if (peek() == '}') {
                pos++;
                return map;
            }
            while (true) {
                skipWhitespace();
                if (peek() != '"') throw error("esperava o nome de um campo");
                String key = readString();
                skipWhitespace();
                if (peek() != ':') throw error("esperava ':'");
                pos++;
                skipWhitespace();
                map.put(key, readValue(depth + 1));
                skipWhitespace();
                char c = peek();
                pos++;
                if (c == '}') return map;
                if (c != ',') throw error("esperava ',' ou '}'");
            }
        }

        List<Object> readArray(int depth) {
            List<Object> list = new ArrayList<>();
            pos++; // [
            skipWhitespace();
            if (peek() == ']') {
                pos++;
                return list;
            }
            while (true) {
                skipWhitespace();
                list.add(readValue(depth + 1));
                skipWhitespace();
                char c = peek();
                pos++;
                if (c == ']') return list;
                if (c != ',') throw error("esperava ',' ou ']'");
            }
        }

        char peek() {
            if (atEnd()) throw error("fim inesperado do texto");
            return s.charAt(pos);
        }

        String readString() {
            pos++; // "
            StringBuilder sb = new StringBuilder();
            while (true) {
                if (atEnd()) throw error("texto sem aspas de fechamento");
                char c = s.charAt(pos++);
                if (c == '"') return sb.toString();
                if (c < 0x20) throw error("caractere de controle dentro do texto");
                if (c != '\\') {
                    sb.append(c);
                    continue;
                }
                if (atEnd()) throw error("escape incompleto");
                char e = s.charAt(pos++);
                switch (e) {
                    case '"' -> sb.append('"');
                    case '\\' -> sb.append('\\');
                    case '/' -> sb.append('/');
                    case 'b' -> sb.append('\b');
                    case 'f' -> sb.append('\f');
                    case 'n' -> sb.append('\n');
                    case 'r' -> sb.append('\r');
                    case 't' -> sb.append('\t');
                    case 'u' -> {
                        if (pos + 4 > s.length()) throw error("escape \\u incompleto");
                        try {
                            sb.append((char) Integer.parseInt(s.substring(pos, pos + 4), 16));
                        } catch (NumberFormatException ex) {
                            throw error("escape \\u inválido");
                        }
                        pos += 4;
                    }
                    default -> throw error("escape inválido '\\" + e + "'");
                }
            }
        }

        Object readNumber() {
            int start = pos;
            if (peek() == '-') pos++;
            int digitsStart = pos;
            while (!atEnd() && Character.isDigit(s.charAt(pos))) pos++;
            if (pos == digitsStart) throw error("número inválido");
            boolean integer = true;
            if (!atEnd() && s.charAt(pos) == '.') {
                integer = false;
                pos++;
                int fracStart = pos;
                while (!atEnd() && Character.isDigit(s.charAt(pos))) pos++;
                if (pos == fracStart) throw error("número inválido");
            }
            if (!atEnd() && (s.charAt(pos) == 'e' || s.charAt(pos) == 'E')) {
                integer = false;
                pos++;
                if (!atEnd() && (s.charAt(pos) == '+' || s.charAt(pos) == '-')) pos++;
                int expStart = pos;
                while (!atEnd() && Character.isDigit(s.charAt(pos))) pos++;
                if (pos == expStart) throw error("número inválido");
            }
            String raw = s.substring(start, pos);
            try {
                return integer ? (Object) Long.parseLong(raw) : (Object) Double.parseDouble(raw);
            } catch (NumberFormatException ex) {
                throw error("número fora do intervalo");
            }
        }
    }

    // ==================== GRAVAÇÃO ====================

    /** JSON indentado com 2 espaços, terminando com quebra de linha. */
    public static String stringifyPretty(Object value) {
        StringBuilder sb = new StringBuilder();
        write(sb, value, 0);
        return sb.append('\n').toString();
    }

    private static void write(StringBuilder sb, Object value, int indent) {
        if (value == null) {
            sb.append("null");
        } else if (value instanceof String str) {
            writeString(sb, str);
        } else if (value instanceof Boolean || value instanceof Integer || value instanceof Long
                || value instanceof Short || value instanceof Byte) {
            sb.append(value);
        } else if (value instanceof Number n) {
            double d = n.doubleValue();
            if (Double.isNaN(d) || Double.isInfinite(d)) {
                throw new IllegalArgumentException("JSON não aceita NaN/Infinity");
            }
            sb.append(value);
        } else if (value instanceof Map<?, ?> map) {
            if (map.isEmpty()) {
                sb.append("{}");
                return;
            }
            sb.append("{\n");
            int i = 0;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                pad(sb, indent + 1);
                writeString(sb, String.valueOf(entry.getKey()));
                sb.append(": ");
                write(sb, entry.getValue(), indent + 1);
                sb.append(++i < map.size() ? ",\n" : "\n");
            }
            pad(sb, indent);
            sb.append('}');
        } else if (value instanceof List<?> list) {
            if (list.isEmpty()) {
                sb.append("[]");
                return;
            }
            sb.append("[\n");
            for (int i = 0; i < list.size(); i++) {
                pad(sb, indent + 1);
                write(sb, list.get(i), indent + 1);
                sb.append(i < list.size() - 1 ? ",\n" : "\n");
            }
            pad(sb, indent);
            sb.append(']');
        } else {
            throw new IllegalArgumentException("Tipo não suportado em JSON: " + value.getClass().getName());
        }
    }

    private static void pad(StringBuilder sb, int level) {
        for (int i = 0; i < level; i++) sb.append("  ");
    }

    private static void writeString(StringBuilder sb, String s) {
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
                }
            }
        }
        sb.append('"');
    }

    // ==================== ACESSO PRÁTICO AOS CAMPOS ====================

    /** Texto do campo (números/booleanos viram texto); {@code fallback} se ausente ou nulo. */
    public static String string(Map<String, Object> obj, String key, String fallback) {
        Object v = obj.get(key);
        return v == null ? fallback : String.valueOf(v);
    }

    public static boolean bool(Map<String, Object> obj, String key, boolean fallback) {
        Object v = obj.get(key);
        if (v instanceof Boolean b) return b;
        if (v instanceof String s) return Boolean.parseBoolean(s);
        return fallback;
    }

    public static int integer(Map<String, Object> obj, String key, int fallback) {
        Object v = obj.get(key);
        if (v instanceof Number n) return n.intValue();
        if (v instanceof String s) {
            try {
                return Integer.parseInt(s.trim());
            } catch (NumberFormatException ignoredInvalidNumber) {
                return fallback;
            }
        }
        return fallback;
    }
}
