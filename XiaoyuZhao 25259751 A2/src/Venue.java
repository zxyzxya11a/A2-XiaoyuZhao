import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

/**
 * The machinery every attraction shares.
 *
 * <p>An attraction owns a waiting line, a visit history, an operator, the
 * number of visitors taken in one cycle and a cycle counter. The cycle itself
 * follows one fixed pattern in {@link #runCycle()}: ask the subclass whether it
 * may run, print the reason if it may not, otherwise take a batch from the
 * front of the line and move it into the history. A ride and a show therefore
 * share one implementation of "serve a batch" and differ only in the rules
 * returned by {@link #canRun()} and {@link #refusalReason()}.</p>
 *
 * <p>The class is abstract because a plain "attraction" is not one of the
 * park's kinds; it must not be possible to create one.</p>
 *
 * @author XiaoyuZhao
 */
public abstract class Venue {

    /** Smallest number of visitors an attraction may take in one cycle. */
    public static final int MIN_VISITORS_PER_CYCLE = 1;

    private static final int MAX_ID_LENGTH = 12;
    private static final int MAX_NAME_LENGTH = 50;

    private final String id;
    private final String name;
    private final int visitorsPerCycle;

    /** Guests waiting, oldest arrival first. */
    private final Queue<Guest> waitingLine;

    /** Guests already served, in the order they were served. */
    private final List<Guest> visitHistory;

    private Employee operator;
    private int cyclesRun;

    /** The park this attraction belongs to, used for the shared total. */
    private ParkRegistry park;

    /**
     * @param id               a short code such as {@code "R101"}; letters,
     *                         digits and hyphens only
     * @param name             the name shown in messages
     * @param visitorsPerCycle how many visitors this attraction takes at once
     * @throws IllegalArgumentException if a value is invalid
     */
    protected Venue(String id, String name, int visitorsPerCycle) {
        this.id = checkId(id);
        this.name = checkName(name);
        if (visitorsPerCycle < MIN_VISITORS_PER_CYCLE) {
            throw new IllegalArgumentException("visitors per cycle must be at least "
                    + MIN_VISITORS_PER_CYCLE + ": " + visitorsPerCycle);
        }
        this.visitorsPerCycle = visitorsPerCycle;
        this.waitingLine = new LinkedList<>();
        this.visitHistory = new ArrayList<>();
    }

    /**
     * @return the unique code of this attraction
     */
    public String getId() {
        return id;
    }

    /**
     * @return the name of this attraction
     */
    public String getName() {
        return name;
    }

    /**
     * @return how many visitors one cycle serves
     */
    public int getGuestsPerCycle() {
        return visitorsPerCycle;
    }

    /**
     * @return the staff member operating this attraction, or {@code null}
     */
    public Employee getOperator() {
        return operator;
    }

    /**
     * @return how many cycles have run today
     */
    public int getCyclesRun() {
        return cyclesRun;
    }

    /**
     * @return how many visitors are waiting
     */
    public int getWaitingLineSize() {
        return waitingLine.size();
    }

    /**
     * @return how many seats have been served
     */
    public int getHistorySize() {
        return visitHistory.size();
    }

    /**
     * Adds a visitor to the back of the line. Re-adding someone who is already
     * waiting is rejected, because one person must not hold two places.
     *
     * @param visitor the visitor joining the line
     * @return {@code true} if the visitor was added
     */
    public boolean addGuest(Guest visitor) {
        if (visitor == null) {
            log("LINE  | " + name + " cannot queue a null visitor");
            return false;
        }
        if (waitingLine.contains(visitor)) {
            // contains() uses Guest.equals, so a second object with the same id is caught.
            log("LINE  | " + visitor.getName() + " (" + visitor.getId()
                    + ") is already waiting for " + name);
            return false;
        }
        waitingLine.offer(visitor);
        log("LINE  | " + visitor.getName() + " (" + visitor.getId() + ") joined "
                + name + " line (waiting=" + waitingLine.size() + ")");
        return true;
    }

    /**
     * Removes the visitor at the front of the line, which is the person who has
     * waited longest.
     *
     * @return the visitor, or {@code null} when nobody is waiting
     */
    public Guest serveNextGuest() {
        if (waitingLine.isEmpty()) {
            log("LINE  | " + name + " has nobody waiting");
            return null;
        }
        Guest next = waitingLine.poll();
        log("LINE  | " + next.getName() + " (" + next.getId()
                + ") is next to be served at " + name);
        return next;
    }

    /**
     * @param visitor the visitor to look for
     * @return {@code true} if the visitor is waiting in this line
     */
    public boolean isWaiting(Guest visitor) {
        return visitor != null && waitingLine.contains(visitor);
    }

    /**
     * Removes one visitor from the line, for example when a guest leaves before
     * being served.
     *
     * @param visitor the visitor to remove
     * @return {@code true} if the visitor was waiting and has been removed
     */
    public boolean removeGuestFromLine(Guest visitor) {
        if (visitor == null) {
            log("LINE  | " + name + " cannot remove a null visitor");
            return false;
        }
        boolean removed = waitingLine.remove(visitor);
        if (removed) {
            log("LINE  | " + visitor.getName() + " (" + visitor.getId() + ") left the "
                    + name + " line (waiting=" + waitingLine.size() + ")");
        } else {
            log("LINE  | " + visitor.getName() + " (" + visitor.getId()
                    + ") is not waiting for " + name);
        }
        return removed;
    }

