package war.units;

/**
 * Objects that can produce an independent deep copy of themselves.
 * Used to start Phase 1 and Phase 2 runs from the exact same battlefield.
 *
 * @param <T> the type of the copy
 * @author Engineer 2
 */
public interface Copyable<T> {

    /** @return a new object with the same values that shares no mutable state with this one */
    T deepCopy();
}
