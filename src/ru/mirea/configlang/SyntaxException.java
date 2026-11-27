package ru.mirea.configlang;

/**
 * Исключение, возникающее при синтаксических или семантических ошибках трансляции.
 */
public class SyntaxException extends RuntimeException {

    private final int position;

    /**
     * Создает исключение с описанием ошибки и позицией в исходном тексте.
     *
     * @param message  текст ошибки
     * @param position смещение символа от начала входа
     */
    public SyntaxException(String message, int position) {
        super(message);
        this.position = position;
    }

    /**
     * Возвращает индекс символа, на котором произошла ошибка.
     *
     * @return смещение от начала текста
     */
    public int getPosition() {
        return position;
    }
}
