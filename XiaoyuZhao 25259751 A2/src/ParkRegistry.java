import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * The park repository: every attraction, visitor, staff member and facility,
 * plus the park-wide visitor total and the backup operations.
 *
 * <p>The class behaves like a small in-memory database. Identifiers are the
 * primary keys, {@link HashMap} indexes make lookup a single step, and the
 * registration list keeps reporting order stable. It also enforces the
 * constraints a database would enforce: unique identifiers, a visitor in a
 * history cannot be deleted, and a staff member who operates an attraction
 * cannot be deleted until that attraction is reassigned.</p>
 *
 * <p>The shared total is updated by the attractions themselves and protected
 * by {@code synchronized}, because several worker threads may call it during
 * Part 8.</p>
 *
 * @author XiaoyuZhao
 */
public final class ParkRegistry {

    /** Default file used for the persistent snapshot. */
    public static final String DEFAULT_DATA_FILE = "data/park.txt";

    /** Default file used for the audit trail. */
    public static final String DEFAULT_AUDIT_FILE = "data/events.log";

    private static final int MAX_POOL_SIZE = 4;
    private static final int SHUTDOWN_TIMEOUT_SECONDS = 30;

    private final Map<String, Venue> attractionsById;
    private final List<Venue> registrationOrder;
    private final Map<String, Guest> visitorsById;
    private final Map<String, Employee> staffById;
    private final Map<String, Restroom> toiletsById;
    private final List<Restroom> toiletOrder;
    private final EventLog audit;

    /** Updated by attraction threads; reads and writes are synchronized. */
    private int totalGuestsServed;

    /**
     * Creates an empty park with the default audit file.
     */
    public ParkRegistry() {
        this(DEFAULT_AUDIT_FILE);
    }

    /**
     * Creates an empty park with a chosen audit file.
     *
     * @param auditFileName the append-only audit file
     */
    public ParkRegistry(String auditFileName) {
        this.attractionsById = new HashMap<>();
        this.registrationOrder = new ArrayList<>();
        this.visitorsById = new HashMap<>();
        this.staffById = new HashMap<>();
        this.toiletsById = new HashMap<>();
        this.toiletOrder = new ArrayList<>();
        this.audit = new EventLog(auditFileName);
    }

    // ------------------------------------------------------------------
    // Venues
    // ------------------------------------------------------------------

    /**
     * Registers an attraction. The identifier is the lookup key, so a second
     * attraction with the same identifier is refused.
     *
     * @param attraction the attraction to add
     * @return {@code true} if it was registered
     */
    public boolean addVenue(Venue attraction) {
        if (attraction == null) {
            log("PARK  | cannot register a null attraction");
            return false;
        }
        if (attractionsById.containsKey(attraction.getId())) {
            log("PARK  | registration refused: id " + attraction.getId() + " is already used");
            return false;
        }
        attractionsById.put(attraction.getId(), attraction);
        registrationOrder.add(attraction);
        attraction.attachParkRegistry(this);
        log("PARK  | registered " + attraction.getType() + " " + attraction.getId()
                + " - " + attraction.getName());
        audit.record("ADD_ATTRACTION", attraction.getType(), attraction.getId(),
                attraction.getName());
        return true;
    }

    /**
     * Alias kept for the language used in the brief.
     *
     * @param attraction the attraction to add
     * @return {@code true} if it was registered
     */
    public boolean register(Venue attraction) {
        return addVenue(attraction);
    }

    /**
     * Removes an attraction and everything it holds.
     *
     * @param id the attraction identifier
     * @return {@code true} if it was removed
     */
    public boolean removeVenue(String id) {
        Venue attraction = attractionsById.get(trim(id));
        if (attraction == null) {
            log("PARK  | cannot remove: no attraction with id " + id);
            return false;
        }
        attractionsById.remove(attraction.getId());
        registrationOrder.remove(attraction);
        log("PARK  | removed " + attraction.getType() + " " + attraction.getId()
                + " - " + attraction.getName());
        audit.record("REMOVE_ATTRACTION", attraction.getType(), attraction.getId(),
                attraction.getName());
        return true;
    }

    /**
     * Finds an attraction and prints what happened.
     *
     * @param id the identifier to look for
     * @return the attraction, or {@code null}
     */
    public Venue findVenue(String id) {
        Venue attraction = attractionsById.get(trim(id));
        if (attraction == null) {
            log("PARK  | no attraction with id " + id);
        } else {
            log("PARK  | id " + id + " is " + attraction.getType() + " " + attraction.getName());
        }
        return attraction;
    }

