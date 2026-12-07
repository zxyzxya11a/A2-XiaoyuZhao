/**
 * The contract shared by everything staff can inspect.
 *
 * <p>The interface is intentionally small. A toilet is not an attraction and
 * shares no ancestor with a ride, so nothing about queues, histories or cycles
 * belongs here. It contains only the steps every inspectable object must
 * support: report a log-friendly name, close while an inspection runs, record
 * the result, reopen afterwards and report the current state.</p>
 *
 * @author XiaoyuZhao
 */
public interface Inspectable {

    /**
     * @return a name suitable for a log line, for example
     *         {@code "Thunder Run (R101)"} or {@code "Restroom at Main Plaza (T301)"}
     */
    String getInspectionTargetName();

    /**
     * Closes the object for the duration of an inspection.
     *
     * @param inspector the staff member carrying out the inspection
     */
    void beginInspection(Employee inspector);

    /**
     * Records the outcome of the inspection.
     *
     * @param result a short description of what was found
     */
    void recordInspectionResult(String result);

    /**
     * Reopens the object after the inspection.
     */
    void endInspection();

    /**
     * @return {@code true} while the object is closed for inspection
     */
    boolean isUnderInspection();

    /**
     * @return the last recorded result, or a placeholder before the first one
     */
    String getLastInspectionResult();

    /**
     * @return a short status such as {@code "OPEN"} or
     *         {@code "CLOSED FOR INSPECTION"}
     */
    String getStatus();
}
