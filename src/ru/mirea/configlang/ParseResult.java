package ru.mirea.configlang;

/**
 * Результат применения PEG-комбинатора к входной строке.
 *
 * @param <T>       тип разобранного узла или значения
 * @param success   флаг успешного разбора
 * @param value     результирующее значение при успехе
 * @param nextIndex новая позиция курсора во входном тексте
 * @param error     сообщение об ошибке при неудаче
 * @param errorPos  позиция ошибки при неудаче
 */
public record ParseResult<T>(
        boolean success,
        T value,
        int nextIndex,
        String error,
        int errorPos) {

    /**
     * Формирует успешный результат разбора.
     *
     * @param <T>       тип значения
     * @param value     разобранное значение
     * @param nextIndex следующая позиция курсора
     * @return успешный экземпляр ParseResult
     */
    public static <T> ParseResult<T> ok(T value, int nextIndex) {
        return new ParseResult<>(true, value, nextIndex, null, nextIndex);
    }

    /**
     * Формирует неуспешный результат разбора.
     *
     * @param <T>      тип значения
     * @param message  описание синтаксической ошибки
     * @param errorPos позиция возникновения ошибки
     * @return неуспешный экземпляр ParseResult
     */
    public static <T> ParseResult<T> fail(String message, int errorPos) {
        return new ParseResult<>(false, null, errorPos, message, errorPos);
    }
}
