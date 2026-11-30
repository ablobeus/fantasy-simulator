package war.gui;

/**
 * Starts the GUI from an IDE without the "JavaFX runtime components are missing" error
 * (the class with main must not extend Application when JavaFX is on the classpath).
 *
 * @author Engineer 4
 */
public final class Launcher {

    /** Private constructor: only holds main. */
    private Launcher() {
    }

    /** @param args passed to JavaFX */
    public static void main(String[] args) {
        WarApp.main(args); // start the JavaFX application
    }
}
