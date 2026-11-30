package war.policies;

import war.sim.Config;
import war.units.Unit;

import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Phase 2 healing: triage. The patient with the lowest HP ratio is treated first,
 * and patients are sent back once stabilised (a lower discharge level), so the
 * limited healer mana reaches more critical patients.
 *
 * @author Engineer 3
 */
public class TriageHealing implements HealingPolicy {

    /** Waiting patients ordered by how critical they are (lowest HP ratio first). */
    private final PriorityQueue<Unit> queue = new PriorityQueue<>(new MostCriticalFirst());

    /** Creates a new TriageHealing. */
    public TriageHealing() {
        super(); // nothing extra to set up
    }

    @Override
    public String getName() {
        return "Triage (most critical first)"; // report name
    }

    @Override
    public double getDischargeRatio() {
        return Config.TRIAGE_DISCHARGE_RATIO; // stabilise and return, freeing healers for the next critical patient
    }

    @Override
    public void admit(Unit patient) {
        queue.add(patient); // placed by priority
    }

    @Override
    public Unit nextPatient() {
        refreshOrder(); // patients bled since they were added
        return queue.poll(); // most critical patient, or null when empty
    }

    @Override
    public void remove(Unit patient) {
        queue.remove(patient); // take the dead patient out
    }

    @Override
    public int size() {
        return queue.size(); // number waiting
    }

    @Override
    public List<Unit> getWaiting() {
        return new ArrayList<>(queue); // copy (heap order)
    }

    /**
     * A PriorityQueue only orders elements when they are added. Patients lose HP while
     * waiting, so the queue is rebuilt before each choice to keep the order correct.
     */
    private void refreshOrder() {
        List<Unit> all = new ArrayList<>(queue); // take everyone out
        queue.clear(); // empty the heap
        queue.addAll(all); // re-add with current HP values
    }
}
