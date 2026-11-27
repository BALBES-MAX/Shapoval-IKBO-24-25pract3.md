package ru.mirea.configlang;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Библиотека базовых PEG-парсер-комбинаторов (Parsing Expression Grammar)
 * для декларативного описания формальной грамматики языка.
 */
public final class PegCombinators {

    @FunctionalInterface
    public interface Parser<T> {
        ParseResult<T> parse(String input, int index);
    }

    private PegCombinators() {
    }

    /**
     * Создает комбинатор точного совпадения строкового литерала.
     *
     * @param token ожидаемый литерал
     * @return парсер литерала
     */
    public static Parser<String> literal(String token) {
        return (input, index) -> {
            if (input.startsWith(token, index)) {
                return ParseResult.ok(token, index + token.length());
            }
            return ParseResult.fail("Ожидалось '" + token + "'", index);
        };
    }

    /**
     * Создает комбинатор, поглощающий ноль или более символов по предикату.
     *
     * @param predicate условие принадлежности символа
     * @return парсер подстроки
     */
    public static Parser<String> takeWhile(Predicate<Character> predicate) {
        return (input, index) -> {
            int pos = index;
            while (pos < input.length() && predicate.test(input.charAt(pos))) {
                pos++;
            }
            return ParseResult.ok(input.substring(index, pos), pos);
        };
    }

    /**
     * Создает комбинатор, требующий минимум один символ по предикату.
     *
     * @param predicate условие принадлежности символа
     * @param expected  описание ожидаемого символа
     * @return парсер непустой подстроки
     */
    public static Parser<String> takeOneOrMore(Predicate<Character> predicate, String expected) {
        return (input, index) -> {
            ParseResult<String> res = takeWhile(predicate).parse(input, index);
            if (res.value().isEmpty()) {
                return ParseResult.fail("Ожидалось: " + expected, index);
            }
            return res;
        };
    }

    /**
     * Создает комбинатор упорядоченного выбора (PEG prioritized choice A / B).
     *
     * @param parsers список альтернативных парсеров
     * @param <T>     тип результата
     * @return комбинированный парсер выбора
     */
    @SafeVarargs
    public static <T> Parser<T> choice(Parser<T>... parsers) {
        return (input, index) -> {
            ParseResult<T> bestError = ParseResult.fail("Нет подходящего правила", index);
            for (Parser<T> parser : parsers) {
                ParseResult<T> res = parser.parse(input, index);
                if (res.success()) {
                    return res;
                }
                if (res.errorPos() >= bestError.errorPos()) {
                    bestError = res;
                }
            }
            return bestError;
        };
    }

    /**
     * Создает комбинатор повторения правила ноль или более раз (Kleene star).
     *
     * @param itemParser парсер элемента
     * @param <T>        тип элемента
     * @return парсер списка элементов
     */
    public static <T> Parser<List<T>> many(Parser<T> itemParser) {
        return (input, index) -> {
            List<T> items = new ArrayList<>();
            int pos = index;
            while (pos <= input.length()) {
                ParseResult<T> res = itemParser.parse(input, pos);
                if (!res.success() || res.nextIndex() == pos) {
                    break;
                }
                items.add(res.value());
                pos = res.nextIndex();
            }
            return ParseResult.ok(items, pos);
        };
    }

    /**
     * Преобразует результат успешного разбора с помощью функции отображения.
     *
     * @param parser исходный парсер
     * @param mapper функция преобразования
     * @param <A>    исходный тип
     * @param <B>    целевой тип
     * @return преобразованный парсер
     */
    public static <A, B> Parser<B> map(Parser<A> parser, Function<A, B> mapper) {
        return (input, index) -> {
            ParseResult<A> res = parser.parse(input, index);
            if (!res.success()) {
                return ParseResult.fail(res.error(), res.errorPos());
            }
            return ParseResult.ok(mapper.apply(res.value()), res.nextIndex());
        };
    }
}
