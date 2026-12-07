/**
 * A show.
 *
 * <p>Performances use the same queue, history and cycle machinery as rides but follow
 * a different rule: a performance goes ahead whether or not anyone is waiting,
 * as long as there is an operator. A show is not inspectable, because there is
 * no machinery on stage to examine.</p>
 *
 * @author XiaoyuZhao
 */
public final class Performance extends Venue {

    /**
     * @param id               a short code such as {@code "S201"}
     * @param name             the show name
     * @param visitorsPerCycle how many visitors one performance admits
     */
    public Performance(String id, String name, int visitorsPerCycle) {
        super(id, name, visitorsPerCycle);
    }

    /**
     * A show runs whenever an operator is present, even to an empty house.
     *
     * @return {@code true} when a cycle is allowed
     */
    @Override
    public boolean canRun() {
        return getOperator() != null;
    }

    /**
     * @return a short refusal reason
     */
    @Override
    public String refusalReason() {
        return "no operator is assigned";
    }

    /**
     * @return {@code "Performance"}
     */
    @Override
    public String getType() {
        return "Performance";
    }
}
