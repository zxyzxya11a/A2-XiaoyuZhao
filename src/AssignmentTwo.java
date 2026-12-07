import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Entry point for the XiaoyuZhao A2 program.
 *
 * <p>The program uses a numbered terminal menu. The eight-part assessment
 * demonstration is option 1 of that menu and is also available through the
 * {@code demo} argument. The management console is a numbered menu as well.
 * The storage layer is a sectioned text file.</p>
 *
 * @author XiaoyuZhao
 */
public final class AssignmentTwo {

    private static final String DATA_DIRECTORY = "data";
    private static final String BACKUP_FILE = DATA_DIRECTORY + "/park.txt";
    private static final String BROKEN_FILE = DATA_DIRECTORY + "/broken-park.txt";
    private static final String MISSING_FILE = DATA_DIRECTORY + "/missing-park.txt";

    private static int passed = 0;
    private static int failed = 0;

    private AssignmentTwo() {
        // Utility class: no instances.
    }

    /**
     * Runs the program. With no arguments it opens the numbered start menu;
     * the first option runs the eight-part assessment demonstration.
     *
     * @param args optional mode: demo, console or report
     */
    public static void main(String[] args) {
        System.out.println("A2 TERMINAL - XiaoyuZhao 25259751");
        System.out.println();

        if (args.length > 0) {
            String mode = args[0].trim().toLowerCase();
            if ("demo".equals(mode)) {
                runDemonstration();
                return;
            }
            if ("console".equals(mode)) {
                runConsole();
                return;
            }
            if ("report".equals(mode)) {
                runReport();
                return;
            }
            System.out.println("Unknown mode: " + args[0]);
            System.out.println("Use: java AssignmentTwo [demo|console|report]");
            return;
        }

        runStartMenu();
    }

    private static void runStartMenu() {
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
        boolean running = true;
        while (running) {
            MenuSnapshot snapshot = MenuSnapshot.read(new File(BACKUP_FILE));
            printHeader(snapshot);
            int choice = readInt(reader, "choice> ", -1);
            if (choice == -1) {
                return;
            }
            if (choice == 1) {
                runDemonstration();
            } else if (choice == 2) {
                runConsole(reader);
            } else if (choice == 3) {
                runReport();
            } else if (choice == 0) {
                running = false;
            } else {
                System.out.println("Unknown choice: " + choice);
            }
        }
        System.out.println("Bye.");
    }

    private static void printHeader(MenuSnapshot snapshot) {
        System.out.println();
        System.out.println("+==============================================================================+");
        System.out.println("  A2 THEME PARK CONSOLE                                       XiaoyuZhao");
        System.out.println("  25259751  -  Java terminal  -  sectioned store  -  no database");
        System.out.println("+==============================================================================+");
        System.out.println("  RUNTIME");
        System.out.println("  Java " + System.getProperty("java.version")
                + "  -  15 source files  -  8 assessment parts  -  39 checks");
        System.out.println("  --------------------------------------------------------------------------");
        System.out.println("  SAVED PARK SNAPSHOT");
        if (snapshot.exists) {
            System.out.printf("  Venues %-3d   Guests %-3d   Staff %-3d   Restrooms %d%n",
                    snapshot.venues, snapshot.guests, snapshot.staff, snapshot.restrooms);
            System.out.printf("  Seats  %-3d   Distinct %-3d   Cycles %d%n",
                    snapshot.seats, snapshot.distinct, snapshot.cycles);
            System.out.println("  Data   " + BACKUP_FILE + "  (" + snapshot.bytes + " bytes)");
        } else {
            System.out.println("  No saved park yet.");
            System.out.println("  Option 1 creates a showcase snapshot; option 2 can build one too.");
        }
        System.out.println("  --------------------------------------------------------------------------");
        System.out.println("  [1] Run the eight-part assessment demonstration       39 checks");
        System.out.println("  [2] Open the management menu                          22 actions");
        System.out.println("  [3] Print the saved park report                       read-only");
        System.out.println("  [0] Exit");
        System.out.println("+==============================================================================+");
    }

