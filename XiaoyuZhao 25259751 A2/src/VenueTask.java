import java.util.concurrent.Callable;

/**
 * Runs one attraction's cycles on a worker thread and returns the number of
 * visitors it served.
 *
 * <p>The task returns its own subtotal as well as updating the park total
 * inside {@link Venue#runCycle()}. Having two independent measurements
 * makes a lost update visible: the sum of the returned values must equal the
 * park-wide counter.</p>
 *
 * @author XiaoyuZhao
 */
public final class VenueTask implements Callable<Integer> {

    private final Venue attraction;
    private final int rounds;

    /**
     * @param attraction the attraction this task operates
     * @param rounds     how many cycles to attempt
     * @throws IllegalArgumentException if an argument is invalid
     */
    public VenueTask(Venue attraction, int rounds) {
        if (attraction == null) {
            throw new IllegalArgumentException("attraction must not be null");
        }
        if (rounds <= 0) {
            throw new IllegalArgumentException("rounds must be greater than zero: " + rounds);
        }
        this.attraction = attraction;
        this.rounds = rounds;
    }

    /**
     * Runs the cycles and returns the local subtotal.
     *
     * @return the visitors served by this attraction
     */
    @Override
    public Integer call() {
        String threadName = Thread.currentThread().getName();
        System.out.println("THREAD| " + threadName + " started " + attraction.getName()
                + " for " + rounds + " cycle(s)");
        int served = 0;
        for (int i = 0; i < rounds; i++) {
            served += attraction.runCycle();
        }
        System.out.println("THREAD| " + threadName + " finished " + attraction.getName()
                + " with " + served + " visitor(s)");
        return served;
    }
}