    /**
     * Finds an attraction without printing.
     *
     * @param id the identifier to look for
     * @return the attraction, or {@code null}
     */
    public Venue getVenue(String id) {
        return attractionsById.get(trim(id));
    }

    /**
     * @return a copy of the attractions in registration order
     */
    public List<Venue> getVenues() {
        return new ArrayList<>(registrationOrder);
    }

    /**
     * Prints how many seats every attraction has served.
     */
    public void reportSeatCounts() {
        log("PARK  | seats served per attraction:");
        for (Venue attraction : registrationOrder) {
            log("        " + attraction.getId() + " " + attraction.getName()
                    + " -> " + attraction.getHistorySize());
        }
    }

    // ------------------------------------------------------------------
    // Guests
    // ------------------------------------------------------------------

    /**
     * Adds a visitor to the repository.
     *
     * @param visitor the visitor to add
     * @return {@code true} if the identifier was free
     */
    public boolean addGuest(Guest visitor) {
        if (visitor == null) {
            log("PARK  | cannot add a null visitor");
            return false;
        }
        if (visitorsById.containsKey(visitor.getId())) {
            log("PARK  | visitor id " + visitor.getId() + " is already registered");
            return false;
        }
        visitorsById.put(visitor.getId(), visitor);
        log("PARK  | registered visitor " + visitor.getId() + " - " + visitor.getName());
        audit.record("ADD_VISITOR", "visitor", visitor.getId(), visitor.getName());
        return true;
    }

    /**
     * Removes a visitor from the repository. A visitor who appears in any
     * history is kept, because the history is a permanent record. A visitor
     * who is only waiting is removed from every queue first.
     *
     * @param id the visitor identifier
     * @return {@code true} if the visitor was removed
     */
    public boolean removeGuest(String id) {
        Guest visitor = visitorsById.get(trim(id));
        if (visitor == null) {
            log("PARK  | cannot remove: no visitor with id " + id);
            return false;
        }
        for (Venue attraction : registrationOrder) {
            if (attraction.isInHistory(visitor)) {
                log("PARK  | cannot remove visitor " + id
                        + ": the visit history is a permanent record");
                return false;
            }
        }
        for (Venue attraction : registrationOrder) {
            if (attraction.isWaiting(visitor)) {
                attraction.removeGuestFromLine(visitor);
            }
        }
        visitorsById.remove(visitor.getId());
        log("PARK  | removed visitor " + visitor.getId() + " - " + visitor.getName());
        audit.record("REMOVE_VISITOR", "visitor", visitor.getId(), visitor.getName());
        return true;
    }

    /**
     * Finds a visitor and prints what happened.
     *
     * @param id the identifier to look for
     * @return the visitor, or {@code null}
     */
    public Guest findGuest(String id) {
        Guest visitor = visitorsById.get(trim(id));
        if (visitor == null) {
            log("PARK  | no visitor with id " + id);
        } else {
            log("PARK  | id " + id + " is visitor " + visitor.getName());
        }
        return visitor;
    }

    /**
     * @return a copy of the registered visitors, sorted by identifier
     */
    public List<Guest> getGuests() {
        List<Guest> visitors = new ArrayList<>(visitorsById.values());
        Collections.sort(visitors, new Comparator<Guest>() {
            @Override
            public int compare(Guest first, Guest second) {
                return first.getId().compareTo(second.getId());
            }
        });
        return visitors;
    }

    // ------------------------------------------------------------------
    // Employee
    // ------------------------------------------------------------------

    /**
     * Adds a staff member to the repository.
     *
     * @param staff the staff member to add
     * @return {@code true} if the identifier was free
     */
    public boolean addEmployee(Employee staff) {
        if (staff == null) {
            log("PARK  | cannot add a null staff member");
            return false;
        }
        if (staffById.containsKey(staff.getId())) {
            log("PARK  | staff id " + staff.getId() + " is already registered");
            return false;
        }
        staffById.put(staff.getId(), staff);
        log("PARK  | registered staff " + staff.getId() + " - " + staff.getName());
        audit.record("ADD_STAFF", "staff", staff.getId(), staff.getName());
        return true;
    }