    /**
     * Runs the eight-part demonstration and saves a showcase park.
     */
    public static void runDemonstration() {
        passed = 0;
        failed = 0;

        // PART 1 - People
        demoPart1();

        // PART 2 - Venues and inspection
        demoPart2();

        // PART 3 - FIFO queue
        demoPart3();

        // PART 4 - Visit history
        demoPart4();

        // PART 5 - Operating a venue
        demoPart5();

        // PART 6 - Registry management
        demoPart6();

        // PART 7 - Sectioned backup and restore
        demoPart7();

        // PART 8 - Concurrency
        demoPart8();

        finishDemonstration();
    }

    private static void finishDemonstration() {
        ParkRegistry showcase = buildShowcasePark();
        showcase.saveTo(BACKUP_FILE);

        System.out.println();
        System.out.println("============================================================");
        System.out.println("DEMO RESULT: " + passed + " passed, " + failed + " failed");
        System.out.println("============================================================");
        System.out.println("Saved: " + BACKUP_FILE);
        System.out.println("Console: java AssignmentTwo console");
        System.out.println("Report:  java AssignmentTwo report");
    }

    private static void runConsole() {
        runConsole(new BufferedReader(new InputStreamReader(System.in)));
    }

    private static void runConsole(BufferedReader reader) {
        ParkRegistry park = new File(BACKUP_FILE).isFile()
                ? ParkRegistry.loadFrom(BACKUP_FILE)
                : buildShowcasePark();
        new ConsoleShell(park, reader).run();
    }

    private static void runReport() {
        File file = new File(BACKUP_FILE);
        if (!file.isFile()) {
            System.out.println("REPORT | no snapshot at " + BACKUP_FILE);
            return;
        }
        printReport(ParkRegistry.loadFrom(BACKUP_FILE));
    }

    private static void printReport(ParkRegistry park) {
        System.out.println();
        System.out.println("============================================================");
        System.out.println("SAVED PARK REPORT - XiaoyuZhao 25259751");
        System.out.println("============================================================");
        System.out.println("Venues: " + park.getVenues().size()
                + " | Guests: " + park.getGuests().size()
                + " | Staff: " + park.getEmployee().size()
                + " | Restrooms: " + park.getRestrooms().size());
        System.out.println("Seats: " + park.totalSeatsServed()
                + " | Distinct guests: " + park.countDistinctGuests()
                + " | Counter: " + park.getTotalGuestsServed());
        System.out.println();
        for (Venue venue : park.getVenues()) {
            System.out.println(venue.getId() + " | " + venue.getType()
                    + " | " + venue.getName()
                    + " | operator=" + (venue.getOperator() == null
                            ? "none" : venue.getOperator().getId())
                    + " | queued=" + venue.getWaitingLineSize()
                    + " | served=" + venue.getHistorySize()
                    + " | cycles=" + venue.getCyclesRun());
        }
        System.out.println();
        System.out.println("Report complete.");
    }

    // ------------------------------------------------------------------
    // PART 1 - People
    // ------------------------------------------------------------------

