/**
 * A ride.
 *
 * <p>A ride only runs when it has an operator, at least one visitor waiting and
 * it is not closed for an inspection. It is also one of the things staff
 * inspect, which is why it implements {@link Inspectable} while a show does
 * not.</p>
 *
 * @author XiaoyuZhao
 */
public final class Coaster extends Venue implements Inspectable {

    private boolean underInspection;
    private String lastInspectionResult;

    /**
     * @param id               a short code such as {@code "R101"}
     * @param name             the ride name
     * @param visitorsPerCycle how many visitors one dispatch takes
     */
    public Coaster(String id, String name, int visitorsPerCycle) {
        super(id, name, visitorsPerCycle);
        this.lastInspectionResult = "not inspected yet";
    }

    /**
     * A ride may run only when an operator is present, the queue is not empty
     * and the ride is not closed for inspection.
     *
     * @return {@code true} when a cycle is allowed
     */
    @Override
    public boolean canRun() {
        return getOperator() != null && !underInspection && getWaitingLineSize() > 0;
    }

    /**
     * Reports the first rule that blocks a cycle, in priority order.
     *
     * @return a short refusal reason
     */
    @Override
    public String refusalReason() {
        if (getOperator() == null) {
            return "no operator is assigned";
        }
        if (underInspection) {
            return "closed for inspection";
        }
        return "no visitors are waiting";
    }

    /**
     * @return {@code "Coaster"}
     */
    @Override
    public String getType() {
        return "Coaster";
    }

    /**
     * @return a readable name for logs
     */
    @Override
    public String getInspectionTargetName() {
        return getName() + " (" + getId() + ")";
    }

    /**
     * Closes the ride. While this flag is set {@link #canRun()} returns false,
     * so the ride cannot dispatch even if people are waiting.
     *
     * @param inspector the staff member carrying out the inspection
     */
    @Override
    public void beginInspection(Employee inspector) {
        if (inspector == null) {
            throw new IllegalArgumentException("inspector must not be null");
        }
        if (underInspection) {
            throw new IllegalStateException(getInspectionTargetName()
                    + " is already under inspection");
        }
        underInspection = true;
        lastInspectionResult = "in progress";
    }

    /**
     * Records the inspection result while the ride is closed.
     *
     * @param result a short description of the outcome
     */
    @Override
    public void recordInspectionResult(String result) {
        if (!underInspection) {
            throw new IllegalStateException(getInspectionTargetName()
                    + " is not under inspection");
        }
        if (result == null || result.trim().isEmpty()) {
            throw new IllegalArgumentException("inspection result must not be blank");
        }
        lastInspectionResult = result.trim();
    }

    /**
     * Reopens the ride after the inspection.
     */
    @Override
    public void endInspection() {
        if (!underInspection) {
            throw new IllegalStateException(getInspectionTargetName()
                    + " is not under inspection");
        }
        underInspection = false;
    }

    /**
     * @return {@code true} while the ride is closed for inspection
     */
    @Override
    public boolean isUnderInspection() {
        return underInspection;
    }

    /**
     * @return the last recorded inspection result
     */
    @Override
    public String getLastInspectionResult() {
        return lastInspectionResult;
    }

    /**
     * @return {@code "OPEN"} or {@code "CLOSED FOR INSPECTION"}
     */
    @Override
    public String getStatus() {
        return underInspection ? "CLOSED FOR INSPECTION" : "OPEN";
    }
}
