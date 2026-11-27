package ru.mirea.configlang;

import java.util.Map;

/**
 * Сериализатор разобранной структуры конфигурации в текстовый формат YAML.
 */
public class YamlSerializer {

    private static final int INDENT_STEP = 2;

    /**
     * Преобразует корневой словарь в строку формата YAML.
     *
     * @param root корневой словарь конфигурации
     * @return YAML-представление
     */
    public String serialize(Map<String, Object> root) {
        StringBuilder sb = new StringBuilder();
        writeMap(sb, root, 0);
        return sb.toString();
    }

    @SuppressWarnings("unchecked")
    private void writeMap(StringBuilder sb, Map<String, Object> map, int indent) {
        String pad = " ".repeat(indent);
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            Object val = entry.getValue();
            if (val instanceof Map<?, ?> nested) {
                sb.append(pad).append(entry.getKey()).append(":\n");
                writeMap(sb, (Map<String, Object>) nested, indent + INDENT_STEP);
            } else {
                sb.append(pad).append(entry.getKey()).append(": ").append(formatScalar(val)).append("\n");
            }
        }
    }

    private String formatScalar(Object value) {
        if (value instanceof String str) {
            String escaped = str.replace("\\", "\\\\").replace("\"", "\\\"");
            return "\"" + escaped + "\"";
        }
        return String.valueOf(value);
    }
}