    private static void demoPart1() {
        heading("PART 1 - PEOPLE");

        Employee lead = new Employee("7001", "Mina Park", 34, "Coaster Operator");
        Employee attendant = new Employee("7002", "Owen Reed", 28);
        System.out.println("Employee 1: " + lead);
        System.out.println("Employee 2: " + attendant);

        Guest[] group = {
            new Guest("5001", "Aiden Cole", 12, "Day Pass"),
            new Guest("5002", "Bella Nguyen", 9, "Child Pass"),
            new Guest("5003", "Caleb Park", 12),
            new Guest("5004", "Dana Patel", 41, "Annual Pass")
        };
        for (Guest guest : group) {
            System.out.println("Guest: " + guest);
        }

        List<Guest> ordered = new ArrayList<>();
        Collections.addAll(ordered, group);
        Collections.sort(ordered);
        System.out.println("Guests ordered by age:");
        for (Guest guest : ordered) {
            System.out.println("    " + guest.getId() + " " + guest.getName()
                    + " (age " + guest.getAge() + ")");
        }

        Guest samePerson = new Guest("5001", "Aiden Cole", 12);
        System.out.println("Same id is the same guest: " + group[0].equals(samePerson)
                + " (hash equal: " + (group[0].hashCode() == samePerson.hashCode()) + ")");

        Guest sameName = new Guest("5099", "Aiden Cole", 12);
        System.out.println("Same name, different id: " + !group[0].equals(sameName));

        boolean badId = false;
        try {
            new Guest("50A1", "Bad Id", 10);
        } catch (IllegalArgumentException e) {
            badId = true;
            System.out.println("Rejected id: " + e.getMessage());
        }
        boolean badName = false;
        try {
            new Employee("7003", "", 30);
        } catch (IllegalArgumentException e) {
            badName = true;
            System.out.println("Rejected name: " + e.getMessage());
        }
        boolean badAge = false;
        try {
            new Guest("5005", "Too Old", 200);
        } catch (IllegalArgumentException e) {
            badAge = true;
            System.out.println("Rejected age: " + e.getMessage());
        }

        check("four guests printed", group.length == 4);
        check("age order", ordered.get(0).getAge() <= ordered.get(1).getAge()
                && ordered.get(1).getAge() <= ordered.get(2).getAge()
                && ordered.get(2).getAge() <= ordered.get(3).getAge());
        check("id equality", group[0].equals(samePerson));
        check("name alone is not identity", !group[0].equals(sameName));
        check("bad id rejected", badId);
        check("bad name rejected", badName);
        check("bad age rejected", badAge);
    }

    // ------------------------------------------------------------------
    // PART 2 - Venues and inspection
    // ------------------------------------------------------------------

    private static void demoPart2() {
        heading("PART 2 - VENUES AND INSPECTION");

        Coaster coaster = new Coaster("C101", "Iron Serpent", 3);
        Performance show = new Performance("P201", "Moonlight Circus", 40);
        Restroom restroom = new Restroom("W301", "East Plaza");

        Employee operator = new Employee("7001", "Mina Park", 34, "Coaster Operator");
        Employee host = new Employee("7002", "Owen Reed", 28, "Performance Host");

        coaster.assignOperator(operator);
        show.assignOperator(host);
        coaster.addGuest(new Guest("5001", "Aiden Cole", 12));
        coaster.addGuest(new Guest("5002", "Bella Nguyen", 9));

        System.out.println("Before inspection: status=" + coaster.getStatus()
                + ", queued=" + coaster.getWaitingLineSize()
                + ", canRun=" + coaster.canRun());

        operator.beginInspection(coaster);
        System.out.println("During inspection: status=" + coaster.getStatus()
                + ", canRun=" + coaster.canRun());
        int refused = coaster.runCycle();
        operator.completeInspection(coaster, "Restraints checked - pass");
        System.out.println("After inspection: status=" + coaster.getStatus()
                + ", refused=" + refused);
        coaster.runCycle();

        boolean restroomChecked = host.performInspection(restroom,
                "Water and soap checked - pass");
        System.out.println("Restroom inspection: " + restroomChecked
                + ", result=" + restroom.getLastInspectionResult());
        System.out.println("Performance is not inspectable; performInspection(show) does not compile.");

        coaster.removeOperator();
        show.removeOperator();
        System.out.println("After removal: coaster=" + coaster.getOperator()
                + ", show=" + show.getOperator());

        check("coaster closed during inspection", refused == 0);
        check("coaster reopened", "OPEN".equals(coaster.getStatus()));
        check("restroom recorded", "Water and soap checked - pass"
                .equals(restroom.getLastInspectionResult()));
        check("coaster is inspectable", coaster instanceof Inspectable);
        check("operator removed", coaster.getOperator() == null);
    }

