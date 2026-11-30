package war.gui;

import javafx.application.Application;
import javafx.event.EventHandler;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;

import java.net.URL;

/**
 * JavaFX window of the simulation (bonus GUI). It shows the start screen first, then the
 * battle screen. Both use exactly the same Simulation as the console version.
 * It also listens to the keyboard: the space bar plays / pauses the battle.
 *
 * @author Engineer 4
 */
public class WarApp extends Application implements EventHandler<KeyEvent> {

    /** Window width in pixels. */
    private static final double WIDTH = 1120;
    /** Window height in pixels. */
    private static final double HEIGHT = 780;
    /** Sprite cache shared by both screens. */
    private final SpriteManager sprites = new SpriteManager();
    /** The window's scene (its root is swapped between the two screens). */
    private Scene scene;
    /** Title screen (built once and reused). */
    private StartScreen startScreen;
    /** Battle screen (built once and reused). */
    private BattleScreen battleScreen;

    /** Creates a new WarApp. */
    public WarApp() {
        super(); // nothing extra to set up
    }

    /**
     * Starts the GUI.
     *
     * @param args command-line arguments (passed to JavaFX)
     */
    public static void main(String[] args) {
        launch(args); // JavaFX calls start()
    }

    @Override
    public void start(Stage stage) {
        battleScreen = new BattleScreen(sprites, this); // built once, reused
        startScreen = new StartScreen(sprites, this); // title screen
        scene = new Scene(startScreen, WIDTH, HEIGHT); // window opens on the title screen
        URL css = WarApp.class.getResource("/styles/game.css"); // the theme
        if (css != null) { // theme file found
            String cssPath = css.toExternalForm(); // address of the theme file
            scene.getStylesheets().add(cssPath); // apply it
        }
        scene.addEventFilter(KeyEvent.KEY_PRESSED, this); // keyboard shortcut (see handle)
        stage.setTitle("Grid War - Swords & Magic"); // window title
        stage.setScene(scene); // show the scene
        stage.setMinWidth(1000); // never too small for the board
        stage.setMinHeight(700); // never too small for the board
        stage.show(); // open the window
    }

    /**
     * Called by JavaFX for every key press: space plays / pauses the battle.
     *
     * @param e the key press
     */
    @Override
    public void handle(KeyEvent e) {
        Parent shown = scene.getRoot(); // the screen being shown
        if (e.getCode() == KeyCode.SPACE && shown == battleScreen) { // space during a battle
            battleScreen.togglePlay(); // play / pause
            e.consume(); // do not also press a focused button
        }
    }

    /** Shows the title screen (called by the battle screen). */
    public void showStart() {
        scene.setRoot(startScreen); // back to the title screen (keeps the last choices)
        startScreen.playIntro(); // fade in again
    }

    /** @param setup the start-screen choices; opens the battle screen with them */
    public void showBattle(BattleSetup setup) {
        battleScreen.startBattle(setup); // build the battle
        scene.setRoot(battleScreen); // switch screens
    }
}
