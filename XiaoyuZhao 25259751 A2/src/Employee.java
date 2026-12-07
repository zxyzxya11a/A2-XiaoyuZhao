import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A member of park staff.
 *
 * <p>Employee add a position to the shared person identity and can inspect
 * anything that implements {@link Inspectable}. The inspection is deliberately
 * split into two steps so the caller can prove that the target is closed while
 * the check is in progress: {@link #beginInspection(Inspectable)} closes it and
 * {@link #completeInspection(Inspectable, String)} records the result and
 * reopens it.</p>
 *
 * @author XiaoyuZhao
 */
public final class Employee extends Person {

    /** Position used when the caller does not supply one. */
    public static final String DEFAULT_POSITION = "Attendant";

    private static final int MAX_POSITION_LENGTH = 40;

    /** Default result used by the one-argument convenience method. */
    public static final String DEFAULT_RESULT = "PASSED - no defects found";

    private final String position;
    private final List<String> inspectionLog;

    /**
     * Creates a staff member with an explicit position.
     *
     * @param id       digits only
     * @param name     full name
     * @param age      between {@link Person#MIN_AGE} and {@link Person#MAX_AGE}
     * @param position the job held, for example {@code "Coaster Operator"}
     * @throws IllegalArgumentException if a value is invalid
     */
    public Employee(String id, String name, int age, String position) {
        super(id, name, age);
        this.position = checkPosition(position);
        this.inspectionLog = new ArrayList<>();
    }

    /**
     * Creates a staff member with the default position.
     *
     * @param id   digits only
     * @param name full name
     * @param age  between {@link Person#MIN_AGE} and {@link Person#MAX_AGE}
     */
    public Employee(String id, String name, int age) {
        this(id, name, age, DEFAULT_POSITION);
    }

    /**
     * @return the position held by this staff member
     */
    public String getPosition() {
        return position;
    }

    /**
     * Starts an inspection. The target closes itself inside this call, so it
     * cannot be used until {@link #completeInspection(Inspectable, String)}
     * runs.
     *
     * @param target the ride or toilet to inspect
     * @return {@code true} if the inspection started
     */
    public boolean beginInspection(Inspectable target) {
        if (target == null) {
            log("STAFF | " + getName() + " cannot inspect null");
            return false;
        }
        if (target.isUnderInspection()) {
            log("STAFF | " + getName() + " skipped " + target.getInspectionTargetName()
                    + ": already under inspection");
            return false;
        }
        target.beginInspection(this);
        log("STAFF | " + getName() + " (" + position + ") started inspecting "
                + target.getInspectionTargetName() + "; status is now " + target.getStatus());
        return true;
    }

    /**
     * Records the inspection result and reopens the target. The target is
     * reopened in a finally block, so a rejected result cannot leave it closed.
     *
     * @param target the object being inspected
     * @param result a short description of the outcome
     * @throws IllegalArgumentException if {@code target} is {@code null}
     */
    public void completeInspection(Inspectable target, String result) {
        if (target == null) {
            throw new IllegalArgumentException("target must not be null");
        }
        try {
            target.recordInspectionResult(result);
        } finally {
            target.endInspection();
        }
        inspectionLog.add(target.getInspectionTargetName() + " -> " + result);
        log("STAFF | " + getName() + " finished inspecting "
                + target.getInspectionTargetName() + "; result: " + result
                + "; status is now " + target.getStatus());
    }

    /**
     * Convenience method for an inspection with the default result.
     *
     * @param target the object to inspect
     * @return {@code true} if the inspection ran
     */
    public boolean performInspection(Inspectable target) {
        return performInspection(target, DEFAULT_RESULT);
    }

    /**
     * Runs a complete inspection and records the supplied result.
     *
     * @param target the object to inspect
     * @param result the outcome to record
     * @return {@code true} if the inspection ran
     */
    public boolean performInspection(Inspectable target, String result) {
        if (!beginInspection(target)) {
            return false;
        }
        completeInspection(target, result);
        return true;
    }

    /**
     * @return an unmodifiable view of everything this staff member has checked
     */
    public List<String> getInspectionLog() {
        return Collections.unmodifiableList(inspectionLog);
    }

    /**
     * @return {@code "Employee"}
     */
    @Override
    public String getPersonType() {
        return "Employee";
    }

    /**
     * @return all staff details in a readable form
     */
    @Override
    public String toString() {
        return "Employee{" + commonDetails() + ", position='" + position + "'}";
    }

    private static String checkPosition(String position) {
        if (position == null) {
            throw new IllegalArgumentException("position must not be null");
        }
        String value = position.trim();
        if (value.isEmpty()) {
            throw new IllegalArgumentException("position must not be empty");
        }
        if (value.length() > MAX_POSITION_LENGTH) {
            throw new IllegalArgumentException("position is too long: " + value);
        }
        if (value.indexOf(',') >= 0) {
            throw new IllegalArgumentException("position must not contain a comma: " + value);
        }
        if (value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0) {
            throw new IllegalArgumentException("position must be a single line: " + value);
        }
        return value;
    }

    private static void log(String message) {
        System.out.println(message);
    }
}
