import java.util.Comparator;

/**
 * Orders visitors by name and then by ticket type.
 *
 * <p>This is the second ordering required by Part 4. It is deliberately
 * independent of age: age ordering belongs to {@link Guest#compareTo(Guest)}
 * and must not be reused here. The ticket type decides the order for visitors
 * who share a name, which is exactly the two-attribute rule in the brief.</p>
 *
 * @author XiaoyuZhao
 */
public final class NameTicketOrder implements Comparator<Guest> {

    /**
     * Creates a comparator. The class has no state, so one instance is enough
     * for the lifetime of the application.
     */
    public NameTicketOrder() {
        // No state to initialise.
    }

    /**
     * Compares two visitors by name, then ticket type.
     *
     * @param first  the first visitor
     * @param second the second visitor
     * @return a negative value, zero or a positive value
     * @throws NullPointerException if either visitor is {@code null}
     */
    @Override
    public int compare(Guest first, Guest second) {
        if (first == null || second == null) {
            throw new NullPointerException("cannot compare null visitors");
        }
        int byName = first.getName().compareToIgnoreCase(second.getName());
        if (byName != 0) {
            return byName;
        }
        return first.getTicketType().compareToIgnoreCase(second.getTicketType());
    }
}
