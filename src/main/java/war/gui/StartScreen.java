package war.gui;

import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextAlignment;
import javafx.util.Duration;
import war.army.Side;
import war.sim.Scenario;

import java.util.ArrayList;
import java.util.List;

/**
 * The title screen shown before a battle: game title, the two armies facing each other,
 * scenario cards, Phase 1 / Phase 2 choice, seed and the start button.
 * Every card and button on this screen is handled by {@link #handle(ActionEvent)}.
 *
 * @author Engineer 4
 */
public final class StartScreen extends StackPane implements EventHandler<ActionEvent> {

    /** Unit types shown in the line-up, in order. */
    private static final String[] LINE_UP = {"warrior", "archer", "mage", "sorcerer", "healer"};
    /** Size of the line-up sprites in pixels (2x the 48 px sprites, so pixel art stays sharp). */
    private static final int HERO_SIZE = 96;
    /** The window (used to open the battle screen). */
    private final WarApp app;
    /** One card per scenario, in the same order as Scenario.values(). */
    private final List<ToggleButton> scenarioCards = new ArrayList<>();
    /** The scenario currently chosen. */
    private Scenario chosenScenario;
    /** Phase 1 card. */
    private final ToggleButton phase1 = new ToggleButton("PHASE 1\nThe problem");
    /** Phase 2 card. */
    private final ToggleButton phase2 = new ToggleButton("PHASE 2\nThe solution");
    /** Seed input (empty = random). */
    private final TextField seedField = new TextField();
    /** The big start button. */
    private final Button startButton = new Button("START BATTLE");
    /** Everything on the screen (faded in by the intro). */
    private final VBox content;
    /** The line-up pictures. */
    private final List<ImageView> heroes = new ArrayList<>();
    /** Poses of each line-up unit: walk1, walk2, attack. */
    private final List<Image[]> heroPoses = new ArrayList<>();
    /** Ticks of the marching clock. */
    private int marchTick;

    /** The marching clock of the line-up: one beat per tick. */
    private class MarchBeat implements EventHandler<ActionEvent> {
        /** @param e the clock tick */
        @Override
        public void handle(ActionEvent e) {
            marchStep(); // next beat
        }
    }

    /**
     * Builds the start screen.
     *
     * @param sprites sprite cache
     * @param app     the window (opens the battle when START BATTLE is pressed)
     */
    public StartScreen(SpriteManager sprites, WarApp app) {
        this.app = app; // remember the window
        getStyleClass().add("start-screen"); // dark purple background
        Label title = new Label("GRID WAR"); // big title
        title.getStyleClass().add("game-title"); // glowing gold text
        Label subtitle = new Label("Swords  &  Magic"); // subtitle
        subtitle.getStyleClass().add("game-subtitle"); // purple glow
        HBox armies = buildArmies(sprites); // the two line-ups
        VBox scenarios = buildScenarioCards(); // scenario choice
        HBox options = buildOptions(); // phase and seed
        startButton.getStyleClass().add("primary-button"); // gold
        startButton.getStyleClass().add("big-button"); // large
        startButton.setDefaultButton(true); // Enter starts the battle
        startButton.setOnAction(this); // hand the choices to WarApp (see handle)
        Label footer = new Label("Grid War - Swords & Magic"); // credit line
        footer.getStyleClass().add("footer"); // small and dim
        content = new VBox(14, title, subtitle, armies, scenarios, options, startButton, footer); // vertical layout
        content.setAlignment(Pos.CENTER); // centred
        content.setPadding(new Insets(20)); // border space
        getChildren().add(content); // show it
        playIntro(); // fade in
    }

    /**
     * Called by JavaFX when a card or the start button is clicked.
     *
     * @param e the click
     */
    @Override
    public void handle(ActionEvent e) {
        Object source = e.getSource(); // what was clicked
        if (source == startButton) { // START BATTLE
            BattleSetup setup = currentSetup(); // the choices on screen
            app.showBattle(setup); // open the battle screen
        } else if (source == phase1 || source == phase2) { // a phase card
            phase1.setSelected(source == phase1); // only the clicked card stays selected
            phase2.setSelected(source == phase2); // only the clicked card stays selected
        } else { // a scenario card
            selectScenarioCard(source); // only the clicked card stays selected
        }
    }

    /** @param clicked the scenario card that was clicked; it becomes the only selected card */
    private void selectScenarioCard(Object clicked) {
        Scenario[] all = Scenario.values(); // same order as the cards
        for (int i = 0; i < scenarioCards.size(); i++) { // every card
            ToggleButton card = scenarioCards.get(i); // this card
            if (card == clicked) { // the clicked card
                card.setSelected(true); // stays selected (even when clicked twice)
                chosenScenario = all[i]; // remember its scenario
            } else { // any other card
                card.setSelected(false); // unselected
            }
        }
    }

    /**
     * @param sprites sprite cache
     * @return Kingdom line-up, "VS", Horde line-up (each unit gently bobbing)
     */
    private HBox buildArmies(SpriteManager sprites) {
        HBox kingdom = new HBox(4); // Kingdom row
        HBox horde = new HBox(4); // Horde row
        for (int i = 0; i < LINE_UP.length; i++) { // every unit type
            ImageView kingdomHero = hero(sprites, Side.KINGDOM, LINE_UP[i], i); // Kingdom unit facing right
            kingdom.getChildren().add(kingdomHero); // add at the end
            ImageView hordeHero = hero(sprites, Side.HORDE, LINE_UP[i], i); // Horde unit facing left
            horde.getChildren().add(0, hordeHero); // add at the front (mirror order)
        }
        Label versus = new Label("VS"); // middle text
        versus.getStyleClass().add("versus"); // big gold
        HBox row = new HBox(24, kingdom, versus, horde); // both armies
        row.setAlignment(Pos.CENTER); // centred
        KeyFrame beat = new KeyFrame(Duration.millis(260), new MarchBeat()); // one beat
        Timeline march = new Timeline(beat); // marching clock
        march.setCycleCount(Animation.INDEFINITE); // forever
        march.play(); // start
        return row; // finished row
    }