    /**
     * Removes a staff member. A staff member who operates an attraction cannot
     * be deleted until the attraction is reassigned, which mirrors a foreign
     * key constraint.
     *
     * @param id the staff identifier
     * @return {@code true} if the staff member was removed
     */
    public boolean removeEmployee(String id) {
        Employee staff = staffById.get(trim(id));
        if (staff == null) {
            log("PARK  | cannot remove: no staff with id " + id);
            return false;
        }
        for (Venue attraction : registrationOrder) {
            if (staff.equals(attraction.getOperator())) {
                log("PARK  | cannot remove staff " + id + ": still operating "
                        + attraction.getId());
                return false;
            }
        }
        staffById.remove(staff.getId());
        log("PARK  | removed staff " + staff.getId() + " - " + staff.getName());
        audit.record("REMOVE_STAFF", "staff", staff.getId(), staff.getName());
        return true;
    }

    /**
     * Finds a staff member and prints what happened.
     *
     * @param id the identifier to look for
     * @return the staff member, or {@code null}
     */
    public Employee findEmployee(String id) {
        Employee staff = staffById.get(trim(id));
        if (staff == null) {
            log("PARK  | no staff with id " + id);
        } else {
            log("PARK  | id " + id + " is staff " + staff.getName());
        }
        return staff;
    }

    /**
     * @return a copy of the registered staff, sorted by identifier
     */
    public List<Employee> getEmployee() {
        List<Employee> staff = new ArrayList<>(staffById.values());
        Collections.sort(staff, new Comparator<Employee>() {
            @Override
            public int compare(Employee first, Employee second) {
                return first.getId().compareTo(second.getId());
            }
        });
        return staff;
    }

    // ------------------------------------------------------------------
    // Facilities
    // ------------------------------------------------------------------

    /**
     * Adds a toilet to the repository.
     *
     * @param toilet the facility to add
     * @return {@code true} if the identifier was free
     */
    public boolean addRestroom(Restroom toilet) {
        if (toilet == null) {
            log("PARK  | cannot add a null toilet");
            return false;
        }
        if (toiletsById.containsKey(toilet.getId())) {
            log("PARK  | toilet id " + toilet.getId() + " is already registered");
            return false;
        }
        toiletsById.put(toilet.getId(), toilet);
        toiletOrder.add(toilet);
        log("PARK  | registered toilet " + toilet.getId() + " at " + toilet.getLocation());
        audit.record("ADD_TOILET", "toilet", toilet.getId(), toilet.getLocation());
        return true;
    }

    /**
     * Removes a toilet from the repository.
     *
     * @param id the toilet identifier
     * @return {@code true} if it was removed
     */
    public boolean removeRestroom(String id) {
        Restroom toilet = toiletsById.get(trim(id));
        if (toilet == null) {
            log("PARK  | cannot remove: no toilet with id " + id);
            return false;
        }
        toiletsById.remove(toilet.getId());
        toiletOrder.remove(toilet);
        log("PARK  | removed toilet " + toilet.getId());
        audit.record("REMOVE_TOILET", "toilet", toilet.getId(), toilet.getLocation());
        return true;
    }

    /**
     * @return a copy of the toilets, sorted by identifier
     */
    public List<Restroom> getRestrooms() {
        List<Restroom> toilets = new ArrayList<>(toiletOrder);
        Collections.sort(toilets, new Comparator<Restroom>() {
            @Override
            public int compare(Restroom first, Restroom second) {
                return first.getId().compareTo(second.getId());
            }
        });
        return toilets;
    }

    // ------------------------------------------------------------------
    // Operations
    // ------------------------------------------------------------------

    /**
     * Puts a registered visitor into a registered attraction's queue.
     *
     * @param attractionId the attraction identifier
     * @param visitorId    the visitor identifier
     * @return {@code true} if the visitor joined
     */
    public boolean queueGuest(String attractionId, String visitorId) {
        Venue attraction = attractionsById.get(trim(attractionId));
        Guest visitor = visitorsById.get(trim(visitorId));
        if (attraction == null) {
            log("PARK  | no attraction with id " + attractionId);
            return false;
        }
        if (visitor == null) {
            log("PARK  | no visitor with id " + visitorId);
            return false;
        }
        boolean added = attraction.addGuest(visitor);
        if (added) {
            audit.record("QUEUE_VISITOR", "attraction", attractionId,
                    "visitor=" + visitorId);
        }
        return added;
    }

