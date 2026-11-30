package war.gui;

import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.Timeline;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;
import war.army.Army;
import war.army.ArmyStats;
import war.army.Side;
import war.events.AlienInvasion;
import war.events.Earthquake;
import war.events.EventManager;
import war.events.Flood;
import war.events.Reinforcement;
import war.events.WorldEvent;
import war.policies.PolicySet;
import war.report.ArmySnapshot;
import war.report.StepRecord;
import war.sim.Config;
import war.sim.Scenario;
import war.sim.Simulation;

import java.util.List;
import java.util.Locale;

/**
 * The battle screen: HUD on top, animated board with controls under it,
 * army cards, chart and battle feed on the right. It drives the simulation with a
 * Timeline that calls {@link Simulation#runStep()} (the same steps as the console main loop).
 * Every button on this screen is handled by {@link #handle(ActionEvent)}.
 *
 * @author Engineer 4
 */
public final class BattleScreen extends BorderPane implements EventHandler<ActionEvent> {

    /** Milliseconds per battle minute at speed 1 (slow enough to watch every attack). */
    private static final double BASE_DELAY_MS = 550;
    /** The window (used to go back to the start screen). */
    private final WarApp app;
    /** The battlefield. */
    private final GridView gridView;
    /** Top bar. */
    private final TopHud hud;
    /** Kingdom numbers. */
    private final ArmyCard kingdomCard = new ArmyCard(Side.KINGDOM);
    /** Horde numbers. */
    private final ArmyCard hordeCard = new ArmyCard(Side.HORDE);
    /** Coloured event list. */
    private final EventFeed feed = new EventFeed();
    /** Victory / defeat screen. */
    private final ResultOverlay result;
    /** Pop-up text for big events. */
    private final Label toast = new Label();
    /** Animation of the pop-up. */
    private SequentialTransition toastAnimation;
    /** Living Kingdom units per minute. */
    private final XYChart.Series<Number, Number> kingdomSeries = new XYChart.Series<>();
    /** Living Horde units per minute. */
    private final XYChart.Series<Number, Number> hordeSeries = new XYChart.Series<>();
    /** Play / pause button. */
    private final Button playButton = new Button("PLAY");
    /** Runs one minute. */
    private final Button stepButton = new Button("STEP");
    /** Same battle again. */
    private final Button restartButton = new Button("RESTART");
    /** Back to the start screen. */
    private final Button menuButton = new Button("MENU");
    /** Speed slider. */
    private final Slider speed = new Slider(0.25, 6, 1);
    /** Triage policy switch. */
    private final ToggleButton triage = new ToggleButton("Triage healing");
    /** Mana policy switch. */
    private final ToggleButton mana = new ToggleButton("Mana rationing");
    /** Movement policy switch. */
    private final ToggleButton terrain = new ToggleButton("Terrain-aware moving");
    /** Forces an earthquake. */
    private final Button quakeButton = new Button("Earthquake");
    /** Forces a flood. */
    private final Button floodButton = new Button("Flood");
    /** Forces a Kingdom reinforcement. */
    private final Button kingdomTroopsButton = new Button("+ Kingdom troops");
    /** Forces a Horde reinforcement. */
    private final Button hordeTroopsButton = new Button("+ Horde troops");
    /** Forces an alien invasion. */
    private final Button ufoButton = new Button("UFO!");
    /** Runs one step per key frame. */
    private final Timeline timeline;
    /** The current battle. */
    private Simulation sim;
    /** Number of battle log lines already shown. */
    private int shownLogLines;
    /** Last minute added to the chart. */
    private int lastPlottedStep;

    /** The automatic clock: runs one battle minute every tick. */
    private class ClockTick implements EventHandler<ActionEvent> {
        /** @param e the clock tick */
        @Override
        public void handle(ActionEvent e) {
            step(); // one battle minute
        }
    }

    /** Changes the clock speed when the slider moves. */
    private class SpeedChange implements ChangeListener<Number> {
        /**
         * @param value    the slider value
         * @param oldValue speed before
         * @param newValue speed now
         */
        @Override
        public void changed(ObservableValue<? extends Number> value, Number oldValue, Number newValue) {
            timeline.setRate(newValue.doubleValue()); // faster or slower
        }
    }

