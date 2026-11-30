package war.gui;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import war.army.Army;
import war.army.ArmyStats;
import war.army.Side;
import war.sim.Scenario;
import war.sim.Simulation;

/**
 * The bar across the top of the battle screen, like a fighting-game HUD:
 * Kingdom strength on the left, the battle clock in the middle, Horde strength on the right.
 *
 * @author Engineer 4
 */
public final class TopHud extends HBox {

    /** Kingdom soldiers alive. */
    private final Label kingdomCount = new Label(); // big number
    /** Horde soldiers alive. */
    private final Label hordeCount = new Label(); // big number
    /** Kingdom share of its army still alive. */
    private final ProgressBar kingdomBar = new ProgressBar(1); // blue bar
    /** Horde share of its army still alive. */
    private final ProgressBar hordeBar = new ProgressBar(1); // red bar
    /** Battle minute. */
    private final Label minute = new Label(); // big gold number
    /** Scenario name. */
    private final Label scenarioName = new Label(); // under the clock
    /** Phase 1 / Phase 2 / Custom tag. */
    private final Label phaseTag = new Label(); // small pill

    /**
     * Builds the HUD.
     *
     * @param sprites sprite cache (for the army icons)
     */
    public TopHud(SpriteManager sprites) {
        getStyleClass().add("hud"); // gradient bar
        setSpacing(16); // gap between the three parts
        setAlignment(Pos.CENTER); // vertically centred
        VBox left = armyBlock(sprites, Side.KINGDOM, kingdomCount, kingdomBar); // Kingdom part
        VBox right = armyBlock(sprites, Side.HORDE, hordeCount, hordeBar); // Horde part
        minute.getStyleClass().add("hud-minute"); // big gold
        scenarioName.getStyleClass().add("hud-caption"); // small grey
        phaseTag.getStyleClass().add("phase-tag"); // pill
        HBox info = new HBox(8, scenarioName, phaseTag); // map and phase on one line
        info.setAlignment(Pos.CENTER); // centred
        VBox middle = new VBox(2, minute, info); // clock column
        middle.setAlignment(Pos.CENTER); // centred
        Region spacerLeft = new Region(); // pushes the clock to the middle
        Region spacerRight = new Region(); // pushes the clock to the middle
        HBox.setHgrow(spacerLeft, Priority.ALWAYS); // grows
        HBox.setHgrow(spacerRight, Priority.ALWAYS); // grows
        getChildren().addAll(left, spacerLeft, middle, spacerRight, right); // left | clock | right
    }

    /**
     * @param sprites sprite cache
     * @param side    army
     * @param count   label for the alive count
     * @param bar     bar for the alive share
     * @return icon, name, count and strength bar of one army
     */
    private static VBox armyBlock(SpriteManager sprites, Side side, Label count, ProgressBar bar) {
        Image warrior = sprites.get(side.getSpriteFolder() + "/warrior"); // army icon picture
        ImageView icon = new ImageView(warrior); // army icon
        icon.setFitWidth(40); // icon size
        icon.setFitHeight(40); // icon size
        String sideName = side.getDisplayName(); // e.g. "Kingdom"
        Label name = new Label(sideName.toUpperCase()); // army name
        name.getStyleClass().add("hud-army-name"); // HUD text
        count.getStyleClass().add("hud-count"); // big number
        VBox text = new VBox(-2, name, count); // name above the number
        bar.setPrefWidth(230); // bar length
        HBox top; // icon and text
        VBox block; // the whole army part
        if (side == Side.KINGDOM) { // left side of the HUD
            name.getStyleClass().add("kingdom-text"); // blue
            text.setAlignment(Pos.CENTER_LEFT); // towards the left edge
            top = new HBox(8, icon, text); // icon on the outside (left)
            top.setAlignment(Pos.CENTER_LEFT); // towards the left edge
            bar.getStyleClass().add("kingdom-bar"); // blue
            block = new VBox(4, top, bar); // army part
            block.setAlignment(Pos.CENTER_LEFT); // towards the left edge
        } else { // right side of the HUD
            icon.setScaleX(-1); // face the middle
            name.getStyleClass().add("horde-text"); // red
            text.setAlignment(Pos.CENTER_RIGHT); // towards the right edge
            top = new HBox(8, text, icon); // icon on the outside (right)
            top.setAlignment(Pos.CENTER_RIGHT); // towards the right edge
            bar.getStyleClass().add("horde-bar"); // red
            bar.setScaleX(-1); // the Horde bar shrinks towards the right edge
            block = new VBox(4, top, bar); // army part
            block.setAlignment(Pos.CENTER_RIGHT); // towards the right edge
        }
        return block; // finished part
    }

    /**
     * Shows the current numbers.
     *
     * @param sim      the battle
     * @param phaseText text of the phase tag
     */
    public void update(Simulation sim, String phaseText) {
        Army k = sim.getArmy(Side.KINGDOM); // our army
        Army h = sim.getArmy(Side.HORDE); // the enemy
        kingdomCount.setText(String.valueOf(k.getAliveCount())); // alive count
        hordeCount.setText(String.valueOf(h.getAliveCount())); // alive count
        kingdomBar.setProgress(share(k)); // strength bar
        hordeBar.setProgress(share(h)); // strength bar
        minute.setText("MINUTE " + sim.getStep()); // clock
        Scenario scenario = sim.getScenario(); // the map
        scenarioName.setText(scenario.getDisplayName() + "  |  seed " + sim.getSeed()); // map and seed
        phaseTag.setText(phaseText); // Phase 1 / 2 / custom
    }

    /**
     * @param army an army
     * @return share of all units it ever fielded that are still alive (0..1)
     */
    private static double share(Army army) {
        ArmyStats stats = army.getStats(); // army totals
        int fielded = stats.getTotalFielded(); // everyone who fought
        if (fielded == 0) { // avoid dividing by zero
            return 0; // empty bar
        }
        return (double) army.getAliveCount() / fielded; // alive share
    }
}
