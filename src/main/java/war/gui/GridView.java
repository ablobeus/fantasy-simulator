package war.gui;

import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Line;
import javafx.util.Duration;
import war.army.Army;
import war.army.Side;
import war.policies.HealingPolicy;
import war.sim.ActionRecord;
import war.sim.Simulation;
import war.units.Unit;
import war.world.Camp;
import war.world.Cell;
import war.world.Grid;
import war.world.Terrain;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * The animated battlefield. Layers from bottom to top: terrain tiles (rivers and floods animate),
 * earthquake craters, faint grid lines, unit sprites, then {@link EffectsLayer} for everything
 * that flies or glows. After each step it reads the simulation's new {@link ActionRecord}s and
 * plays the matching animation. It only reads the simulation; it never changes it.
 * Its {@link #handle} method is the shared animation clock.
 *
 * @author Engineer 4
 */
public final class GridView extends Pane implements EventHandler<ActionEvent> {

    /** Size of one cell on screen in pixels. */
    public static final int CELL = 24;
    /** Time between ticks of the shared animation clock. */
    private static final Duration CLOCK = Duration.millis(60);
    /** Water frames change every this many clock ticks. */
    private static final int WATER_TICKS = 4;
    /** Number of flood water frames (flooded_0 .. flooded_2). */
    private static final int FLOOD_FRAMES = 3;
    /** Sprite cache. */
    private final SpriteManager sprites;
    /** Terrain picture of every cell, indexed [row][col]. */
    private final ImageView[][] tiles;
    /** Craters and other ground marks (above the tiles, under the units). */
    private final Pane groundLayer = new Pane();
    /** Layer holding the unit sprites. */
    private final Pane unitLayer = new Pane();
    /** Flying and glowing effects. */
    private final EffectsLayer effects;
    /** Sprite of every unit currently on the board, by unit id. */
    private final Map<Integer, UnitSprite> unitSprites = new HashMap<>();
    /** Open craters with the cell at their centre and their radius. */
    private final List<Crater> craters = new ArrayList<>();
    /** Queue counter above the Kingdom camp. */
    private final Label kingdomTentLabel = new Label();
    /** Queue counter above the Horde camp. */
    private final Label hordeTentLabel = new Label();
    /** Shared clock: walk cycles, water waves, splashes and lightning. */
    private final Timeline clock;
    /** Random numbers for decoration only. */
    private final Random rnd = new Random();
    /** Cells under water right now (for splashes). */
    private final List<Cell> floodedCells = new ArrayList<>();
    /** The battle being shown. */
    private Simulation sim;
    /** How many of the simulation's actions have already been animated. */
    private int playedActions;
    /** Clock tick counter. */
    private long ticks;
    /** Current water frame. */
    private int waterFrame;
    /** True while drawing the start of a battle (no spawn effects). */
    private boolean quiet;

    // ------------------------------------------------------------------ delayed animations

    /** Hurt pose and damage number, shown when the blow lands (used with EffectsLayer.later). */
    private class HitLands implements EventHandler<ActionEvent> {
        /** The HIT action. */
        private final ActionRecord action;
        /** Length of the hurt pose. */
        private final Duration hurtTime;
        /** True for small flood/crack damage (no number shown). */
        private final boolean environmentDrip;
        /** Colour of the damage number. */
        private final Color color;

        /**
         * @param action          the HIT action
         * @param hurtTime        length of the hurt pose
         * @param environmentDrip true for small flood/crack damage
         * @param color           colour of the damage number
         */
        HitLands(ActionRecord action, Duration hurtTime, boolean environmentDrip, Color color) {
            this.action = action; // remember the action
            this.hurtTime = hurtTime; // remember the time
            this.environmentDrip = environmentDrip; // remember the kind of damage
            this.color = color; // remember the colour
        }

        /** @param e the "wait finished" event */
        @Override
        public void handle(ActionEvent e) {
            UnitSprite target = unitSprites.get(action.getTargetId()); // the victim's sprite
            if (target != null) { // still drawn
                target.hurt(hurtTime); // hurt pose and knock-back
            }
            if (!environmentDrip) { // real hits get a number
                effects.damageNumber(action.getToRow(), action.getToCol(), action.getAmount(), color); // floating number
            }
        }
    }

    /** The unit falls and a ghost rises, shown when the killing blow lands (used with EffectsLayer.later). */
    private class DeathLands implements EventHandler<ActionEvent> {
        /** The DEATH action. */
        private final ActionRecord action;
        /** The dying unit's sprite. */
        private final UnitSprite sprite;

        /**
         * @param action the DEATH action
         * @param sprite the dying unit's sprite
         */
        DeathLands(ActionRecord action, UnitSprite sprite) {
            this.action = action; // remember the action
            this.sprite = sprite; // remember the sprite
        }

        /** @param e the "wait finished" event */
        @Override
        public void handle(ActionEvent e) {
            sprite.die(unitLayer); // fall, fade and leave the unit layer
            effects.soul(action.getToRow(), action.getToCol()); // ghost rises
        }
    }

    /** The unit floats up into the UFO, after the beam switches on (used with EffectsLayer.later). */
    private class AbductionStarts implements EventHandler<ActionEvent> {
        /** The abducted unit's sprite. */
        private final UnitSprite sprite;
        /** Distance up to the UFO in pixels. */
        private final double lift;

        /**
         * @param sprite the abducted unit's sprite
         * @param lift   distance up to the UFO in pixels
         */
        AbductionStarts(UnitSprite sprite, double lift) {
            this.sprite = sprite; // remember the sprite
            this.lift = lift; // remember the distance
        }

        /** @param e the "wait finished" event */
        @Override
        public void handle(ActionEvent e) {
            sprite.abduct(lift, unitLayer); // float up and leave the unit layer
        }
    }

    // ------------------------------------------------------------------ building the board

    /**
     * Builds an empty board.
     *
     * @param sprites sprite cache
     * @param rows    grid rows
     * @param cols    grid columns
     */
    public GridView(SpriteManager sprites, int rows, int cols) {
        this.sprites = sprites; // remember the cache
        this.tiles = new ImageView[rows][cols]; // terrain pictures
        double width = cols * (double) CELL; // board width
        double height = rows * (double) CELL; // board height
        Pane tileLayer = new Pane(); // bottom layer
        for (int r = 0; r < rows; r++) { // every row
            for (int c = 0; c < cols; c++) { // every column
                tiles[r][c] = buildTile(r, c); // one tile
                tileLayer.getChildren().add(tiles[r][c]); // add it to the layer
            }
        }
        groundLayer.setMouseTransparent(true); // clicks go through
        unitLayer.setMouseTransparent(true); // clicks go through
        effects = new EffectsLayer(sprites, CELL, width, height); // effects on top
        Pane gridLines = buildGridLines(rows, cols); // faint lines between cells
        getChildren().addAll(tileLayer, groundLayer, gridLines, unitLayer, effects); // layers
        setupTentLabel(kingdomTentLabel); // Kingdom queue counter
        setupTentLabel(hordeTentLabel); // Horde queue counter
        setPrefSize(width, height); // board size
        setMinSize(width, height); // never squeezed
        setMaxSize(width, height); // never stretched
        KeyFrame frame = new KeyFrame(CLOCK, this); // every tick calls handle()
        clock = new Timeline(frame); // shared animation clock
        clock.setCycleCount(Animation.INDEFINITE); // forever
        clock.play(); // start
    }

    /** @param label a queue counter to style and put on top of the board */
    private void setupTentLabel(Label label) {
        label.getStyleClass().add("tent-label"); // dark pill (see game.css)
        label.setMouseTransparent(true); // never blocks clicks
        getChildren().add(label); // on top of everything
    }

    /**
     * @param side an army
     * @return the queue counter above its camp
     */
    private Label tentLabelFor(Side side) {
        if (side == Side.KINGDOM) { // our army
            return kingdomTentLabel; // left camp
        }
        return hordeTentLabel; // right camp
    }

    /**
     * @param rows grid rows
     * @param cols grid columns
     * @return faint lines between the cells (tactics-game look)
     */
    private static Pane buildGridLines(int rows, int cols) {
        Pane lines = new Pane(); // line layer
        lines.setMouseTransparent(true); // clicks go through
        Color color = Color.rgb(0, 0, 0, 0.10); // very faint
        double width = cols * (double) CELL; // board width
        double height = rows * (double) CELL; // board height
        for (int c = 1; c < cols; c++) { // vertical lines
            double x = c * (double) CELL; // line position
            Line line = new Line(x, 0, x, height); // one line
            line.setStroke(color); // faint
            lines.getChildren().add(line); // add it
        }
        for (int r = 1; r < rows; r++) { // horizontal lines
            double y = r * (double) CELL; // line position
            Line line = new Line(0, y, width, y); // one line
            line.setStroke(color); // faint
            lines.getChildren().add(line); // add it
        }
        return lines; // the layer
    }

    /**
     * @param r row
     * @param c column
     * @return a terrain tile placed at its cell
     */
    private static ImageView buildTile(int r, int c) {
        ImageView view = new ImageView(); // empty picture
        view.setFitWidth(CELL); // cell width
        view.setFitHeight(CELL); // cell height
        view.setSmooth(true); // smooth scaling when shrinking
        view.setLayoutX(c * (double) CELL); // pixel x
        view.setLayoutY(r * (double) CELL); // pixel y
        return view; // ready
    }

    // ------------------------------------------------------------------ drawing a battle

    /**
     * Prepares the board for a new battle: removes every old sprite and effect, draws the start.
     *
     * @param battle the new battle
     */
    public void reset(Simulation battle) {
        this.sim = battle; // remember it
        unitLayer.getChildren().clear(); // remove old sprites
        unitSprites.clear(); // forget them
        groundLayer.getChildren().clear(); // remove old craters
        craters.clear(); // forget them
        effects.clear(); // remove old effects
        List<ActionRecord> oldActions = battle.getActions(); // actions recorded so far
        playedActions = oldActions.size(); // nothing old to replay
        setTranslateX(0); // stop any shake
        setTranslateY(0); // stop any shake
        Side[] sides = Side.values(); // Kingdom, Horde
        for (Side side : sides) { // both camps
            Army army = battle.getArmy(side); // the army
            Camp camp = army.getCamp(); // its camp
            Label label = tentLabelFor(side); // its counter
            label.setLayoutX(camp.getColStart() * (double) CELL + 2); // left edge of the camp
            label.setLayoutY((camp.getRowEnd() + 1) * (double) CELL + 2); // just under the camp
        }
        quiet = true; // no spawn effects for the starting armies
        refresh(battle, Duration.ZERO); // draw the start
        quiet = false; // effects from now on
    }

    /**
     * Redraws the board after a step and plays the step's actions.
     *
     * @param battle    the battle
     * @param animation length of one step's movement (Duration.ZERO = jump)
     */
    public void refresh(Simulation battle, Duration animation) {
        this.sim = battle; // remember it
        double fxMillis = animation.toMillis(); // effect length in milliseconds
        if (fxMillis < 260) { // too short to see
            fxMillis = 260; // effects never shorter than this
        }
        Duration fx = Duration.millis(fxMillis); // effect length
        drawTerrain(); // tiles, floods and craters
        Set<Integer> onBoard = new HashSet<>(); // units on the board this frame
        Side[] sides = Side.values(); // Kingdom, Horde
        for (Side side : sides) { // both armies
            Army army = battle.getArmy(side); // the army
            List<Unit> units = army.getUnits(); // its living units
            for (Unit unit : units) { // every living unit
                if (unit.isAlive() && unit.isOnGrid()) { // standing on the battlefield
                    drawUnit(unit, animation); // create or walk its sprite
                    onBoard.add(unit.getId()); // seen
                }
            }
        }
        Set<Integer> handled = playNewActions(fx); // attacks, hits, deaths, disasters
        removeMissing(onBoard, handled); // patients entering the tent fade out
        boolean storm = battle.getManaMultiplier() != 1.0; // a mana storm is running
        effects.setStorm(storm); // purple sky during a mana storm
        updateTentLabels(); // queue counters
    }

    /** Sets every tile to its ground, river or flood picture and closes finished craters. */
    private void drawTerrain() {
        floodedCells.clear(); // recount the water
        Grid grid = sim.getGrid(); // the battlefield
        for (int r = 0; r < tiles.length; r++) { // every row
            for (int c = 0; c < tiles[r].length; c++) { // every column
                Cell cell = grid.getCell(r, c); // model cell
                if (cell.getEffectiveTerrain() == Terrain.FLOODED) { // under water
                    floodedCells.add(cell); // remember for splashes
                }
                Image picture = tileImage(cell, r, c); // its picture
                tiles[r][c].setImage(picture); // show it
            }
        }
        closeFinishedCraters(); // holes whose ground has settled
    }

    /**
     * @param cell model cell
     * @param r    row
     * @param c    column
     * @return the tile picture for this cell and the current water frame
     */
    private Image tileImage(Cell cell, int r, int c) {
        Terrain t = cell.getEffectiveTerrain(); // what is visible
        if (t == Terrain.FLOODED) { // raging water: three frames, neighbours out of step
            int frame = (waterFrame + r + c) % FLOOD_FRAMES; // wave frame, different for each cell
            return sprites.get("terrain/flooded_" + frame); // wave picture
        }
        if (t == Terrain.RIVER && (waterFrame + r) % 2 == 1) { // calm river: two frames
            return sprites.pose("terrain/river", "1"); // second frame (falls back to the first)
        }
        return sprites.terrain(t); // still ground
    }

    /** Fades out craters once none of their cells are cracked any more. */
    private void closeFinishedCraters() {
        for (int i = craters.size() - 1; i >= 0; i--) { // go backwards so removing is safe
            Crater crater = craters.get(i); // this crater
            if (!anyCracked(crater)) { // the ground settled
                craters.remove(i); // forget it
                ImageView view = crater.getView(); // its picture
                FadeTransition fade = new FadeTransition(Duration.millis(800), view); // fade out
                fade.setToValue(0); // invisible
                fade.setOnFinished(new RemoveNode(groundLayer, view)); // then remove
                fade.play(); // start
            }
        }
    }

    /**
     * @param crater a crater
     * @return true if any cell in its area is still cracked
     */
    private boolean anyCracked(Crater crater) {
        Grid grid = sim.getGrid(); // the battlefield
        List<Cell> area = grid.cellsInArea(crater.getRow(), crater.getCol(), crater.getRadius()); // its area
        for (Cell cell : area) { // every cell of the crater
            if (cell.getHazard() == Terrain.CRACKED) { // still broken
                return true; // keep the crater
            }
        }
        return false; // all settled
    }

    /**
     * Creates a sprite for a new unit, or walks an existing one to its new cell.
     *
     * @param unit      the unit
     * @param animation walk length
     */
    private void drawUnit(Unit unit, Duration animation) {
        UnitSprite sprite = unitSprites.get(unit.getId()); // existing sprite?
        if (sprite == null) { // first time on the board (start, reinforcement, back from the tent)
            sprite = new UnitSprite(unit, sprites, CELL); // new sprite
            sprite.placeAt(unit.getRow(), unit.getCol()); // at its cell
            unitSprites.put(unit.getId(), sprite); // remember it
            unitLayer.getChildren().add(sprite); // show it
            if (!quiet) { // arrived during the battle
                effects.spawnPillar(unit.getRow(), unit.getCol(), unit.getSide()); // light pillar
            }
        } else { // already on the board
            sprite.glideTo(unit.getRow(), unit.getCol(), animation); // walk there
        }
        sprite.updateStatus(unit); // HP bar and transparency
    }

    // ------------------------------------------------------------------ playing the actions

    /**
     * Plays every action recorded since the last frame.
     *
     * @param fx effect length
     * @return ids of units whose sprite was handed to a death or abduction animation
     */
    private Set<Integer> playNewActions(Duration fx) {
        Set<Integer> handled = new HashSet<>(); // dying or abducted units
        Set<Integer> abducted = new HashSet<>(); // abducted units (no corpse)
        List<ActionRecord> all = sim.getActions(); // every action so far
        Duration impact = fx.multiply(0.55); // projectiles land a little after the step starts
        for (int i = playedActions; i < all.size(); i++) { // only the new ones
            ActionRecord a = all.get(i); // this action
            ActionRecord.Kind kind = a.getKind(); // what happened
            if (kind == ActionRecord.Kind.MELEE) { // sword or staff
                attackPose(a, fx); // attacker strikes
                effects.slash(a.getToRow(), a.getToCol(), a.getSide()); // slash on the target
            } else if (kind == ActionRecord.Kind.ARROW) { // arrow
                attackPose(a, fx); // archer shoots
                effects.arrow(a.getFromRow(), a.getFromCol(), a.getToRow(), a.getToCol(), impact); // arrow flies
            } else if (kind == ActionRecord.Kind.FIREBALL) { // fireball
                attackPose(a, fx); // mage casts
                effects.fireball(a.getFromRow(), a.getFromCol(), a.getToRow(), a.getToCol(), impact); // fireball flies
            } else if (kind == ActionRecord.Kind.METEOR) { // meteor
                attackPose(a, fx); // sorcerer casts
                effects.meteor(a.getToRow(), a.getToCol()); // meteor falls
                Duration fall = Duration.millis(EffectsLayer.METEOR_FALL_MS); // time until it lands
                shake(4, Duration.millis(300), fall); // the ground shakes when it lands
            } else if (kind == ActionRecord.Kind.HEAL) { // healing
                attackPose(a, fx); // healer casts
                effects.heal(a.getFromRow(), a.getFromCol()); // green sparkles
            } else if (kind == ActionRecord.Kind.HIT) { // damage
                hit(a, fx, impact); // hurt pose and number
            } else if (kind == ActionRecord.Kind.DEATH) { // death
                death(a, impact, abducted, handled); // fall and ghost
            } else if (kind == ActionRecord.Kind.ABDUCT) { // abduction
                abduct(a, abducted, handled); // float up
            } else if (kind == ActionRecord.Kind.QUAKE) { // earthquake
                quake(a); // shake and hole
            } else if (kind == ActionRecord.Kind.FLOOD) { // flood
                effects.floodSurge(a.getFromRow(), a.getFromCol(), a.getAmount()); // water rushes out
            } else if (kind == ActionRecord.Kind.UFO_ARRIVE) { // UFO arrives
                effects.ufoArrive(a.getFromRow(), a.getFromCol()); // flies in
            } else if (kind == ActionRecord.Kind.ALIEN_BEAM) { // UFO beam
                effects.ufoBeam(a.getFromRow(), a.getFromCol(), a.getAmount()); // beam and lasers
            } else if (kind == ActionRecord.Kind.UFO_LEAVE) { // UFO leaves
                effects.ufoLeave(); // flies away
            }
        }
        playedActions = all.size(); // all played
        return handled; // units already being animated out
    }

    /**
     * Attack or cast: the actor shows its attack pose facing the target.
     *
     * @param a  the action
     * @param fx effect length
     */
    private void attackPose(ActionRecord a, Duration fx) {
        UnitSprite actor = unitSprites.get(a.getActorId()); // the attacker's sprite
        if (actor == null) { // no longer on the board
            return; // nothing to show
        }
        if (a.getToRow() >= 0) { // the target is on the board (healers' patients are in the tent)
            actor.face(a.getToCol() - a.getFromCol()); // turn to the target
        }
        actor.hold(UnitSprite.Pose.ATTACK, fx.multiply(0.8)); // attack pose
    }

    /**
     * Damage: hurt pose and a floating number when the blow lands.
     *
     * @param a      the HIT action
     * @param fx     effect length
     * @param impact delay until projectiles land
     */
    private void hit(ActionRecord a, Duration fx, Duration impact) {
        boolean fromNature = a.getActorId() < 0; // flood, crack, quake or UFO
        boolean environmentDrip = fromNature && a.getAmount() < 6; // small flood/crack damage every step
        Color color; // colour of the number
        if (fromNature) { // nature hurt the unit
            color = Color.rgb(140, 220, 255); // blue
        } else { // an enemy hurt the unit
            color = Color.rgb(255, 90, 80); // red
        }
        HitLands lands = new HitLands(a, fx.multiply(0.6), environmentDrip, color); // what to show
        EffectsLayer.later(impact, lands); // when the blow lands
    }

    /**
     * Death: the unit falls, a ghost rises, the body fades.
     *
     * @param a        the DEATH action
     * @param impact   delay until the blow lands
     * @param abducted ids taken by the UFO (no corpse)
     * @param handled  ids now animated out
     */
    private void death(ActionRecord a, Duration impact, Set<Integer> abducted, Set<Integer> handled) {
        if (abducted.contains(a.getTargetId())) { // the UFO took it
            return; // the abduction animation handles it
        }
        UnitSprite sprite = unitSprites.remove(a.getTargetId()); // stop updating it
        if (sprite == null) { // never drawn
            return; // nothing to show
        }
        handled.add(a.getTargetId()); // do not fade it as a patient
        DeathLands lands = new DeathLands(a, sprite); // what to show
        EffectsLayer.later(impact, lands); // when the blow lands
    }

    /**
     * Abduction: the unit floats up into the UFO.
     *
     * @param a        the ABDUCT action
     * @param abducted ids taken by the UFO
     * @param handled  ids now animated out
     */
    private void abduct(ActionRecord a, Set<Integer> abducted, Set<Integer> handled) {
        abducted.add(a.getTargetId()); // remember: no corpse for this one
        UnitSprite sprite = unitSprites.remove(a.getTargetId()); // stop updating it
        if (sprite == null) { // never drawn
            return; // nothing to show
        }
        handled.add(a.getTargetId()); // do not fade it as a patient
        double lift = sprite.getLayoutY() - effects.ufoY(); // distance up to the UFO
        if (lift < CELL) { // UFO very close
            lift = CELL; // float at least one cell
        }
        AbductionStarts start = new AbductionStarts(sprite, lift); // what to show
        EffectsLayer.later(Duration.millis(320), start); // after the beam switches on
    }

    /**
     * Earthquake: strong shake, the ground opens into a deep hole, dust and rocks.
     *
     * @param a the QUAKE action
     */
    private void quake(ActionRecord a) {
        shake(7, Duration.millis(650), Duration.ZERO); // the whole board shakes now
        double size = (2 * a.getAmount() + 1) * CELL * 1.15; // hole covering the area
        Image craterPicture = sprites.get("effects/crater"); // deep hole picture
        ImageView hole = new ImageView(craterPicture); // shown on the board
        hole.setFitWidth(size); // width
        hole.setFitHeight(size); // height
        hole.setLayoutX((a.getFromCol() + 0.5) * CELL - size / 2); // centred
        hole.setLayoutY((a.getFromRow() + 0.5) * CELL - size / 2); // centred
        hole.setScaleX(0.05); // starts as a crack
        hole.setScaleY(0.05); // starts as a crack
        groundLayer.getChildren().add(hole); // under the units
        ScaleTransition open = new ScaleTransition(Duration.millis(650), hole); // the ground opens
        open.setToX(1); // full size
        open.setToY(1); // full size
        open.play(); // start
        Crater crater = new Crater(hole, a.getFromRow(), a.getFromCol(), a.getAmount()); // the hole
        craters.add(crater); // keep until it settles
        effects.quakeDust(a.getFromRow(), a.getFromCol(), a.getAmount()); // dust and falling rocks
    }

    /**
     * Shakes the whole board.
     *
     * @param amplitude strongest offset in pixels
     * @param duration  shake length
     * @param delay     wait before the shake starts
     */
    private void shake(double amplitude, Duration duration, Duration delay) {
        Timeline shake = new Timeline(); // the shake
        int steps = 10; // number of jolts
        for (int i = 1; i <= steps; i++) { // each jolt
            double strength = amplitude * (1.0 - (double) i / steps); // dies down
            double x = 0; // the last jolt ends in the middle
            double y = 0; // the last jolt ends in the middle
            if (i < steps) { // not the last jolt
                x = (rnd.nextDouble() * 2 - 1) * strength; // random offset
                y = (rnd.nextDouble() * 2 - 1) * strength; // random offset
            }
            Duration time = duration.multiply((double) i / steps); // when this jolt happens
            KeyValue moveX = new KeyValue(translateXProperty(), x); // horizontal offset
            KeyValue moveY = new KeyValue(translateYProperty(), y); // vertical offset
            KeyFrame jolt = new KeyFrame(time, moveX, moveY); // one jolt
            shake.getKeyFrames().add(jolt); // add it
        }
        shake.setDelay(delay); // wait first if asked
        shake.play(); // start
    }

    /**
     * Patients entering the tent fade out; dying and abducted units are already animated.
     *
     * @param onBoard ids of units still on the board
     * @param handled ids already being animated out
     */
    private void removeMissing(Set<Integer> onBoard, Set<Integer> handled) {
        List<Integer> gone = new ArrayList<>(); // ids to remove
        Set<Integer> drawnIds = unitSprites.keySet(); // every drawn unit
        for (Integer id : drawnIds) { // one id at a time
            if (!onBoard.contains(id) && !handled.contains(id)) { // walked into the tent
                gone.add(id); // remove it after the loop
            }
        }
        for (Integer id : gone) { // every unit that left
            UnitSprite sprite = unitSprites.remove(id); // forget it now
            FadeTransition fade = new FadeTransition(Duration.millis(300), sprite); // fade out
            fade.setToValue(0); // invisible at the end
            fade.setOnFinished(new RemoveNode(unitLayer, sprite)); // then remove this exact sprite
            fade.play(); // start
        }
    }

    // ------------------------------------------------------------------ the shared clock

    /**
     * Called by the shared clock every 60 ms: walk cycles, water waves, splashes and lightning.
     *
     * @param e the clock tick
     */
    @Override
    public void handle(ActionEvent e) {
        long now = System.nanoTime(); // current time
        for (UnitSprite sprite : unitSprites.values()) { // every living sprite
            sprite.tick(now); // pick its pose
        }
        ticks++; // count ticks
        if (sim == null || ticks % WATER_TICKS != 0) { // water changes less often
            return; // done for this tick
        }
        waterFrame++; // next water frame
        Grid grid = sim.getGrid(); // the battlefield
        for (int r = 0; r < tiles.length; r++) { // every row
            for (int c = 0; c < tiles[r].length; c++) { // every column
                Cell cell = grid.getCell(r, c); // model cell
                Terrain t = cell.getEffectiveTerrain(); // visible ground
                if (t == Terrain.FLOODED || t == Terrain.RIVER) { // water moves
                    Image picture = tileImage(cell, r, c); // next frame
                    tiles[r][c].setImage(picture); // show it
                }
            }
        }
        int splashes = floodedCells.size(); // the flood keeps splashing
        if (splashes > 4) { // at most four per tick
            splashes = 4; // limit
        }
        for (int i = 0; i < splashes; i++) { // a few splashes per tick
            int index = rnd.nextInt(floodedCells.size()); // random flooded cell
            Cell cell = floodedCells.get(index); // that cell
            effects.splash(cell.getRow(), cell.getCol()); // splash
        }
        if (effects.isStorm() && rnd.nextInt(5) == 0) { // storm: lightning now and then
            effects.lightning(); // flash
        }
    }

    /** Shows how many patients wait in each tent. */
    private void updateTentLabels() {
        Side[] sides = Side.values(); // Kingdom, Horde
        for (Side side : sides) { // both camps
            Army army = sim.getArmy(side); // the army
            HealingPolicy queue = army.getHealingPolicy(); // its healing queue
            Label label = tentLabelFor(side); // its counter
            label.setText("Tent: " + queue.size()); // patients waiting
        }
    }
}