    /**
     * Builds the battle screen (call {@link #startBattle} to fill it).
     *
     * @param sprites sprite cache
     * @param app     the window (to go back to the start screen)
     */
    public BattleScreen(SpriteManager sprites, WarApp app) {
        this.app = app; // remember the window
        getStyleClass().add("battle-screen"); // dark background
        gridView = new GridView(sprites, Config.GRID_ROWS, Config.GRID_COLS); // empty board
        hud = new TopHud(sprites); // top bar
        result = new ResultOverlay(this); // end screen (calls replay, newRandomBattle, goToMenu)
        KeyFrame frame = new KeyFrame(Duration.millis(BASE_DELAY_MS), new ClockTick()); // one step per frame
        timeline = new Timeline(frame); // the battle clock
        timeline.setCycleCount(Animation.INDEFINITE); // repeat until paused
        timeline.setRate(speed.getValue()); // starting speed
        speed.valueProperty().addListener(new SpeedChange()); // speed control
        StackPane board = buildBoard(); // the board
        VBox controls = buildControls(); // the buttons
        VBox left = new VBox(10, board, controls); // board and controls
        VBox right = buildSidePanel(); // cards, chart, feed
        HBox body = new HBox(12, left, right); // two columns
        HBox.setHgrow(right, Priority.ALWAYS); // the side panel takes the extra width
        setTop(hud); // HUD on top
        setCenter(body); // the rest below
        BorderPane.setMargin(hud, new Insets(10, 10, 8, 10)); // space around the HUD
        BorderPane.setMargin(body, new Insets(0, 10, 10, 10)); // space around the body
    }

