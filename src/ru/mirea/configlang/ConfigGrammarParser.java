package ru.mirea.configlang;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import ru.mirea.configlang.PegCombinators.Parser;

/**
 * PEG-парсер учебного конфигурационного языка (Вариант №27)
 * с вычислением констант на этапе трансляции.
 */
public class ConfigGrammarParser {

    private static final int BINARY_OPERANDS = 2;
    private final Map<String, Object> constants = new HashMap<>();

    /**
     * Выполняет полный разбор входного текста и возвращает корневой словарь конфигурации.
     *
     * @param input исходный текст на учебном конфигурационном языке
     * @return разобранный корневой словарь
     * @throws SyntaxException при обнаружении синтаксической или семантической ошибки
     */
    public Map<String, Object> parseProgram(String input) {
        constants.clear();
        int pos = skipSpaces(input, 0);
        ParseResult<List<Void>> defsRes = PegCombinators.many(this::parseConstDef).parse(input, pos);
        pos = skipSpaces(input, defsRes.nextIndex());
        ParseResult<Map<String, Object>> dictRes = parseDictionary(input, pos);
        if (!dictRes.success()) {
            throw new SyntaxException(dictRes.error(), dictRes.errorPos());
        }
        int endPos = skipSpaces(input, dictRes.nextIndex());
        if (endPos != input.length()) {
            throw new SyntaxException("Неожиданный токен после корневого словаря", endPos);
        }
        return dictRes.value();
    }

    private ParseResult<Void> parseConstDef(String input, int index) {
        int pos = skipSpaces(input, index);
        ParseResult<String> open = PegCombinators.literal("(def").parse(input, pos);
        if (!open.success()) {
            return ParseResult.fail(open.error(), pos);
        }
        pos = requireSpace(input, open.nextIndex());
        ParseResult<String> nameRes = parseIdentifier(input, pos);
        if (!nameRes.success()) {
            throw new SyntaxException("Ожидалось имя константы после (def", pos);
        }
        pos = requireSpace(input, nameRes.nextIndex());
        ParseResult<Object> valRes = parseValue(input, pos);
        if (!valRes.success()) {
            throw new SyntaxException("Ожидалось значение константы: " + valRes.error(), valRes.errorPos());
        }
        pos = skipSpaces(input, valRes.nextIndex());
        ParseResult<String> close = PegCombinators.literal(");").parse(input, pos);
        if (!close.success()) {
            throw new SyntaxException("Ожидалось ');' в конце объявления константы", pos);
        }
        constants.put(nameRes.value(), valRes.value());
        return ParseResult.ok(null, close.nextIndex());
    }

    private ParseResult<Map<String, Object>> parseDictionary(String input, int index) {
        int pos = skipSpaces(input, index);
        ParseResult<String> open = PegCombinators.literal("{").parse(input, pos);
        if (!open.success()) {
            return ParseResult.fail("Ожидалось '{' для начала словаря", pos);
        }
        Map<String, Object> map = new LinkedHashMap<>();
        pos = skipSpaces(input, open.nextIndex());
        while (pos < input.length() && input.charAt(pos) != '}') {
            pos = parseDictionaryEntry(input, pos, map);
        }
        ParseResult<String> close = PegCombinators.literal("}").parse(input, pos);
        if (!close.success()) {
            throw new SyntaxException("Незакрытый словарь: ожидалось '}'", pos);
        }
        return ParseResult.ok(map, close.nextIndex());
    }

    private int parseDictionaryEntry(String input, int index, Map<String, Object> target) {
        ParseResult<String> keyRes = parseIdentifier(input, index);
        if (!keyRes.success()) {
            throw new SyntaxException("Ожидалось имя ключа словаря ([A-Z]+)", index);
        }
        int afterKey = requireSpace(input, keyRes.nextIndex());
        ParseResult<Object> valRes = parseValue(input, afterKey);
        if (!valRes.success()) {
            throw new SyntaxException("Некорректное значение для ключа " + keyRes.value(), valRes.errorPos());
        }
        target.put(keyRes.value(), valRes.value());
        return skipSpaces(input, valRes.nextIndex());
    }

    private ParseResult<Object> parseValue(String input, int index) {
        int pos = skipSpaces(input, index);
        Parser<Object> valueParser = PegCombinators.choice(
                this::parseConstExpr,
                this::parseStringLiteral,
                this::parseNumberLiteral,
                PegCombinators.map(this::parseDictionary, d -> (Object) d)
        );
        return valueParser.parse(input, pos);
    }

