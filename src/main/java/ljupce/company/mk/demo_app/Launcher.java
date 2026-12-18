package ljupce.company.mk.demo_app;

import javax.swing.JOptionPane;

/**
 * Влезна точка за JAR / EXE (Java 8 или понова).
 *
 * Апликацијата го користи JavaFX кој е вграден во Oracle Java 8.
 * Ако Java на компјутерот нема JavaFX (OpenJDK, Java 11+ или Java 8 без JavaFX),
 * наместо тивок пад се прикажува јасна порака.
 */
public class Launcher {

    public static void main(String[] args) {
        try {
            Class.forName("javafx.application.Application");
        } catch (ClassNotFoundException e) {
            String msg = "Оваа Java нема JavaFX, а апликацијата не може да работи без него.\n\n"
                    + "Пронајдена Java: " + System.getProperty("java.version")
                    + " (" + System.getProperty("java.vendor") + ")\n"
                    + "Папка: " + System.getProperty("java.home") + "\n\n"
                    + "Решение: инсталирај Oracle Java 8 со JavaFX (на пр. 8u333),\n"
                    + "или користи верзија на апликацијата со вградена Java.";
            System.err.println(msg);
            try {
                JOptionPane.showMessageDialog(null, msg, "AkontXML – недостасува JavaFX", JOptionPane.ERROR_MESSAGE);
            } catch (Throwable ignored) {
                // нема графички екран – пораката е веќе испечатена
            }
            System.exit(1);
        }
        javafx.application.Application.launch(FxApp.class, args);
    }
}
