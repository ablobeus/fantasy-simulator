package war.gui;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import war.army.Army;
import war.army.ArmyStats;
import war.army.Side;
import war.policies.PolicySet;
import war.report.ArmySnapshot;

import java.util.Locale;

/**
 * Side-panel card with one army's live numbers: healer tent, mana and hazards.
 * These are exactly the numbers that show the Phase 1 problem and the Phase 2 fix.
 *
 * @author Engineer 4
 */
public final class ArmyCard extends VBox {

    /** Policy line under the title. */
    private final Label policies = new Label(); // e.g. "Triage + Mana"
    /** Patients waiting in the tent. */
    private final Label inTent = value(); // number
    /** Deaths while waiting. */
    private final Label diedWaiting = value(); // number
    /** Casters out of mana. */
    private final Label dry = value(); // e.g. "2/5"
    /** Units on floods or cracks. */
    private final Label onHazard = value(); // number
    /** Loss percentage. */
    private final Label loss = value(); // e.g. "42.6%"
    /** Average caster mana. */
    private final ProgressBar manaBar = new ProgressBar(1); // purple bar

    /**
     * Builds the card.
     *
     * @param side the army shown
     */
    public ArmyCard(Side side) {
        getStyleClass().add("panel"); // dark rounded card
        setSpacing(6); // gap between rows
        String name = side.getDisplayName(); // e.g. "Kingdom"
        Label title = new Label(name.toUpperCase()); // army name in capitals
        title.getStyleClass().add("army-card-title"); // big text
        if (side == Side.KINGDOM) { // our army
            title.getStyleClass().add("kingdom-text"); // blue
        } else { // the enemy
            title.getStyleClass().add("horde-text"); // red
        }
        policies.getStyleClass().add("muted"); // grey
        GridPane stats = new GridPane(); // name/value table
        stats.setHgap(10); // column gap
        stats.setVgap(3); // row gap
        addRow(stats, 0, "In healer tent", inTent); // healing
        addRow(stats, 1, "Died waiting", diedWaiting); // healing problem
        addRow(stats, 2, "Casters out of mana", dry); // mana problem
        addRow(stats, 3, "On flood / cracks", onHazard); // movement problem
        addRow(stats, 4, "Losses", loss); // result
        manaBar.getStyleClass().add("mana-bar"); // purple
        manaBar.setMaxWidth(Double.MAX_VALUE); // full width
        Label manaCaption = new Label("Caster mana"); // caption
        manaCaption.getStyleClass().add("stat-name"); // grey
        getChildren().addAll(title, policies, stats, manaCaption, manaBar); // stack the parts
    }

    /** @return a value label styled for the table */
    private static Label value() {
        Label label = new Label("0"); // starting text
        label.getStyleClass().add("stat-value"); // bold
        return label; // ready
    }

    /**
     * @param grid  the table
     * @param row   row index
     * @param name  stat name
     * @param value its value label
     */
    private static void addRow(GridPane grid, int row, String name, Label value) {
        Label nameLabel = new Label(name); // stat name
        nameLabel.getStyleClass().add("stat-name"); // grey
        Region spacer = new Region(); // pushes the value right
        HBox.setHgrow(spacer, Priority.ALWAYS); // grows
        HBox valueBox = new HBox(value); // right-aligned value
        valueBox.setAlignment(Pos.CENTER_RIGHT); // right
        valueBox.setMinWidth(60); // fixed column
        grid.add(nameLabel, 0, row); // left column
        grid.add(valueBox, 1, row); // right column
    }

    /**
     * Shows the latest numbers.
     *
     * @param army the army
     * @param snap its latest numbers, or null before the first step
     */
    public void update(Army army, ArmySnapshot snap) {
        PolicySet current = army.getPolicies(); // current policies
        ArmyStats stats = army.getStats(); // army totals
        policies.setText("Policies: " + current.label()); // current policies
        String lossText = String.format(Locale.US, "%.1f%%", stats.getLossPercent()); // e.g. "42.6%"
        loss.setText(lossText); // losses
        if (snap == null) { // before the first step
            return; // nothing else yet
        }
        inTent.setText(String.valueOf(snap.getInQueue())); // waiting patients
        diedWaiting.setText(String.valueOf(snap.getBledOut())); // queue deaths
        dry.setText(snap.getCastersEmpty() + " / " + snap.getCasters()); // dry casters
        onHazard.setText(String.valueOf(snap.getOnHazard())); // hazard exposure
        manaBar.setProgress(snap.getAvgManaPercent() / 100.0); // mana bar
        boolean someoneBledOut = snap.getBledOut() > 0; // soldiers died waiting
        boolean halfDry = snap.getCasters() > 0 && snap.getCastersEmpty() * 2 >= snap.getCasters(); // half are dry
        boolean inDanger = snap.getOnHazard() > 0; // units stand in hazards
        setBad(diedWaiting, someoneBledOut); // red when soldiers died waiting
        setBad(dry, halfDry); // red when half are dry
        setBad(onHazard, inDanger); // red when units stand in hazards
    }

    /**
     * @param label a value label
     * @param bad   true to colour it red
     */
    private static void setBad(Label label, boolean bad) {
        label.getStyleClass().remove("stat-bad"); // clear the old state
        if (bad) { // a problem right now
            label.getStyleClass().add("stat-bad"); // red text
        }
    }
}