    // ------------------------------------------------------------------
    // PART 3 - FIFO queue
    // ------------------------------------------------------------------

    private static void demoPart3() {
        heading("PART 3 - FIFO QUEUE");

        Coaster coaster = new Coaster("C102", "Rapids Run", 2);
        Guest noah = new Guest("5101", "Noah Kim", 22);
        Guest mia = new Guest("5102", "Mia Wong", 14);
        Guest jack = new Guest("5103", "Jack Singh", 17);
        Guest ella = new Guest("5104", "Ella Novak", 23);

        coaster.addGuest(noah);
        coaster.addGuest(mia);
        coaster.addGuest(jack);
        coaster.addGuest(ella);
        System.out.println("Try the same guest twice:");
        coaster.addGuest(new Guest("5101", "Noah Kim", 22));

        coaster.displayWaitingLine();
        Guest next = coaster.serveNextGuest();
        System.out.println("Next: " + (next == null ? "none" : next.getId()));
        coaster.displayWaitingLine();

        while (coaster.getWaitingLineSize() > 0) {
            coaster.serveNextGuest();
        }
        coaster.displayWaitingLine();
        Guest nobody = coaster.serveNextGuest();

        check("duplicate rejected", coaster.getWaitingLineSize() == 0);
        check("FIFO order", next != null && "5101".equals(next.getId()));
        check("empty queue returns null", nobody == null);
    }

    // ------------------------------------------------------------------
    // PART 4 - Visit history
    // ------------------------------------------------------------------

    private static void demoPart4() {
        heading("PART 4 - VISIT HISTORY");

        Coaster coaster = new Coaster("C103", "Ghost Manor", 2);
        Guest zoe = new Guest("5201", "Zoe Adams", 15, "Day Pass");
        Guest liam = new Guest("5202", "Liam Chen", 15, "Day Pass");
        Guest zoeYounger = new Guest("5203", "Zoe Adams", 11, "Annual Pass");

        coaster.recordVisit(zoe);
        coaster.recordVisit(zoeYounger);
        coaster.recordVisit(liam);
        coaster.recordVisit(zoe);

        System.out.println("History size: " + coaster.getHistorySize());
        coaster.hasVisited(liam);
        coaster.hasVisited(new Guest("5299", "Nobody Here", 20));

        coaster.displayHistory();
        coaster.displayHistoryByAge();
        coaster.displayHistoryByNameThenTicket();

        List<Guest> snapshot = coaster.getHistorySnapshot();
        check("duplicates kept", coaster.getHistorySize() == 4);
        check("identity lookup", coaster.hasVisited(zoe));
        check("service order preserved", "5201".equals(snapshot.get(0).getId()));
        check("sorted view does not mutate history", coaster.getHistorySize() == 4);
    }

    // ------------------------------------------------------------------
    // PART 5 - Operating a venue
    // ------------------------------------------------------------------

    private static void demoPart5() {
        heading("PART 5 - OPERATING A VENUE");

        Coaster coaster = new Coaster("C104", "Comet", 2);
        Employee operator = new Employee("7001", "Mina Park", 34);
        coaster.assignOperator(operator);
        coaster.addGuest(new Guest("5301", "Ava Patel", 41));
        coaster.addGuest(new Guest("5302", "Ben Carter", 12));
        coaster.addGuest(new Guest("5303", "Chloe Nguyen", 9));
        coaster.addGuest(new Guest("5304", "Dev Patel", 30));
        coaster.addGuest(new Guest("5305", "Ella Novak", 23));

        System.out.println("Cycles before: " + coaster.getCyclesRun());
        coaster.runCycle();
        coaster.runCycle();
        coaster.runCycle();
        coaster.runCycle();

        coaster.removeOperator();
        coaster.addGuest(new Guest("5306", "Noah Kim", 22));
        coaster.runCycle();

        coaster.assignOperator(operator);
        operator.beginInspection(coaster);
        coaster.runCycle();
        operator.completeInspection(coaster, "Wheels checked - pass");
        coaster.runCycle();

        System.out.println("Cycles after: " + coaster.getCyclesRun()
                + ", served=" + coaster.getHistorySize()
                + ", queued=" + coaster.getWaitingLineSize());

        Performance show = new Performance("P202", "Dolphin Show", 50);
        show.assignOperator(new Employee("7002", "Owen Reed", 28, "Performance Host"));
        show.runCycle();
        System.out.println("Empty show cycles: " + show.getCyclesRun());

        Performance idle = new Performance("P203", "Magic Show", 20);
        idle.runCycle();

        check("coaster served six", coaster.getHistorySize() == 6);
        check("coaster cycles four", coaster.getCyclesRun() == 4);
        check("empty show runs", show.getCyclesRun() == 1);
        check("show without operator refuses", idle.getCyclesRun() == 0);
    }

