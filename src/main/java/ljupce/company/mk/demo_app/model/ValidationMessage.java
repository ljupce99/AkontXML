package ljupce.company.mk.demo_app.model;

/**
 * Порака од проверката. ERROR го блокира генерирањето на XML, WARNING само предупредува.
 */
public final class ValidationMessage {

    public enum Level { ERROR, WARNING }

    private final Level level;
    private final int excelRow;
    private final String text;

    public ValidationMessage(Level level, int excelRow, String text) {
        this.level = level;
        this.excelRow = excelRow;
        this.text = text;
    }

    public static ValidationMessage error(int row, String text) {
        return new ValidationMessage(Level.ERROR, row, text);
    }

    public static ValidationMessage warning(int row, String text) {
        return new ValidationMessage(Level.WARNING, row, text);
    }

    public Level level() { return level; }
    public int excelRow() { return excelRow; }
    public String text() { return text; }

    public boolean isError() { return level == Level.ERROR; }

    @Override
    public String toString() {
        String prefix = level == Level.ERROR ? "ГРЕШКА" : "Предупредување";
        String where = excelRow > 0 ? " (ред " + excelRow + ")" : " (заглавие)";
        return prefix + where + ": " + text;
    }
}
