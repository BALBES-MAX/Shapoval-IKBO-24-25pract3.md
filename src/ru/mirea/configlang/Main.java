package ru.mirea.configlang;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Точка входа CLI-инструмента трансляции учебного конфигурационного языка в YAML (Вариант №27).
 */
public class Main {

    /**
     * Читает входной текст из stdin, выполняет разбор и выводит YAML в stdout.
     *
     * @param args аргументы командной строки
     */
    public static void main(String[] args) {
        try {
            String source = new String(System.in.readAllBytes(), StandardCharsets.UTF_8);
            ConfigGrammarParser parser = new ConfigGrammarParser();
            Map<String, Object> ast = parser.parseProgram(source);
            YamlSerializer serializer = new YamlSerializer();
            System.out.print(serializer.serialize(ast));
        } catch (SyntaxException e) {
            System.err.println("Синтаксическая ошибка (позиция " + e.getPosition() + "): " + e.getMessage());
            System.exit(1);
        } catch (IOException e) {
            System.err.println("Ошибка чтения стандартного ввода: " + e.getMessage());
            System.exit(1);
        }
    }
}