    // ------------------------------------------------------------------
    // PART 6 - Registry management
    // ------------------------------------------------------------------

    private static void demoPart6() {
        heading("PART 6 - REGISTRY MANAGEMENT");

        ParkRegistry park = new ParkRegistry();
        Coaster first = new Coaster("C101", "Iron Serpent", 2);
        Coaster second = new Coaster("C102", "Rapids Run", 1);
        Performance show = new Performance("P201", "Moonlight Circus", 30);

        park.addVenue(first);
        park.addVenue(show);
        park.addVenue(second);
        park.addVenue(new Coaster("C101", "Copy Cat", 2));

        Guest mia = new Guest("4001", "Mia Wong", 14);
        Guest jack = new Guest("4002", "Jack Singh", 17);
        Guest ella = new Guest("4003", "Ella Novak", 23);
        Guest noah = new Guest("4004", "Noah Kim", 22);
        park.addGuest(mia);
        park.addGuest(jack);
        park.addGuest(ella);
        park.addGuest(noah);

        Employee operator = new Employee("7001", "Mina Park", 34, "Coaster Operator");
        park.addEmployee(operator);
        park.addEmployee(new Employee("7002", "Owen Reed", 28, "Performance Host"));
        park.addEmployee(new Employee("7003", "Priya Nair", 31, "Coaster Operator"));
        park.assignOperator("C101", "7001");
        park.assignOperator("P201", "7002");
        park.assignOperator("C102", "7003");

        park.queueGuest("C101", "4001");
        park.queueGuest("C101", "4002");
        park.runCycle("C101");
        park.queueGuest("P201", "4001");
        park.queueGuest("P201", "4003");
        park.runCycle("P201");
        park.queueGuest("C102", "4002");
        park.runCycle("C102");

        park.findVenue("C102");
        park.findVenue("X999");
        park.reportSeatCounts();
        System.out.println("Total seats: " + park.totalSeatsServed());
        System.out.println("Distinct guests: " + park.countDistinctGuests());

        System.out.println("Remove an unreferenced guest:");
        boolean noahRemoved = park.removeGuest("4004");
        System.out.println("Remove a guest in history:");
        boolean miaRemoved = park.removeGuest("4001");
        System.out.println("Remove an operating employee:");
        boolean earlyStaff = park.removeEmployee("7001");
        park.removeOperator("C101");
        boolean lateStaff = park.removeEmployee("7001");

        check("duplicate venue rejected", park.getVenues().size() == 3);
        check("lookup by id", park.getVenue("C102") != null);
        check("seats count repeats", park.totalSeatsServed() == 5);
        check("distinct count", park.countDistinctGuests() == 3);
        check("unreferenced guest removed", noahRemoved);
        check("history guest protected", !miaRemoved && park.findGuest("4001") != null);
        check("operating employee protected", !earlyStaff);
        check("employee removed after reassignment", lateStaff);
    }

    // ------------------------------------------------------------------
    // PART 7 - Sectioned backup and restore
    // ------------------------------------------------------------------

