package war.gui;

import javafx.animation.FadeTransition;
import javafx.animation.ScaleTransition;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextAlignment;
import javafx.util.Duration;
import war.army.Army;
import war.army.ArmyStats;
import war.army.Side;
import war.sim.Simulation;
import war.units.DeathCause;

import java.util.Locale;

/**
 * The VICTORY / DEFEAT screen shown over the board when a battle ends
 * (from the Kingdom commander's point of view). It handles its own three buttons.
 *
 * @author Engineer 4
 */
public final class ResultOverlay extends StackPane implements EventHandler<ActionEvent> {

    /** VICTORY, DEFEAT or DRAW. */
    private final Label title = new Label(); // huge text
    /** How the battle ended and the key numbers. */
    private final Label details = new Label(); // summary
    /** The centred content (animated when shown). */
    private final VBox box;
    /** The battle screen that owns this overlay (it does the work for the buttons). */
    private final BattleScreen screen;
    /** Replays the same seed. */
    private final Button replayButton = new Button("REPLAY SAME BATTLE");
    /** Starts a new battle with a new seed. */
    private final Button newButton = new Button("NEW BATTLE");
    /** Goes back to the start screen. */
    private final Button menuButton = new Button("MAIN MENU");

    /**
     * Builds the hidden overlay.
     *
     * @param screen the battle screen that owns this overlay
     */
    public ResultOverlay(BattleScreen screen) {
        this.screen = screen; // remember the owner
        getStyleClass().add("result-overlay"); // dark see-through layer
        title.getStyleClass().add("result-title"); // huge text
        details.getStyleClass().add("result-text"); // summary text
        details.setTextAlignment(TextAlignment.CENTER); // centred lines
        replayButton.getStyleClass().add("ghost-button"); // outline style
        replayButton.setOnAction(this); // clicks go to handle()
        newButton.getStyleClass().add("primary-button"); // gold
        newButton.setOnAction(this); // clicks go to handle()
        menuButton.getStyleClass().add("ghost-button"); // outline style
        menuButton.setOnAction(this); // clicks go to handle()
        HBox buttons = new HBox(12, replayButton, newButton, menuButton); // button row
        buttons.setAlignment(Pos.CENTER); // centred
        box = new VBox(14, title, details, buttons); // content
        box.setAlignment(Pos.CENTER); // centred
        getChildren().add(box); // show the content
        setVisible(false); // hidden until a battle ends
    }

    /**
     * Called by JavaFX when one of the three buttons is clicked.
     *
     * @param e the click
     */
    @Override
    public void handle(ActionEvent e) {
        if (e.getSource() == replayButton) { // replay
            screen.replay(); // same seed again
        } else if (e.getSource() == newButton) { // new battle
            screen.newRandomBattle(); // new seed
        } else if (e.getSource() == menuButton) { // menu
            screen.goToMenu(); // start screen
        }
    }

    /**
     * Fills in the result and shows the overlay with a short zoom animation.
     *
     * @param sim the finished battle
     */
    public void show(Simulation sim) {
        title.getStyleClass().removeAll("result-victory", "result-defeat", "result-draw"); // clear old style
        if (sim.getWinner() == Side.KINGDOM) { // we won
            title.setText("VICTORY"); // gold
            title.getStyleClass().add("result-victory"); // gold glow
        } else if (sim.getWinner() == Side.HORDE) { // we lost
            title.setText("DEFEAT"); // red
            title.getStyleClass().add("result-defeat"); // red glow
        } else { // nobody won
            title.setText("DRAW"); // grey
            title.getStyleClass().add("result-draw"); // grey glow
        }
        Army kingdom = sim.getArmy(Side.KINGDOM); // our army
        Army horde = sim.getArmy(Side.HORDE); // the enemy
        ArmyStats k = kingdom.getStats(); // Kingdom totals
        ArmyStats h = horde.getStats(); // Horde totals
        String losses = String.format(Locale.US, "Kingdom losses %.1f%%   |   Horde losses %.1f%%%n",
                k.getLossPercent(), h.getLossPercent()); // both loss percentages
        details.setText(sim.getOutcome() + "\n\n"
                + losses
                + "Kingdom soldiers who died waiting for a healer: " + k.getDeaths(DeathCause.BLED_IN_QUEUE)
                + "\nKingdom friendly-fire HP: " + k.getFriendlyFireDamage()
                + "   |   HP lost to floods/quakes: " + k.getEnvironmentDamage()); // summary
        setVisible(true); // show the overlay
        FadeTransition fade = new FadeTransition(Duration.millis(400), this); // fade in
        fade.setFromValue(0); // invisible
        fade.setToValue(1); // visible
        fade.play(); // start
        ScaleTransition zoom = new ScaleTransition(Duration.millis(450), box); // zoom in
        zoom.setFromX(0.7); // start small
        zoom.setFromY(0.7); // start small
        zoom.setToX(1); // normal size
        zoom.setToY(1); // normal size
        zoom.play(); // start
    }

    /** Hides the overlay. */
    public void hide() {
        setVisible(false); // hidden
    }
}