    /**
     * Runs one cycle at a registered attraction.
     *
     * @param attractionId the attraction identifier
     * @return the number of visitors served, or {@code -1} when not found
     */
    public int runCycle(String attractionId) {
        Venue attraction = attractionsById.get(trim(attractionId));
        if (attraction == null) {
            log("PARK  | no attraction with id " + attractionId);
            return -1;
        }
        int served = attraction.runCycle();
        audit.record("RUN_CYCLE", "attraction", attractionId, "served=" + served);
        return served;
    }

    /**
     * Assigns a registered staff member to a registered attraction.
     *
     * @param attractionId the attraction identifier
     * @param staffId      the staff identifier
     * @return {@code true} if the assignment was made
     */
    public boolean assignOperator(String attractionId, String staffId) {
        Venue attraction = attractionsById.get(trim(attractionId));
        Employee staff = staffById.get(trim(staffId));
        if (attraction == null) {
            log("PARK  | no attraction with id " + attractionId);
            return false;
        }
        if (staff == null) {
            log("PARK  | no staff with id " + staffId);
            return false;
        }
        boolean assigned = attraction.assignOperator(staff);
        if (assigned) {
            audit.record("ASSIGN_OPERATOR", "attraction", attractionId,
                    "staff=" + staffId);
        }
        return assigned;
    }

    /**
     * Removes the operator from an attraction.
     *
     * @param attractionId the attraction identifier
     * @return {@code true} if an operator was removed
     */
    public boolean removeOperator(String attractionId) {
        Venue attraction = attractionsById.get(trim(attractionId));
        if (attraction == null) {
            log("PARK  | no attraction with id " + attractionId);
            return false;
        }
        boolean removed = attraction.removeOperator();
        if (removed) {
            audit.record("REMOVE_OPERATOR", "attraction", attractionId, "-");
        }
        return removed;
    }

    /**
     * Has a staff member inspect a ride.
     *
     * @param rideId  the ride identifier
     * @param staffId the inspector identifier
     * @param result  the recorded outcome
     * @return {@code true} if the inspection ran
     */
    public boolean inspectCoaster(String rideId, String staffId, String result) {
        Venue attraction = attractionsById.get(trim(rideId));
        Employee staff = staffById.get(trim(staffId));
        if (attraction == null) {
            log("PARK  | no attraction with id " + rideId);
            return false;
        }
        if (!(attraction instanceof Coaster)) {
            log("PARK  | " + rideId + " is not a ride that can be inspected");
            return false;
        }
        if (staff == null) {
            log("PARK  | no staff with id " + staffId);
            return false;
        }
        boolean inspected = staff.performInspection((Coaster) attraction, result);
        if (inspected) {
            audit.record("INSPECT_RIDE", "attraction", rideId,
                    "staff=" + staffId + "; result=" + result);
        }
        return inspected;
    }

    /**
     * Has a staff member inspect a toilet.
     *
     * @param toiletId the toilet identifier
     * @param staffId  the inspector identifier
     * @param result   the recorded outcome
     * @return {@code true} if the inspection ran
     */
    public boolean inspectRestroom(String toiletId, String staffId, String result) {
        Restroom toilet = toiletsById.get(trim(toiletId));
        Employee staff = staffById.get(trim(staffId));
        if (toilet == null) {
            log("PARK  | no toilet with id " + toiletId);
            return false;
        }
        if (staff == null) {
            log("PARK  | no staff with id " + staffId);
            return false;
        }
        boolean inspected = staff.performInspection(toilet, result);
        if (inspected) {
            audit.record("INSPECT_TOILET", "toilet", toiletId,
                    "staff=" + staffId + "; result=" + result);
        }
        return inspected;
    }

    // ------------------------------------------------------------------
    // Queries and concurrency
    // ------------------------------------------------------------------

    /**
     * Collects every visitor the park has served, once.
     *
     * @return a set holding each visitor at most once
     */
    public Set<Guest> distinctGuests() {
        Set<Guest> unique = new HashSet<>();
        for (Venue attraction : registrationOrder) {
            unique.addAll(attraction.getHistorySnapshot());
        }
        return unique;
    }

    /**
     * @return how many different people the park has admitted today
     */
    public int countDistinctGuests() {
        return distinctGuests().size();
    }

    /**
     * @return the total number of seats served across all attractions
     */
    public int totalSeatsServed() {
        int total = 0;
        for (Venue attraction : registrationOrder) {
            total += attraction.getHistorySize();
        }
        return total;
    }

    /**
     * Adds to the park-wide total. Called by the attraction that served the
     * visitors, possibly from a worker thread.
     *
     * @param served the number of visitors just served
     */
    public synchronized void recordGuestsServed(int served) {
        if (served > 0) {
            totalGuestsServed += served;
        }
    }