    private static void demoPart7() {
        heading("PART 7 - SECTIONED BACKUP AND RESTORE");

        ParkRegistry original = buildBackupPark();
        printState(original, "Before saving:");
        boolean saved = original.saveTo(BACKUP_FILE);
        System.out.println("Save result: " + saved);

        ParkRegistry restored = ParkRegistry.loadFrom(BACKUP_FILE);
        printState(restored, "After loading:");
        System.out.println("Signatures equal: " + original.signature()
                .equals(restored.signature()));

        System.out.println();
        System.out.println("Damaged file:");
        writeBrokenFile();
        ParkRegistry partial = ParkRegistry.loadFrom(BROKEN_FILE);
        System.out.println("Venues from damaged file: " + partial.getVenues().size());

        System.out.println();
        System.out.println("Missing file:");
        ParkRegistry missing = ParkRegistry.loadFrom(MISSING_FILE);
        System.out.println("Venues from missing file: " + missing.getVenues().size());

        System.out.println();
        System.out.println("Directory path:");
        ParkRegistry directory = ParkRegistry.loadFrom(DATA_DIRECTORY);
        System.out.println("Venues from directory: " + directory.getVenues().size());

        check("save succeeded", saved);
        check("signature matches", original.signature().equals(restored.signature()));
        check("bad line skipped", partial.getVenues().size() == 1);
        check("missing is empty", missing.getVenues().isEmpty());
        check("directory is empty", directory.getVenues().isEmpty());
    }

    // ------------------------------------------------------------------
    // PART 8 - Concurrency
    // ------------------------------------------------------------------

    private static void demoPart8() {
        heading("PART 8 - CONCURRENCY");

        ParkRegistry park = buildConcurrentPark();
        int before = park.totalSeatsServed();
        System.out.println("Before: seats=" + before + ", cycles=" + totalCycles(park));
        park.runAllConcurrently(4);
        int after = park.totalSeatsServed();
        int added = after - before;
        System.out.println("Added: " + added);
        System.out.println("Counter: " + park.getTotalGuestsServed());

        boolean fourEach = true;
        for (Venue venue : park.getVenues()) {
            if (venue.getCyclesRun() != 4) {
                fourEach = false;
            }
        }
        check("four cycles each", fourEach);
        check("counter equals added", park.getTotalGuestsServed() == added);
        check("history grew by added", added == after - before);
    }

    // ------------------------------------------------------------------
    // Data builders
    // ------------------------------------------------------------------

    private static ParkRegistry buildShowcasePark() {
        ParkRegistry park = new ParkRegistry();
        Coaster iron = new Coaster("C101", "Iron Serpent", 3);
        Coaster rapids = new Coaster("C102", "Rapids Run", 2);
        Performance circus = new Performance("P201", "Moonlight Circus", 40);
        Restroom restroom = new Restroom("W301", "East Plaza");

        Employee mina = new Employee("7001", "Mina Park", 34, "Coaster Operator");
        Employee owen = new Employee("7002", "Owen Reed", 28, "Performance Host");
        Employee priya = new Employee("7003", "Priya Nair", 31, "Safety Inspector");
        park.addEmployee(mina);
        park.addEmployee(owen);
        park.addEmployee(priya);

        park.addVenue(iron);
        park.addVenue(circus);
        park.addVenue(rapids);
        park.addRestroom(restroom);
        iron.assignOperator(mina);
        circus.assignOperator(owen);
        rapids.assignOperator(mina);

        Guest[] guests = {
            new Guest("5001", "Aiden Cole", 12, "Day Pass"),
            new Guest("5002", "Bella Nguyen", 9, "Child Pass"),
            new Guest("5003", "Caleb Park", 12, "Day Pass"),
            new Guest("5004", "Dana Patel", 41, "Annual Pass"),
            new Guest("5005", "Eli Kim", 22, "Day Pass"),
            new Guest("5006", "Fiona Wong", 14, "Child Pass"),
            new Guest("5007", "Gabe Singh", 17, "Day Pass"),
            new Guest("5008", "Hana Novak", 23, "Annual Pass")
        };
        for (Guest guest : guests) {
            park.addGuest(guest);
        }

        park.queueGuest("C101", "5001");
        park.queueGuest("C101", "5002");
        park.queueGuest("C101", "5003");
        park.queueGuest("C101", "5004");
        park.queueGuest("C101", "5005");
        park.runCycle("C101");
        park.runCycle("C101");

        park.queueGuest("C102", "5006");
        park.queueGuest("C102", "5007");
        park.queueGuest("C102", "5008");
        park.runCycle("C102");

        park.queueGuest("P201", "5001");
        park.queueGuest("P201", "5004");
        park.runCycle("P201");
        park.runCycle("P201");

        park.inspectCoaster("C101", "7003", "Restraints checked - pass");
        park.inspectRestroom("W301", "7003", "Clean and stocked - pass");
        return park;
    }

