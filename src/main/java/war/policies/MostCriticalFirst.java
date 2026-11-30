package war.policies;

import war.units.Unit;

import java.util.Comparator;

/**
 * Sorting rule for triage: the patient with the lowest HP ratio comes first.
 * When two patients are equally hurt, the lower id comes first so runs are repeatable.
 *
 * @author Engineer 3
 */
public class MostCriticalFirst implements Comparator<Unit> {

    /** Creates the sorting rule. */
    public MostCriticalFirst() {
        super(); // nothing extra to set up
    }

    /**
     * @param a first patient
     * @param b second patient
     * @return negative if a should be healed first, positive if b should be healed first
     */
    @Override
    public int compare(Unit a, Unit b) {
        double ratioA = a.getHpRatio(); // how healthy patient a is
        double ratioB = b.getHpRatio(); // how healthy patient b is
        if (ratioA != ratioB) { // one patient is more hurt
            return Double.compare(ratioA, ratioB); // lower HP ratio first
        }
        return Integer.compare(a.getId(), b.getId()); // tie: lower id first
    }
}
