package war.policies;

import war.units.Unit;

import java.util.List;

/**
 * Decides the order in which wounded units in the healer tent are treated.
 * Phase 1 uses {@link FifoHealing}; Phase 2 uses {@link TriageHealing}.
 *
 * @author Engineer 3
 */
public interface HealingPolicy {

    /** @return policy name shown in reports */
    String getName();

    /** @return HP ratio at which a patient is sent back to battle */
    double getDischargeRatio();

    /** @param patient wounded unit entering the queue */
    void admit(Unit patient);

    /** @return the next patient to treat (removed from the queue), or null if empty */
    Unit nextPatient();

    /** @param patient unit to take out of the queue (it died) */
    void remove(Unit patient);

    /** @return number of waiting patients */
    int size();

    /** @return a snapshot list of the waiting patients (safe to loop over while changing the queue) */
    List<Unit> getWaiting();
}