    /**
     * @param sprites sprite cache
     * @param side    army
     * @param type    unit sprite name
     * @param index   position (offsets the bobbing so units do not move together)
     * @return a large bobbing unit picture
     */
    private ImageView hero(SpriteManager sprites, Side side, String type, int index) {
        String base = side.getSpriteFolder() + "/" + type; // e.g. kingdom/mage
        Image normal = sprites.get(base); // the sprite
        ImageView view = new ImageView(normal); // shown on screen
        heroes.add(view); // remember it for marching
        Image[] poses = new Image[3]; // its poses
        poses[0] = sprites.pose(base, "walk1"); // right leg forward
        poses[1] = sprites.pose(base, "walk2"); // left leg forward
        poses[2] = sprites.pose(base, "attack"); // striking
        heroPoses.add(poses); // remember them
        view.setFitWidth(HERO_SIZE); // large
        view.setFitHeight(HERO_SIZE); // large
        view.setSmooth(false); // exact 2x keeps pixel art crisp
        if (side == Side.HORDE) { // the Horde stands on the right
            view.setScaleX(-1); // face left
        }
        TranslateTransition bob = new TranslateTransition(Duration.millis(900 + index * 130), view); // idle motion
        bob.setByY(-6); // float up a little
        bob.setAutoReverse(true); // and back down
        bob.setCycleCount(Animation.INDEFINITE); // forever
        bob.play(); // start
        return view; // ready
    }

    /** Marching on the spot; every few beats one unit strikes its attack pose. */
    private void marchStep() {
        marchTick++; // next beat
        int striker = (marchTick / 3) % heroes.size(); // whose turn it is to strike
        for (int i = 0; i < heroes.size(); i++) { // every unit
            Image[] poses = heroPoses.get(i); // its poses
            ImageView view = heroes.get(i); // its picture
            boolean strike = i == striker && marchTick % 3 == 0; // strike on this beat?
            if (strike) { // its turn
                view.setImage(poses[2]); // attack
            } else { // marching
                view.setImage(poses[(marchTick + i) % 2]); // left or right step
            }
        }
    }

    /** @return the "CHOOSE BATTLEFIELD" title and one card per scenario */
    private VBox buildScenarioCards() {
        HBox cards = new HBox(10); // card row
        cards.setAlignment(Pos.CENTER); // centred
        Scenario[] all = Scenario.values(); // every scenario
        for (Scenario sc : all) { // one card per scenario
            String name = sc.getDisplayName(); // e.g. "Open Field"
            ToggleButton card = new ToggleButton(name.toUpperCase() + "\n" + sc.getDescription()); // name + text
            card.getStyleClass().add("scenario-card"); // card look
            card.setWrapText(true); // long descriptions wrap
            card.setTextAlignment(TextAlignment.CENTER); // centred text
            card.setPrefSize(170, 78); // card size
            card.setOnAction(this); // clicks go to handle()
            scenarioCards.add(card); // remember it
            cards.getChildren().add(card); // add to the row
        }
        ToggleButton first = scenarioCards.get(0); // first card
        selectScenarioCard(first); // chosen by default
        Label caption = new Label("CHOOSE YOUR BATTLEFIELD"); // section title
        caption.getStyleClass().add("section-title"); // small caps style
        VBox box = new VBox(8, caption, cards); // title above the cards
        box.setAlignment(Pos.CENTER); // centred
        return box; // finished section
    }

    /** @return phase cards and the seed field */
    private HBox buildOptions() {
        ToggleButton[] phaseCards = {phase1, phase2}; // both phase cards
        for (ToggleButton b : phaseCards) { // one card at a time
            b.getStyleClass().add("mode-card"); // card look
            b.setTextAlignment(TextAlignment.CENTER); // centred text
            b.setOnAction(this); // clicks go to handle()
        }
        phase1.setSelected(true); // Phase 1 by default
        seedField.setPromptText("Seed (empty = random)"); // hint
        seedField.setPrefColumnCount(12); // width
        Label seedCaption = new Label("SEED"); // caption
        seedCaption.getStyleClass().add("section-title"); // small caps style
        VBox seedBox = new VBox(4, seedCaption, seedField); // caption above the field
        seedBox.setAlignment(Pos.CENTER_LEFT); // left aligned
        HBox row = new HBox(14, phase1, phase2, seedBox); // one row
        row.setAlignment(Pos.CENTER); // centred
        return row; // finished row
    }

    /** @return the choices currently on screen */
    private BattleSetup currentSetup() {
        boolean improved = phase2.isSelected(); // Phase 2 chosen?
        String text = seedField.getText(); // what the player typed
        text = text.trim(); // ignore spaces
        boolean hasSeed = false; // no seed yet
        long seed = 0; // the typed seed
        try { // the text may not be a number
            seed = Long.parseLong(text); // typed seed
            hasSeed = true; // a valid seed was typed
        } catch (NumberFormatException e) { // empty or letters
            hasSeed = false; // random seed
        }
        return new BattleSetup(chosenScenario, improved, hasSeed, seed); // all choices together
    }

    /** Fades the screen in (called when the screen opens or is shown again). */
    public void playIntro() {
        FadeTransition fade = new FadeTransition(Duration.millis(700), content); // fade-in
        fade.setFromValue(0); // invisible
        fade.setToValue(1); // fully visible
        fade.play(); // start
    }
}
