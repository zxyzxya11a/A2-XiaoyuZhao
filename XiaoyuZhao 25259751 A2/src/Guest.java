/**
 * A park visitor.
 *
 * <p>A visitor adds one role-specific attribute, the ticket type, to the
 * identity inherited from {@link Person}. Guests are ordered by age because
 * the park needs that order for reports; the identifier is used only as a
 * stable tie-breaker when two visitors are the same age.</p>
 *
 * <p>The age ordering is a reporting order, not an identity rule: two objects
 * with the same id are the same person even if their ages differ. No sorted
 * set or sorted map of visitors is used, so this deliberate difference from
 * {@code equals} cannot corrupt a collection.</p>
 *
 * @author XiaoyuZhao
 */
public final class Guest extends Person implements Comparable<Guest> {

    /** Ticket used when the caller does not supply one. */
    public static final String DEFAULT_TICKET = "Day Pass";

    private static final int MAX_TICKET_LENGTH = 30;

    private final String ticketType;

    /**
     * Creates a visitor with an explicit ticket type.
     *
     * @param id         digits only
     * @param name       full name
     * @param age        between {@link Person#MIN_AGE} and {@link Person#MAX_AGE}
     * @param ticketType the ticket held, for example {@code "Annual Pass"}
     * @throws IllegalArgumentException if a value is invalid
     */
    public Guest(String id, String name, int age, String ticketType) {
        super(id, name, age);
        this.ticketType = checkTicket(ticketType);
    }

    /**
     * Creates a visitor with the default ticket type.
     *
     * @param id   digits only
     * @param name full name
     * @param age  between {@link Person#MIN_AGE} and {@link Person#MAX_AGE}
     */
    public Guest(String id, String name, int age) {
        this(id, name, age, DEFAULT_TICKET);
    }

    /**
     * @return the ticket type held by this visitor
     */
    public String getTicketType() {
        return ticketType;
    }

    /**
     * Orders visitors by age, then by identifier. The identifier tie-breaker
     * keeps the result deterministic when two visitors are the same age.
     *
     * @param other the visitor to compare with
     * @return a negative value, zero or a positive value
     * @throws NullPointerException if {@code other} is {@code null}
     */
    @Override
    public int compareTo(Guest other) {
        if (other == null) {
            throw new NullPointerException("cannot compare with a null visitor");
        }
        int byAge = Integer.compare(getAge(), other.getAge());
        if (byAge != 0) {
            return byAge;
        }
        return getId().compareTo(other.getId());
    }

    /**
     * @return {@code "Guest"}
     */
    @Override
    public String getPersonType() {
        return "Guest";
    }

    /**
     * @return all visitor details in a readable form
     */
    @Override
    public String toString() {
        return "Guest{" + commonDetails() + ", ticket='" + ticketType + "'}";
    }

    private static String checkTicket(String ticketType) {
        if (ticketType == null) {
            throw new IllegalArgumentException("ticket type must not be null");
        }
        String value = ticketType.trim();
        if (value.isEmpty()) {
            throw new IllegalArgumentException("ticket type must not be empty");
        }
        if (value.length() > MAX_TICKET_LENGTH) {
            throw new IllegalArgumentException("ticket type is too long: " + value);
        }
        if (value.indexOf(',') >= 0) {
            throw new IllegalArgumentException("ticket type must not contain a comma: " + value);
        }
        if (value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0) {
            throw new IllegalArgumentException("ticket type must be a single line: " + value);
        }
        return value;
    }
}