    /**
     * Prints the waiting line in arrival order.
     */
    public void displayWaitingLine() {
        int waiting = waitingLine.size();
        log("LINE  | " + name + " waiting line (" + waiting
                + (waiting == 1 ? " visitor):" : " visitors):"));
        if (waitingLine.isEmpty()) {
            log("        <empty>");
            return;
        }
        int position = 1;
        for (Guest visitor : waitingLine) {
            log("        " + position + ". " + visitor.getId() + " " + visitor.getName()
                    + " (age " + visitor.getAge() + ")");
            position++;
        }
    }

    /**
     * @return a copy of the waiting line in arrival order
     */
    public List<Guest> getWaitingLineSnapshot() {
        return new ArrayList<>(waitingLine);
    }

    /**
     * Records a visitor in the history. The same visitor may appear more than
     * once because the same person can ride again.
     *
     * @param visitor the visitor who was served
     */
    public void recordVisit(Guest visitor) {
        if (visitor == null) {
            log("HIST  | " + name + " cannot record a null visitor");
            return;
        }
        visitHistory.add(visitor);
        log("HIST  | " + visitor.getName() + " (" + visitor.getId() + ") recorded at "
                + name + " (history=" + visitHistory.size() + ")");
    }

    /**
     * @param visitor the visitor to look for
     * @return {@code true} if the visitor appears in the history
     */
    public boolean hasVisited(Guest visitor) {
        boolean found = visitor != null && visitHistory.contains(visitor);
        if (visitor == null) {
            log("HIST  | " + name + " history cannot be checked for a null visitor");
        } else {
            log("HIST  | " + visitor.getName()
                    + (found ? " is in the " : " is not in the ") + name + " history");
        }
        return found;
    }

    /**
     * Internal check used by the park when a visitor is deleted. It does not
     * print, because the caller reports the outcome once.
     *
     * @param visitor the visitor to check
     * @return {@code true} if the visitor has been served here
     */
    boolean isInHistory(Guest visitor) {
        return visitor != null && visitHistory.contains(visitor);
    }

    /**
     * @return a copy of the history in service order
     */
    public List<Guest> getHistorySnapshot() {
        return new ArrayList<>(visitHistory);
    }

    /**
     * Prints the history in service order.
     */
    public void displayHistory() {
        printHistory("in the order visitors were served", new ArrayList<>(visitHistory));
    }

    /**
     * Prints a copy of the history sorted by age. The real history is not
     * sorted, so its service order is preserved for later calls.
     */
    public void displayHistoryByAge() {
        List<Guest> ordered = new ArrayList<>(visitHistory);
        Collections.sort(ordered);
        printHistory("by age", ordered);
    }

    /**
     * Prints a copy of the history sorted by name and then ticket type. This
     * ordering is independent of age, as Part 4 requires.
     */
    public void displayHistoryByNameThenTicket() {
        List<Guest> ordered = new ArrayList<>(visitHistory);
        Collections.sort(ordered, new NameTicketOrder());
        printHistory("by name, then ticket", ordered);
    }

    /**
     * Assigns the staff member who runs this attraction.
     *
     * @param staff the operator
     * @return {@code true} if the operator was set
     */
    public boolean assignOperator(Employee staff) {
        if (staff == null) {
            log("STAFF | " + name + " cannot be assigned a null operator");
            return false;
        }
        this.operator = staff;
        log("STAFF | " + staff.getName() + " (" + staff.getPosition()
                + ") is now operating " + name);
        return true;
    }

    /**
     * Removes the current operator, if there is one.
     *
     * @return {@code true} if an operator was removed
     */
    public boolean removeOperator() {
        if (operator == null) {
            log("STAFF | " + name + " has no operator to remove");
            return false;
        }
        String nameOfOperator = operator.getName();
        operator = null;
        log("STAFF | " + nameOfOperator + " stopped operating " + name);
        return true;
    }

    /**
     * @return {@code true} when this attraction may start a cycle right now
     */
    public abstract boolean canRun();

    /**
     * @return a short explanation used when {@link #canRun()} is false
     */
    public abstract String refusalReason();

    /**
     * Runs one cycle. The sequence is fixed here and the subclass only decides
     * whether the cycle is allowed, which keeps the ride and show rules from
     * being copied around.
     *
     * @return the number of visitors served in this cycle
     */
    public final int runCycle() {
        if (!canRun()) {
            log("CYCLE | " + name + " (" + id + ") did not run: " + refusalReason());
            return 0;
        }
        return serveBatch();
    }