    private ParseResult<String> parseIdentifier(String input, int index) {
        return PegCombinators.takeOneOrMore(ch -> ch >= 'A' && ch <= 'Z', "имя [A-Z]+")
                .parse(input, index);
    }

    private ParseResult<Object> parseNumberLiteral(String input, int index) {
        int pos = index;
        if (pos < input.length() && (input.charAt(pos) == '+' || input.charAt(pos) == '-')) {
            pos++;
        }
        ParseResult<String> digits = PegCombinators.takeOneOrMore(Character::isDigit, "цифры")
                .parse(input, pos);
        if (!digits.success()) {
            return ParseResult.fail("Ожидалось целое число", index);
        }
        String raw = input.substring(index, digits.nextIndex());
        return ParseResult.ok(Integer.parseInt(raw), digits.nextIndex());
    }

    private ParseResult<Object> parseStringLiteral(String input, int index) {
        ParseResult<String> open = PegCombinators.literal("[[").parse(input, index);
        if (!open.success()) {
            return ParseResult.fail("Ожидалось '[['", index);
        }
        int endIdx = input.indexOf("]]", open.nextIndex());
        if (endIdx < 0) {
            throw new SyntaxException("Незакрытый строковый литерал '[['", index);
        }
        String content = input.substring(open.nextIndex(), endIdx);
        return ParseResult.ok(content, endIdx + BINARY_OPERANDS);
    }

    private ParseResult<Object> parseConstExpr(String input, int index) {
        ParseResult<String> open = PegCombinators.literal("|").parse(input, index);
        if (!open.success()) {
            return ParseResult.fail("Ожидалось '|'", index);
        }
        int endIdx = input.indexOf('|', open.nextIndex());
        if (endIdx < 0) {
            throw new SyntaxException("Незакрытое константное выражение '|'", index);
        }
        String exprBody = input.substring(open.nextIndex(), endIdx).trim();
        Object evaluated = evaluatePostfix(exprBody, open.nextIndex());
        return ParseResult.ok(evaluated, endIdx + 1);
    }

    private Object evaluatePostfix(String exprBody, int pos) {
        if (exprBody.isEmpty()) {
            throw new SyntaxException("Пустое константное выражение", pos);
        }
        List<Object> stack = new ArrayList<>();
        for (String token : exprBody.split("\\s+")) {
            processPostfixToken(token, stack, pos);
        }
        if (stack.size() != 1) {
            throw new SyntaxException("Некорректное постфиксное выражение: " + exprBody, pos);
        }
        return stack.get(0);
    }

    private void processPostfixToken(String token, List<Object> stack, int pos) {
        if ("+".equals(token)) {
            applyAddition(stack, pos);
        } else if ("chr()".equals(token)) {
            applyChr(stack, pos);
        } else if (token.matches("[+-]?\\d+")) {
            stack.add(Integer.parseInt(token));
        } else if (token.matches("[A-Z]+")) {
            stack.add(resolveConstant(token, pos));
        } else {
            throw new SyntaxException("Неизвестный токен в выражении: " + token, pos);
        }
    }

    private Object resolveConstant(String name, int pos) {
        if (!constants.containsKey(name)) {
            throw new SyntaxException("Неизвестная константа: " + name, pos);
        }
        return constants.get(name);
    }

    private void applyAddition(List<Object> stack, int pos) {
        if (stack.size() < BINARY_OPERANDS) {
            throw new SyntaxException("Недостаточно операндов для операции '+'", pos);
        }
        Object right = stack.remove(stack.size() - 1);
        Object left = stack.remove(stack.size() - 1);
        if (left instanceof Integer a && right instanceof Integer b) {
            stack.add(a + b);
        } else {
            throw new SyntaxException("Операция '+' применима только к целым числам", pos);
        }
    }

    private void applyChr(List<Object> stack, int pos) {
        if (stack.isEmpty()) {
            throw new SyntaxException("Недостаточно аргументов для функции chr()", pos);
        }
        Object arg = stack.remove(stack.size() - 1);
        if (arg instanceof Integer code && Character.isValidCodePoint(code)) {
            stack.add(String.valueOf((char) code.intValue()));
        } else {
            throw new SyntaxException("Функция chr() ожидает корректный целочисленный код символа", pos);
        }
    }

    private int skipSpaces(String input, int index) {
        int pos = index;
        while (pos < input.length() && Character.isWhitespace(input.charAt(pos))) {
            pos++;
        }
        return pos;
    }

    private int requireSpace(String input, int index) {
        int next = skipSpaces(input, index);
        if (next == index && index < input.length() && input.charAt(index) != '{') {
            throw new SyntaxException("Ожидался пробельный разделитель", index);
        }
        return next;
    }
}