    /** @return the board with the pop-up and the result screen stacked on it */
    private StackPane buildBoard() {
        double width = Config.GRID_COLS * (double) GridView.CELL; // board width
        double height = Config.GRID_ROWS * (double) GridView.CELL; // board height
        Rectangle clip = new Rectangle(width, height); // rounded corners
        clip.setArcWidth(14); // corner size
        clip.setArcHeight(14); // corner size
        gridView.setClip(clip); // cut the corners
        toast.getStyleClass().add("toast"); // pop-up style
        toast.setOpacity(0); // hidden
        toast.setMouseTransparent(true); // never blocks clicks
        StackPane stack = new StackPane(gridView, toast, result); // layers
        StackPane.setAlignment(toast, Pos.TOP_CENTER); // pop-up near the top
        StackPane.setMargin(toast, new Insets(16, 0, 0, 0)); // a little below the edge
        stack.getStyleClass().add("board-frame"); // glowing frame
        stack.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE); // frame hugs the board
        return stack; // finished board
    }

    /** @return the control panel under the board */
    private VBox buildControls() {
        playButton.getStyleClass().add("play-button"); // green
        playButton.setOnAction(this); // play / pause
        stepButton.setOnAction(this); // run one step
        Label speedLabel = new Label("SPEED"); // caption
        speedLabel.getStyleClass().add("section-title"); // small grey
        speed.setPrefWidth(140); // slider length
        restartButton.getStyleClass().add("ghost-button"); // outline
        restartButton.setOnAction(this); // replay the seed
        menuButton.getStyleClass().add("ghost-button"); // outline
        menuButton.setOnAction(this); // go back
        HBox playback = new HBox(8, playButton, stepButton, speedLabel, speed, spacer(), restartButton, menuButton); // row 1
        playback.setAlignment(Pos.CENTER_LEFT); // vertically centred

        Label policyLabel = new Label("PHASE 2 POLICIES"); // caption
        policyLabel.getStyleClass().add("section-title"); // small grey
        ToggleButton[] switches = {triage, mana, terrain}; // the three switches
        for (ToggleButton t : switches) { // one switch at a time
            t.getStyleClass().add("policy-toggle"); // pill switch
            t.setOnAction(this); // change the Kingdom policies
        }
        HBox policyRow = new HBox(8, policyLabel, triage, mana, terrain); // row 2
        policyRow.setAlignment(Pos.CENTER_LEFT); // vertically centred

        Label eventLabel = new Label("FORCE EVENT"); // caption
        eventLabel.getStyleClass().add("section-title"); // small grey
        setupEventButton(quakeButton, "event-quake"); // orange
        setupEventButton(floodButton, "event-flood"); // blue
        setupEventButton(kingdomTroopsButton, "event-kingdom"); // Kingdom blue
        setupEventButton(hordeTroopsButton, "event-horde"); // Horde red
        setupEventButton(ufoButton, "event-alien"); // alien green
        HBox eventRow = new HBox(8, eventLabel, quakeButton, floodButton, kingdomTroopsButton,
                hordeTroopsButton, ufoButton); // row 3
        eventRow.setAlignment(Pos.CENTER_LEFT); // vertically centred

        VBox panel = new VBox(8, playback, policyRow, eventRow); // the three rows
        panel.getStyleClass().add("panel"); // card look
        return panel; // finished panel
    }

    /**
     * @param button an event button
     * @param style  colour style class
     */
    private void setupEventButton(Button button, String style) {
        button.getStyleClass().add("event-button"); // small
        button.getStyleClass().add(style); // coloured
        button.setOnAction(this); // clicks go to handle()
    }

    /** @return a region that grows to push the next nodes right */
    private static Region spacer() {
        Region r = new Region(); // empty space
        HBox.setHgrow(r, Priority.ALWAYS); // grows
        return r; // ready
    }

    /** @return army cards, chart and battle feed */
    private VBox buildSidePanel() {
        NumberAxis xAxis = new NumberAxis(); // minutes
        NumberAxis yAxis = new NumberAxis(); // units
        LineChart<Number, Number> chart = new LineChart<>(xAxis, yAxis); // the chart
        chart.setCreateSymbols(false); // lines only
        chart.setAnimated(false); // faster updates
        chart.setLegendVisible(false); // our own coloured caption instead
        chart.setPrefHeight(150); // compact
        chart.setMinHeight(120); // never too small
        chart.getData().add(kingdomSeries); // first series = blue (default-color0)
        chart.getData().add(hordeSeries); // second series = red (default-color1)
        Label chartTitle = new Label("UNITS ALIVE"); // caption
        chartTitle.getStyleClass().add("section-title"); // small grey
        Label kDot = new Label("● Kingdom"); // blue dot
        kDot.getStyleClass().add("kingdom-text"); // blue
        Label hDot = new Label("● Horde"); // red dot
        hDot.getStyleClass().add("horde-text"); // red
        HBox chartHeader = new HBox(10, chartTitle, spacer(), kDot, hDot); // title and legend
        VBox chartPanel = new VBox(4, chartHeader, chart); // chart card
        chartPanel.getStyleClass().add("panel"); // card look

        Label feedTitle = new Label("BATTLE FEED"); // caption
        feedTitle.getStyleClass().add("section-title"); // small grey
        VBox feedPanel = new VBox(4, feedTitle, feed); // feed card
        feedPanel.getStyleClass().add("panel"); // card look
        feed.setPrefHeight(110); // small preferred size, grows with the window
        VBox.setVgrow(feed, Priority.ALWAYS); // the list fills the card
        VBox.setVgrow(feedPanel, Priority.ALWAYS); // the card fills the column

        VBox side = new VBox(10, kingdomCard, hordeCard, chartPanel, feedPanel); // the column
        side.setMinWidth(320); // readable width
        side.setPrefWidth(340); // normal width
        return side; // finished column
    }

    /**
     * Called by JavaFX when any button on this screen is clicked.
     *
     * @param e the click
     */
    @Override
    public void handle(ActionEvent e) {
        Object source = e.getSource(); // the button that was clicked
        if (source == playButton) { // play / pause
            togglePlay(); // start or stop the clock
        } else if (source == stepButton) { // one minute
            step(); // run one step
        } else if (source == restartButton) { // same battle again
            replay(); // replay the seed
        } else if (source == menuButton) { // start screen
            goToMenu(); // go back
        } else if (source == triage || source == mana || source == terrain) { // a policy switch
            applyPolicies(); // change the Kingdom policies
        } else if (source == quakeButton) { // earthquake
            forceEvent(new Earthquake()); // shake now
        } else if (source == floodButton) { // flood
            forceEvent(new Flood()); // flood now
        } else if (source == kingdomTroopsButton) { // Kingdom wave
            forceEvent(new Reinforcement(Side.KINGDOM)); // arrive now
        } else if (source == hordeTroopsButton) { // Horde wave
            forceEvent(new Reinforcement(Side.HORDE)); // arrive now
        } else if (source == ufoButton) { // aliens
            forceEvent(new AlienInvasion()); // invade now
        }
    }

    /**
     * Starts a new battle from the start-screen choices.
     *
     * @param setup scenario, phase and seed
     */
    public void startBattle(BattleSetup setup) {
        PolicySet p = setup.policies(); // Phase 1 or Phase 2
        triage.setSelected(p.isTriage()); // show the choice on the switches
        mana.setSelected(p.isRationedMana()); // show the choice on the switches
        terrain.setSelected(p.isTerrainAware()); // show the choice on the switches
        Scenario scenario = setup.getScenario(); // chosen battlefield
        long seed = setup.resolveSeed(); // typed or random seed
        load(scenario, seed); // build and show the battle
    }

    /**
     * Builds a battle with the current switches and shows it.
     *
     * @param scenario battlefield
     * @param seed     seed
     */
    private void load(Scenario scenario, long seed) {
        timeline.stop(); // stop any running battle
        playButton.setText("PLAY"); // reset the button
        result.hide(); // hide the end screen
        PolicySet chosen = selectedPolicies(); // policies from the switches
        sim = new Simulation(scenario, seed, chosen); // the new battle
        sim.setRecordActions(true); // keep every attack and hit so they can be animated
        shownLogLines = 0; // nothing logged yet
        lastPlottedStep = 0; // nothing plotted yet
        kingdomSeries.getData().clear(); // empty chart
        hordeSeries.getData().clear(); // empty chart
        feed.clear(); // empty feed
        feed.add("New battle: " + scenario.getDisplayName() + ", seed " + seed + ", Kingdom policies: "
                + chosen.label()); // first line
        gridView.reset(sim); // clear old sprites, draw the start
        redraw(Duration.ZERO); // numbers
    }

    /** Replays the current battle (same scenario and seed, current switches). */
    public void replay() {
        load(sim.getScenario(), sim.getSeed()); // same start
    }

    /** Starts the same scenario with a new random seed. */
    public void newRandomBattle() {
        long seed = System.currentTimeMillis() % 100000; // new seed from the clock
        load(sim.getScenario(), seed); // new battle
    }

    /** Stops the battle and returns to the start screen. */
    public void goToMenu() {
        timeline.stop(); // stop the clock
        playButton.setText("PLAY"); // reset the button
        app.showStart(); // show the start screen
    }

    /** Starts or pauses the automatic steps (also bound to the space bar). */
    public void togglePlay() {
        if (timeline.getStatus() == Animation.Status.RUNNING) { // currently running
            timeline.pause(); // pause
            playButton.setText("PLAY"); // button text
        } else if (!sim.isFinished()) { // paused and not over
            timeline.play(); // run
            playButton.setText("PAUSE"); // button text
        }
    }

    /** Runs one battle minute and redraws. */
    private void step() {
        if (sim.isFinished()) { // nothing left to run
            timeline.stop(); // stop the clock
            return; // done
        }
        sim.runStep(); // same order as the console main loop
        Duration walk = animationLength(); // smooth movement
        redraw(walk); // show the result
        if (sim.isFinished()) { // the battle just ended
            timeline.stop(); // stop the clock
            playButton.setText("PLAY"); // reset the button
            Army kingdom = sim.getArmy(Side.KINGDOM); // our army
            Army horde = sim.getArmy(Side.HORDE); // the enemy
            ArmyStats k = kingdom.getStats(); // Kingdom totals
            ArmyStats h = horde.getStats(); // Horde totals
            String line = String.format(Locale.US, "RESULT: %s. Kingdom loss %.1f%%, Horde loss %.1f%%",
                    sim.getOutcome(), k.getLossPercent(), h.getLossPercent()); // final line
            feed.add(line); // into the feed
            result.show(sim); // VICTORY / DEFEAT screen
        }
    }

    /** @return Kingdom policies from the three switches */
    private PolicySet selectedPolicies() {
        return new PolicySet(triage.isSelected(), mana.isSelected(), terrain.isSelected()); // switches
    }

    /** Applies the switches to the running Kingdom army. */
    private void applyPolicies() {
        PolicySet chosen = selectedPolicies(); // current switches
        Army kingdom = sim.getArmy(Side.KINGDOM); // our army
        kingdom.setPolicies(chosen); // switch the policy objects
        if (!sim.isFinished()) { // only log during the battle
            sim.log("Commander changed Kingdom policies to: " + chosen.label()); // record the decision
        }
        redraw(Duration.ZERO); // show it
    }

    /** @param event event to start right now */
    private void forceEvent(WorldEvent event) {
        if (sim.isFinished()) { // the result is final
            return; // no more events
        }
        EventManager events = sim.getEventManager(); // runs the events
        events.start(event, sim); // trigger it
        redraw(Duration.ZERO); // show it
    }

    /** @return walk length: 85% of one step at the current speed, at most 0.48 s */
    private Duration animationLength() {
        double rate = speed.getValue(); // current speed
        if (rate < 0.1) { // never divide by almost zero
            rate = 0.1; // slowest speed
        }
        double stepMillis = BASE_DELAY_MS / rate; // time per step
        double glide = stepMillis * 0.85; // glide length
        if (glide > 480) { // too slow to look good
            glide = 480; // limit
        }
        return Duration.millis(glide); // glide length
    }

    /**
     * Updates the board, HUD, cards, chart and feed.
     *
     * @param animation length of unit movement (Duration.ZERO = jump)
     */
    private void redraw(Duration animation) {
        gridView.refresh(sim, animation); // board
        hud.update(sim, phaseText()); // top bar
        StepRecord rec = sim.getLastRecord(); // latest numbers (null before the first step)
        ArmySnapshot kSnap = null; // Kingdom numbers (none before the first step)
        ArmySnapshot hSnap = null; // Horde numbers (none before the first step)
        if (rec != null) { // at least one step was run
            kSnap = rec.getKingdom(); // Kingdom numbers
            hSnap = rec.getHorde(); // Horde numbers
        }
        kingdomCard.update(sim.getArmy(Side.KINGDOM), kSnap); // Kingdom card
        hordeCard.update(sim.getArmy(Side.HORDE), hSnap); // Horde card
        if (rec != null && rec.getStep() > lastPlottedStep) { // a new minute
            XYChart.Data<Number, Number> kPoint = new XYChart.Data<>(rec.getStep(), kSnap.getAlive()); // Kingdom point
            XYChart.Data<Number, Number> hPoint = new XYChart.Data<>(rec.getStep(), hSnap.getAlive()); // Horde point
            kingdomSeries.getData().add(kPoint); // chart point
            hordeSeries.getData().add(hPoint); // chart point
            lastPlottedStep = rec.getStep(); // remember it
        }
        showNewLogLines(); // feed and pop-ups
    }

    /** Adds new log lines to the feed and pops up the most important one. */
    private void showNewLogLines() {
        List<String> log = sim.getFullLog(); // every event line so far
        while (shownLogLines < log.size()) { // lines not shown yet
            String line = log.get(shownLogLines); // next line
            feed.add(line); // into the feed
            String popup = popupFor(line); // big event?
            if (popup != null) { // yes
                String color = EventFeed.colorFor(line); // its colour
                showToast(popup, color); // show it
            }
            shownLogLines++; // next line
        }
    }

    /**
     * @param line an event line
     * @return pop-up text for big events, or null
     */
    private static String popupFor(String line) {
        if (line.contains("ALIEN INVASION")) { // UFO arrived
            return "ALIEN INVASION!"; // pop-up
        }
        if (line.contains("abducted")) { // someone taken
            return "ABDUCTED!"; // pop-up
        }
        if (line.contains("FLOOD at")) { // flood started
            return "FLOOD!"; // pop-up
        }
        if (line.contains("EARTHQUAKE at")) { // quake
            return "EARTHQUAKE!"; // pop-up
        }
        if (line.contains("MANA STORM:")) { // storm started
            return "MANA STORM"; // pop-up
        }
        if (line.contains("Horde reinforcement")) { // enemy wave
            return "HORDE REINFORCEMENTS"; // pop-up
        }
        if (line.contains("Kingdom reinforcement")) { // our wave
            return "KINGDOM REINFORCEMENTS"; // pop-up
        }
        return null; // not a big event
    }

    /**
     * Shows a short pop-up message over the board.
     *
     * @param text  message
     * @param color CSS colour of the text and border
     */
    private void showToast(String text, String color) {
        if (toastAnimation != null) { // an older pop-up is still playing
            toastAnimation.stop(); // replace it
        }
        toast.setText(text); // the message
        toast.setStyle("-fx-text-fill: " + color + "; -fx-border-color: " + color + ";"); // its colour
        FadeTransition in = new FadeTransition(Duration.millis(150), toast); // appear
        in.setFromValue(0); // invisible
        in.setToValue(1); // visible
        PauseTransition hold = new PauseTransition(Duration.millis(900)); // stay a moment
        FadeTransition out = new FadeTransition(Duration.millis(450), toast); // disappear
        out.setFromValue(1); // visible
        out.setToValue(0); // invisible
        toastAnimation = new SequentialTransition(in, hold, out); // one after another
        toastAnimation.play(); // start
    }

    /** @return "PHASE 1", "PHASE 2" or "CUSTOM: ..." for the HUD tag */
    private String phaseText() {
        Army kingdom = sim.getArmy(Side.KINGDOM); // our army
        PolicySet p = kingdom.getPolicies(); // current policies
        if (!p.isTriage() && !p.isRationedMana() && !p.isTerrainAware()) { // nothing improved
            return "PHASE 1  -  THE PROBLEM"; // baseline
        }
        if (p.isTriage() && p.isRationedMana() && p.isTerrainAware()) { // everything improved
            return "PHASE 2  -  THE SOLUTION"; // full solution
        }
        return "CUSTOM: " + p.label(); // mixed
    }
}
