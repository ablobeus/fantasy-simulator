package war.events;

import war.army.Side;
import war.sim.Scenario;
import war.sim.Simulation;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Rolls the random events every step and keeps track of the active ones.
 *
 * @author Engineer 1
 */
public class EventManager {

    /** Events still running (floods, cracks, storms). */
    private final List<WorldEvent> active = new ArrayList<>();
    /** The scenario that sets the probabilities. */
    private final Scenario scenario;

    /** @param scenario scenario holding the event probabilities */
    public EventManager(Scenario scenario) {
        this.scenario = scenario; // store the probabilities source
    }

    /**
     * Step 1 of the main loop: each event type rolls its chance for this step.
     *
     * @param sim the running simulation
     */
    public void rollEvents(Simulation sim) {
        if (chance(sim, scenario.getKingdomReinforceChance())) { // Kingdom wave?
            Reinforcement wave = new Reinforcement(Side.KINGDOM); // new Kingdom wave
            start(wave, sim); // send it
        }
        if (chance(sim, scenario.getHordeReinforceChance())) { // Horde wave?
            Reinforcement wave = new Reinforcement(Side.HORDE); // new Horde wave
            start(wave, sim); // send it
        }
        if (chance(sim, scenario.getQuakeChance())) { // earthquake?
            Earthquake quake = new Earthquake(); // new quake
            start(quake, sim); // shake
        }
        if (chance(sim, scenario.getFloodChance())) { // flood?
            Flood flood = new Flood(); // new flood
            start(flood, sim); // overflow
        }
        if (!isStormActive()) { // only one storm at a time (no roll while a storm runs)
            if (chance(sim, scenario.getStormChance())) { // storm?
                ManaStorm storm = new ManaStorm(); // new storm
                start(storm, sim); // storm
            }
        }
        if (!isAlienActive()) { // only one UFO at a time (no roll while a UFO is here)
            if (chance(sim, scenario.getAlienChance())) { // invasion?
                AlienInvasion invasion = new AlienInvasion(); // new UFO
                start(invasion, sim); // invasion
            }
        }
    }

    /**
     * Step 2 of the main loop: active events count down; finished ones are ended.
     *
     * @param sim the running simulation
     */
    public void updateActive(Simulation sim) {
        List<WorldEvent> snapshot = new ArrayList<>(active); // copy: we remove while looping
        for (WorldEvent event : snapshot) { // every running event
            event.onStep(sim); // one step passed
            if (event.isFinished()) { // time is up
                String text = event.end(sim); // undo the event
                sim.log(text); // log what happened
                active.remove(event); // no longer active
            }
        }
    }

    /**
     * Triggers an event and keeps it if it lasts more than one step.
     * Also used by the user menu to force an event.
     *
     * @param event the new event
     * @param sim   the running simulation
     */
    public void start(WorldEvent event, Simulation sim) {
        String text = event.trigger(sim); // apply it
        if (text == null) { // could not happen here
            return; // nothing to track
        }
        sim.log(text); // record what happened
        if (!event.isFinished()) { // lasts a while
            active.add(event); // keep counting it down
        }
    }

    /** @return number of running events */
    public int getActiveCount() {
        return active.size(); // running events
    }

    /** @return true if a mana storm is currently running */
    private boolean isStormActive() {
        for (WorldEvent e : active) { // every running event
            if (e instanceof ManaStorm) { // a storm
                return true; // found one
            }
        }
        return false; // no storm running
    }

    /** @return true if a UFO is currently over the battlefield */
    private boolean isAlienActive() {
        for (WorldEvent e : active) { // every running event
            if (e instanceof AlienInvasion) { // a UFO
                return true; // found one
            }
        }
        return false; // no UFO running
    }

    /**
     * @param sim         the running simulation
     * @param probability chance per step (0..1)
     * @return true with the given probability
     */
    private boolean chance(Simulation sim, double probability) {
        Random eventRng = sim.getEventRng(); // random numbers for events
        double roll = eventRng.nextDouble(); // random number from 0 to 1
        return roll < probability; // true with the given chance
    }
}