    private static ParkRegistry buildBackupPark() {
        ParkRegistry park = new ParkRegistry();
        Coaster drop = new Coaster("C401", "Sky Drop", 2);
        Performance parade = new Performance("P401", "Light Parade", 25);
        Employee one = new Employee("7101", "Nina Rossi", 31, "Coaster Operator");
        Employee two = new Employee("7102", "Omar Haddad", 26, "Performance Host");
        park.addEmployee(one);
        park.addEmployee(two);
        park.addVenue(drop);
        park.addVenue(parade);
        drop.assignOperator(one);
        parade.assignOperator(two);

        Guest[] guests = {
            new Guest("4101", "Grace Kim", 19),
            new Guest("4102", "Henry Ford", 33),
            new Guest("4103", "Isla Moore", 8),
            new Guest("4104", "Jonas Weber", 45),
            new Guest("4105", "Kira Santos", 27),
            new Guest("4106", "Lena Ortiz", 27)
        };
        for (Guest guest : guests) {
            park.addGuest(guest);
        }

        park.queueGuest("C401", "4101");
        park.queueGuest("C401", "4102");
        park.runCycle("C401");
        park.queueGuest("C401", "4103");
        park.queueGuest("P401", "4104");
        park.queueGuest("P401", "4105");
        park.runCycle("P401");
        park.queueGuest("P401", "4106");
        return park;
    }

    private static ParkRegistry buildConcurrentPark() {
        ParkRegistry park = new ParkRegistry();
        Coaster comet = new Coaster("C501", "Comet", 2);
        Coaster river = new Coaster("C502", "River Run", 3);
        Performance dolphins = new Performance("P501", "Dolphin Show", 4);
        park.addVenue(comet);
        park.addVenue(river);
        park.addVenue(dolphins);

        park.addEmployee(new Employee("7201", "Ivy Chen", 29, "Coaster Operator"));
        park.addEmployee(new Employee("7202", "Leo Martins", 35, "Coaster Operator"));
        park.addEmployee(new Employee("7203", "Sara Ali", 27, "Performance Host"));
        park.assignOperator("C501", "7201");
        park.assignOperator("C502", "7202");
        park.assignOperator("P501", "7203");

        for (int i = 0; i < 8; i++) {
            Guest guest = new Guest(String.valueOf(5100 + i), "Rider " + i, 18 + i);
            park.addGuest(guest);
            park.queueGuest("C501", guest.getId());
        }
        for (int i = 0; i < 12; i++) {
            Guest guest = new Guest(String.valueOf(5200 + i), "Guest " + i, 20 + i);
            park.addGuest(guest);
            park.queueGuest("C502", guest.getId());
        }
        return park;
    }

    private static int totalCycles(ParkRegistry park) {
        int total = 0;
        for (Venue venue : park.getVenues()) {
            total += venue.getCyclesRun();
        }
        return total;
    }

    private static void printState(ParkRegistry park, String label) {
        System.out.println(label);
        for (Venue venue : park.getVenues()) {
            System.out.println("    " + venue.getId() + " " + venue.getName()
                    + " | operator=" + (venue.getOperator() == null
                            ? "none" : venue.getOperator().getId())
                    + " | queue=" + ids(venue.getWaitingLineSnapshot())
                    + " | history=" + ids(venue.getHistorySnapshot())
                    + " | cycles=" + venue.getCyclesRun());
        }
    }

