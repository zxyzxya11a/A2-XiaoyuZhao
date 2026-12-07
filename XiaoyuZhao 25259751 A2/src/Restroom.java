/**
 * A toilet block in the park.
 *
 * <p>A toilet is a facility, not an attraction, and it shares no ancestor with
 * a ride. It still has to be inspected, so it implements {@link Inspectable}
 * and nothing else. This is the case that proves the inspection contract is
 * reusable across otherwise unrelated types.</p>
 *
 * @author XiaoyuZhao
 */
public final class Restroom implements Inspectable {

    private static final int MAX_ID_LENGTH = 12;
    private static final int MAX_LOCATION_LENGTH = 60;

    private final String id;
    private final String location;
    private boolean underInspection;
    private String lastInspectionResult;

    /**
     * @param id       a short code such as {@code "T301"}
     * @param location where the facility is, for example {@code "Main Plaza"}
     * @throws IllegalArgumentException if a value is invalid
     */
    public Restroom(String id, String location) {
        this.id = checkId(id);
        this.location = checkLocation(location);
        this.lastInspectionResult = "not inspected yet";
    }

    /**
     * @return the code of this facility
     */
    public String getId() {
        return id;
    }

    /**
     * @return where this facility is
     */
    public String getLocation() {
        return location;
    }

    /**
     * @return a readable name for logs
     */
    @Override
    public String getInspectionTargetName() {
        return "Restroom at " + location + " (" + id + ")";
    }

    /**
     * Closes the toilet while it is being inspected.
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
     * Records the inspection result.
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
     * Reopens the toilet after the inspection.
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
     * @return {@code true} while the toilet is closed for inspection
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

    /**
     * @return a readable description of this facility
     */
    @Override
    public String toString() {
        return "Restroom{id=" + id + ", location=" + location + ", status=" + getStatus() + "}";
    }

    private static String checkId(String id) {
        if (id == null) {
            throw new IllegalArgumentException("toilet id must not be null");
        }
        String value = id.trim();
        if (value.isEmpty()) {
            throw new IllegalArgumentException("toilet id must not be empty");
        }
        if (value.length() > MAX_ID_LENGTH) {
            throw new IllegalArgumentException("toilet id is too long: " + value);
        }
        if (value.indexOf(',') >= 0) {
            throw new IllegalArgumentException("toilet id must not contain a comma: " + value);
        }
        if (value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0) {
            throw new IllegalArgumentException("toilet id must be a single line: " + value);
        }
        return value;
    }

    private static String checkLocation(String location) {
        if (location == null) {
            throw new IllegalArgumentException("toilet location must not be null");
        }
        String value = location.trim();
        if (value.isEmpty()) {
            throw new IllegalArgumentException("toilet location must not be empty");
        }
        if (value.length() > MAX_LOCATION_LENGTH) {
            throw new IllegalArgumentException("toilet location is too long: " + value);
        }
        if (value.indexOf(',') >= 0) {
            throw new IllegalArgumentException("toilet location must not contain a comma: " + value);
        }
        if (value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0) {
            throw new IllegalArgumentException("toilet location must be a single line: " + value);
        }
        return value;
    }
}