    /**
     * @return the park-wide total kept up to date by the running attractions
     */
    public synchronized int getTotalGuestsServed() {
        return totalGuestsServed;
    }

    /**
     * Runs every registered attraction on a fixed thread pool, then waits for
     * all of them to finish before returning.
     *
     * @param rounds how many cycles each attraction should attempt
     * @throws IllegalArgumentException if {@code rounds} is not positive
     */
    public void runAllConcurrently(int rounds) {
        if (rounds <= 0) {
            throw new IllegalArgumentException("rounds must be greater than zero: " + rounds);
        }
        if (registrationOrder.isEmpty()) {
            log("CONC  | there are no attractions to run");
            return;
        }

        int poolSize = Math.min(registrationOrder.size(), MAX_POOL_SIZE);
        ExecutorService pool = Executors.newFixedThreadPool(poolSize);
        List<Callable<Integer>> tasks = new ArrayList<>();
        for (Venue attraction : registrationOrder) {
            tasks.add(new VenueTask(attraction, rounds));
        }
        log("CONC  | starting " + registrationOrder.size()
                + " attraction(s) on a pool of " + poolSize + " thread(s), "
                + rounds + " cycle(s) each");

        try {
            List<Future<Integer>> results = pool.invokeAll(tasks);
            int sum = 0;
            for (Future<Integer> result : results) {
                try {
                    sum += result.get();
                } catch (ExecutionException e) {
                    log("CONC  | a task failed: " + e.getCause());
                }
            }
            log("CONC  | all tasks finished; tasks served " + sum
                    + ", park-wide total " + getTotalGuestsServed());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log("CONC  | interrupted while waiting for the attractions");
        } finally {
            pool.shutdown();
            try {
                if (!pool.awaitTermination(SHUTDOWN_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                    pool.shutdownNow();
                    log("CONC  | stopped before every task finished");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                pool.shutdownNow();
            }
        }
    }

    /**
     * @return a single line describing the state of every attraction
     */
    public String signature() {
        StringBuilder builder = new StringBuilder();
        for (Venue attraction : registrationOrder) {
            builder.append(attraction.toSignature()).append(';');
        }
        return builder.toString();
    }

    // ------------------------------------------------------------------
    // Persistence
    // ------------------------------------------------------------------

    /**
     * Saves the park to a text file.
     *
     * @param fileName the file to write
     * @return {@code true} if the file was written
     */
    public boolean saveTo(String fileName) {
        boolean saved = SectionStore.save(this, fileName);
        audit.record("SAVE", "park", "-", fileName + "; success=" + saved);
        return saved;
    }

    /**
     * Loads a park from a text file. A damaged file produces a usable park
     * containing whatever could be recovered.
     *
     * @param fileName the file to read
     * @return the loaded park, never {@code null}
     */
    public static ParkRegistry loadFrom(String fileName) {
        return SectionStore.load(fileName);
    }

    /**
     * @return the audit trail used by this park
     */
    public EventLog getEventLog() {
        return audit;
    }

    /**
     * Rebuilds the park-wide served total from the restored histories. A loaded
     * park already contains served visitors, so the counter must not start at
     * zero after a restore.
     */
    void restoreTotalGuestsServed() {
        totalGuestsServed = totalSeatsServed();
    }

    /**
     * Restores a staff record without logging or auditing. Used only by the
     * storage loader.
     *
     * @param staff the staff member to restore
     */
    void restoreEmployee(Employee staff) {
        staffById.put(staff.getId(), staff);
    }

    /**
     * Restores a visitor record without logging or auditing.
     *
     * @param visitor the visitor to restore
     */
    void restoreGuest(Guest visitor) {
        visitorsById.put(visitor.getId(), visitor);
    }

    /**
     * Restores an attraction record without logging or auditing.
     *
     * @param attraction the attraction to restore
     */
    void restoreVenue(Venue attraction) {
        attractionsById.put(attraction.getId(), attraction);
        registrationOrder.add(attraction);
        attraction.attachParkRegistry(this);
    }

    /**
     * Restores a toilet record without logging or auditing.
     *
     * @param toilet the toilet to restore
     */
    void restoreRestroom(Restroom toilet) {
        toiletsById.put(toilet.getId(), toilet);
        toiletOrder.add(toilet);
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }

    private static void log(String message) {
        System.out.println(message);
    }
}