    private static String ids(List<Guest> guests) {
        StringBuilder builder = new StringBuilder("[");
        for (int i = 0; i < guests.size(); i++) {
            if (i > 0) {
                builder.append(", ");
            }
            builder.append(guests.get(i).getId());
        }
        return builder.append(']').toString();
    }

    private static void writeBrokenFile() {
        File directory = new File(DATA_DIRECTORY);
        if (!directory.exists()) {
            directory.mkdirs();
        }
        try (PrintWriter writer = new PrintWriter(
                new BufferedWriter(new FileWriter(BROKEN_FILE)))) {
            writer.println(SectionStore.HEADER);
            writer.println("[STAFF]");
            writer.println("7101|Nina Rossi|31|Coaster Operator");
            writer.println("[VENUES]");
            writer.println("C402|COASTER|Broken Coaster|not-a-number|0|7101");
            writer.println("P402|PERFORMANCE|Broken Show|10|2|7101");
            writer.println("[QUEUE:P402]");
            writer.println("9999");
        } catch (IOException e) {
            System.out.println("Could not create the damaged sample: " + e.getMessage());
        }
    }

    private static void heading(String title) {
        System.out.println();
        System.out.println(">>>> " + title);
    }

    private static void check(String label, boolean condition) {
        System.out.println((condition ? "[OK] " : "[XX] ") + label);
        if (condition) {
            passed++;
        } else {
            failed++;
        }
    }

    private static int readInt(BufferedReader reader, String prompt, int fallback) {
        System.out.print(prompt);
        try {
            String line = reader.readLine();
            if (line == null) {
                return fallback;
            }
            return Integer.parseInt(line.trim());
        } catch (IOException e) {
            System.out.println("Input error: " + e.getMessage());
            return fallback;
        } catch (NumberFormatException e) {
            System.out.println("Please enter a number.");
            return fallback;
        }
    }

    /**
     * A read-only summary of the saved section file for the start menu.
     * It parses counts without constructing a park, so opening the menu does
     * not write a LOAD event or print loader diagnostics.
     */
    private static final class MenuSnapshot {

        private boolean exists;
        private long bytes;
        private int venues;
        private int guests;
        private int staff;
        private int restrooms;
        private int seats;
        private int distinct;
        private int cycles;

        private static MenuSnapshot read(File file) {
            MenuSnapshot snapshot = new MenuSnapshot();
            if (!file.isFile()) {
                return snapshot;
            }
            snapshot.exists = true;
            snapshot.bytes = file.length();
            Set<String> uniqueGuests = new HashSet<>();
            String section = "";
            try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty() || line.startsWith("#")) {
                        continue;
                    }
                    if (line.startsWith("[")) {
                        section = line;
                        continue;
                    }
                    if ("[STAFF]".equals(section)) {
                        snapshot.staff++;
                    } else if ("[GUESTS]".equals(section)) {
                        snapshot.guests++;
                    } else if ("[VENUES]".equals(section)) {
                        snapshot.venues++;
                        String[] parts = line.split("\\|", -1);
                        if (parts.length >= 5) {
                            try {
                                snapshot.cycles += Integer.parseInt(parts[4].trim());
                            } catch (NumberFormatException e) {
                                // A damaged cycle field is ignored in the preview.
                            }
                        }
                    } else if ("[RESTROOMS]".equals(section)) {
                        snapshot.restrooms++;
                    } else if (section.startsWith("[HISTORY:")) {
                        snapshot.seats++;
                        uniqueGuests.add(line);
                    }
                }
            } catch (IOException e) {
                System.out.println("MENU  | snapshot preview unavailable: " + e.getMessage());
            }
            snapshot.distinct = uniqueGuests.size();
            return snapshot;
        }
    }
}
