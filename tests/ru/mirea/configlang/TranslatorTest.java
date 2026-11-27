package ru.mirea.configlang;

import java.util.Map;

/**
 * Модульные тесты для всех синтаксических конструкций и обработки ошибок (Вариант №27).
 */
public class TranslatorTest {

    private static final int EXPECTED_PORT = 8080;
    private static final int EXPECTED_SIGNED = -42;

    /**
     * Запускает набор тестов с проверкой через оператор assert.
     *
     * @param args аргументы командной строки
     */
    public static void main(String[] args) {
        testNumbersStringsAndNestedDictionaries();
        testConstantsAdditionAndChr();
        testSyntaxErrorReporting();
        System.out.println("Все тесты успешно пройдены!");
    }

    @SuppressWarnings("unchecked")
    private static void testNumbersStringsAndNestedDictionaries() {
        String src = "{ NUM +15 NEG -42 TITLE [[App Name]] INNER { FLAG 1 } }";
        ConfigGrammarParser parser = new ConfigGrammarParser();
        Map<String, Object> root = parser.parseProgram(src);
        assert root.get("NEG").equals(EXPECTED_SIGNED) : "Ошибка разбора отрицательного числа";
        assert "App Name".equals(root.get("TITLE")) : "Ошибка разбора строки";
        Map<String, Object> inner = (Map<String, Object>) root.get("INNER");
        assert inner.get("FLAG").equals(1) : "Ошибка разбора вложенного словаря";
    }

    private static void testConstantsAdditionAndChr() {
        String src = "(def BASE 8000); (def CODE 65); { PORT | BASE 80 + | LETTER | CODE chr() | }";
        ConfigGrammarParser parser = new ConfigGrammarParser();
        Map<String, Object> root = parser.parseProgram(src);
        assert root.get("PORT").equals(EXPECTED_PORT) : "Ошибка вычисления сложения";
        assert "A".equals(root.get("LETTER")) : "Ошибка вычисления chr()";

        String yaml = new YamlSerializer().serialize(root);
        assert yaml.contains("PORT: 8080") : "Ошибка сериализации YAML";
    }

    private static void testSyntaxErrorReporting() {
        ConfigGrammarParser parser = new ConfigGrammarParser();
        boolean failed = false;
        try {
            parser.parseProgram("{ badname 123 }");
        } catch (SyntaxException e) {
            failed = true;
        }
        assert failed : "Ожидалась ошибка для имени в нижнем регистре";
    }
}