    /**
     * Takes up to {@link #getGuestsPerCycle()} visitors from the front of the
     * line, moves them into the history and counts the cycle.
     *
     * @return the number of visitors served
     */
    private int serveBatch() {
        int available = waitingLine.size();
        int toServe = Math.min(visitorsPerCycle, available);
        StringBuilder servedIds = new StringBuilder();

        for (int i = 0; i < toServe; i++) {
            Guest visitor = waitingLine.poll();
            visitHistory.add(visitor);
            if (servedIds.length() > 0) {
                servedIds.append(", ");
            }
            servedIds.append(visitor.getId());
        }

        cyclesRun++;
        if (toServe == 0) {
            log("CYCLE | " + name + " ran to an empty house; cycles=" + cyclesRun);
        } else {
            log("CYCLE | " + name + " served " + toServe
                    + (toServe == 1 ? " visitor " : " visitors ") + "[" + servedIds
                    + "]; cycles=" + cyclesRun + ", waiting=" + waitingLine.size()
                    + ", history=" + visitHistory.size());
        }

        // The park-wide total is updated by the attraction that actually served
        // the visitors, which is the rule Part 8 asks for.
        if (park != null) {
            park.recordGuestsServed(toServe);
        }
        return toServe;
    }

    /**
     * @return {@code "Coaster"} or {@code "Performance"}, used in messages and backups
     */
    public abstract String getType();

    /**
     * Builds a short description of the important state of this attraction.
     * The backup comparison uses it to prove that a restore rebuilt the same
     * queue, history, operator and cycle count.
     *
     * @return a single line describing this attraction
     */
    public String toSignature() {
        StringBuilder signature = new StringBuilder();
        signature.append(id).append('|');
        signature.append(operator == null ? "-" : operator.getId()).append('|');
        for (Guest visitor : waitingLine) {
            signature.append(visitor.getId()).append('>');
        }
        signature.append('|');
        for (Guest visitor : visitHistory) {
            signature.append(visitor.getId()).append('>');
        }
        signature.append('|').append(cyclesRun);
        return signature.toString();
    }

    /**
     * @return a short description of this attraction
     */
    @Override
    public String toString() {
        return getType() + "{id=" + id + ", name=" + name + ", perCycle=" + visitorsPerCycle
                + ", operator=" + (operator == null ? "none" : operator.getName())
                + ", cycles=" + cyclesRun + "}";
    }

    /**
     * Links this attraction to its park. Called by the park when the attraction
     * is registered, so a cycle can update the shared total.
     *
     * @param park the owning park
     */
    void attachParkRegistry(ParkRegistry park) {
        this.park = park;
    }

    /**
     * Restores one queue entry without printing, used only while loading a
     * backup.
     *
     * @param visitor the visitor to put back in the line
     */
    void restoreGuestToLine(Guest visitor) {
        waitingLine.offer(visitor);
    }

    /**
     * Restores one history entry without printing, used only while loading a
     * backup.
     *
     * @param visitor the visitor to put back in the history
     */
    void restoreVisit(Guest visitor) {
        visitHistory.add(visitor);
    }

    /**
     * Restores the operator without printing.
     *
     * @param staff the operator to restore
     */
    void restoreOperator(Employee staff) {
        this.operator = staff;
    }

    /**
     * Restores the cycle counter without printing.
     *
     * @param cycles the number of cycles that had already run
     */
    void restoreCycles(int cycles) {
        this.cyclesRun = Math.max(0, cycles);
    }

    /**
     * Prints one message. Kept separate so subclasses can reuse the format.
     *
     * @param message the line to print
     */
    protected void log(String message) {
        System.out.println(message);
    }

    private void printHistory(String label, List<Guest> visitors) {
        int size = visitors.size();
        log("HIST  | " + name + " history " + label + " (" + size
                + (size == 1 ? " visitor):" : " visitors):"));
        if (visitors.isEmpty()) {
            log("        <empty>");
            return;
        }
        int position = 1;
        for (Guest visitor : visitors) {
            log("        " + position + ". " + visitor.getId() + " " + visitor.getName()
                    + " (age " + visitor.getAge() + ", ticket=" + visitor.getTicketType() + ")");
            position++;
        }
    }

    private static String checkId(String id) {
        if (id == null) {
            throw new IllegalArgumentException("attraction id must not be null");
        }
        String value = id.trim();
        if (value.isEmpty()) {
            throw new IllegalArgumentException("attraction id must not be empty");
        }
        if (value.length() > MAX_ID_LENGTH) {
            throw new IllegalArgumentException("attraction id is too long: " + value);
        }
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            if (!Character.isLetterOrDigit(character) && character != '-') {
                throw new IllegalArgumentException(
                        "attraction id may use letters, digits and hyphens only: " + value);
            }
        }
        return value;
    }

    private static String checkName(String name) {
        if (name == null) {
            throw new IllegalArgumentException("attraction name must not be null");
        }
        String value = name.trim();
        if (value.isEmpty()) {
            throw new IllegalArgumentException("attraction name must not be empty");
        }
        if (value.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("attraction name is too long: " + value);
        }
        if (value.indexOf(',') >= 0) {
            throw new IllegalArgumentException("attraction name must not contain a comma: " + value);
        }
        if (value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0) {
            throw new IllegalArgumentException("attraction name must be a single line: " + value);
        }
        return value;
    }
}
