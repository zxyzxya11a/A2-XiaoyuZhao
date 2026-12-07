import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.List;

/**
 * Numbered terminal menu for the park.
 *
 * <p>The operator chooses a number from a grouped menu, then answers the
 * prompts for that operation. All business rules still live in
 * {@link ParkRegistry}; this class only handles input and output.</p>
 *
 * @author XiaoyuZhao
 */
public final class ConsoleShell {

    private final BufferedReader input;
    private ParkRegistry park;
    private boolean running;

    /**
     * @param park  the park to manage
     * @param input the command input stream
     */
    public ConsoleShell(ParkRegistry park, BufferedReader input) {
        if (park == null) {
            throw new IllegalArgumentException("park must not be null");
        }
        if (input == null) {
            throw new IllegalArgumentException("input must not be null");
        }
        this.park = park;
        this.input = input;
        this.running = true;
    }

    /**
     * Runs the numbered menu until {@code 0} or end of input.
     */
    public void run() {
        System.out.println();
        System.out.println("============================================================");
        System.out.println("A2 MANAGEMENT MENU - XiaoyuZhao 25259751");
        System.out.println("============================================================");
        while (running) {
            printMenu();
            int choice = readInt("choice> ", -1);
            if (choice == -1) {
                running = false;
                break;
            }
            handle(choice);
        }
        System.out.println("SHELL | session closed");
    }

    /**
     * @return the park currently being managed
     */
    public ParkRegistry getParkRegistry() {
        return park;
    }

    private void handle(int choice) {
        switch (choice) {
            case 1:
                listVenues();
                break;
            case 2:
                listGuests();
                break;
            case 3:
                listStaff();
                break;
            case 4:
                listRestrooms();
                break;
            case 5:
                viewVenue();
                break;
            case 6:
                viewAudit();
                break;
            case 7:
                addVenue();
                break;
            case 8:
                removeVenue();
                break;
            case 9:
                addGuest();
                break;
            case 10:
                removeGuest();
                break;
            case 11:
                addStaff();
                break;
            case 12:
                removeStaff();
                break;
            case 13:
                assign();
                break;
            case 14:
                queue();
                break;
            case 15:
                runCycle();
                break;
            case 16:
                inspect();
                break;
            case 17:
                addRestroom();
                break;
            case 18:
                removeRestroom();
                break;
            case 19:
                report();
                break;
            case 20:
                save();
                break;
            case 21:
                load();
                break;
            case 22:
                AssignmentTwo.runDemonstration();
                this.park = ParkRegistry.loadFrom(ParkRegistry.DEFAULT_DATA_FILE);
                System.out.println("SHELL | demonstration park loaded");
                break;
            case 0:
                quit();
                break;
            default:
                System.out.println("SHELL | unknown option: " + choice);
                break;
        }
    }

    private void printMenu() {
        System.out.println();
        System.out.println("--- view records ------------------------------------------");
        System.out.println(" 1. List venues");
        System.out.println(" 2. List guests");
        System.out.println(" 3. List staff");
        System.out.println(" 4. List restrooms");
        System.out.println(" 5. View one venue (queue and history)");
        System.out.println(" 6. View audit trail");
        System.out.println("--- venues ------------------------------------------------");
        System.out.println(" 7. Add venue");
        System.out.println(" 8. Remove venue");
        System.out.println("--- guests ------------------------------------------------");
        System.out.println(" 9. Add guest");
        System.out.println("10. Remove guest");
        System.out.println("--- staff -------------------------------------------------");
        System.out.println("11. Add staff");
        System.out.println("12. Remove staff");
        System.out.println("13. Assign operator");
        System.out.println("--- operations --------------------------------------------");
        System.out.println("14. Queue a guest");
        System.out.println("15. Run one cycle");
        System.out.println("16. Inspect a coaster or restroom");
        System.out.println("--- facilities --------------------------------------------");
        System.out.println("17. Add restroom");
        System.out.println("18. Remove restroom");
        System.out.println("--- reports and persistence -------------------------------");
        System.out.println("19. Statistics");
        System.out.println("20. Save park");
        System.out.println("21. Load park");
        System.out.println("22. Run the eight-part demonstration");
        System.out.println(" 0. Exit");
    }

    private void listVenues() {
        System.out.println("SHELL | " + park.getVenues().size() + " venues");
        for (Venue venue : park.getVenues()) {
            System.out.println("  " + venue.getId() + " | " + venue.getType()
                    + " | " + venue.getName()
                    + " | operator=" + (venue.getOperator() == null
                            ? "none" : venue.getOperator().getId())
                    + " | queued=" + venue.getWaitingLineSize()
                    + " | served=" + venue.getHistorySize()
                    + " | cycles=" + venue.getCyclesRun());
        }
    }

    private void listGuests() {
        System.out.println("SHELL | " + park.getGuests().size() + " guests");
        for (Guest guest : park.getGuests()) {
            System.out.println("  " + guest.getId() + " | " + guest.getName()
                    + " | age=" + guest.getAge() + " | ticket=" + guest.getTicketType());
        }
    }

    private void listStaff() {
        System.out.println("SHELL | " + park.getEmployee().size() + " staff");
        for (Employee member : park.getEmployee()) {
            System.out.println("  " + member.getId() + " | " + member.getName()
                    + " | age=" + member.getAge() + " | job=" + member.getPosition());
        }
    }

    private void listRestrooms() {
        System.out.println("SHELL | " + park.getRestrooms().size() + " restrooms");
        for (Restroom restroom : park.getRestrooms()) {
            System.out.println("  " + restroom.getId() + " | " + restroom.getLocation()
                    + " | status=" + restroom.getStatus()
                    + " | last=" + restroom.getLastInspectionResult());
        }
    }

    private void viewVenue() {
        String id = readLine("venue id: ");
        Venue venue = park.findVenue(id);
        if (venue == null) {
            return;
        }
        System.out.println("SHELL | " + venue.getType() + " " + venue.getName()
                + " | operator=" + (venue.getOperator() == null
                        ? "none" : venue.getOperator().getId())
                + " | batch=" + venue.getGuestsPerCycle()
                + " | cycles=" + venue.getCyclesRun());
        venue.displayWaitingLine();
        venue.displayHistory();
    }

    private void viewAudit() {
        List<String> entries = park.getEventLog().getEntries();
        System.out.println("SHELL | audit entries: " + entries.size());
        int start = Math.max(0, entries.size() - 20);
        for (int i = start; i < entries.size(); i++) {
            System.out.println("  " + entries.get(i));
        }
    }

    private void addVenue() {
        try {
            String type = readLine("type (coaster/performance): ");
            String id = readLine("venue id: ");
            String name = readLine("venue name: ");
            int batch = readInt("visitors per cycle: ", 1);
            Venue venue;
            if ("performance".equalsIgnoreCase(type)) {
                venue = new Performance(id, name, batch);
            } else if ("coaster".equalsIgnoreCase(type)) {
                venue = new Coaster(id, name, batch);
            } else {
                System.out.println("SHELL | type must be coaster or performance");
                return;
            }
            System.out.println("SHELL | added: " + park.addVenue(venue));
        } catch (IllegalArgumentException e) {
            System.out.println("SHELL | " + e.getMessage());
        }
    }

    private void removeVenue() {
        String id = readLine("venue id: ");
        System.out.println("SHELL | removed: " + park.removeVenue(id));
    }

    private void addGuest() {
        try {
            String id = readLine("guest id (digits): ");
            String name = readLine("guest name: ");
            int age = readInt("age: ", 0);
            String ticket = readLine("ticket (blank for Day Pass): ");
            Guest guest = ticket == null || ticket.isEmpty()
                    ? new Guest(id, name, age)
                    : new Guest(id, name, age, ticket);
            System.out.println("SHELL | added: " + park.addGuest(guest));
        } catch (IllegalArgumentException e) {
            System.out.println("SHELL | " + e.getMessage());
        }
    }

    private void removeGuest() {
        String id = readLine("guest id: ");
        System.out.println("SHELL | removed: " + park.removeGuest(id));
    }

    private void addStaff() {
        try {
            String id = readLine("staff id (digits): ");
            String name = readLine("staff name: ");
            int age = readInt("age: ", 0);
            String job = readLine("job (blank for Attendant): ");
            Employee member = job == null || job.isEmpty()
                    ? new Employee(id, name, age)
                    : new Employee(id, name, age, job);
            System.out.println("SHELL | added: " + park.addEmployee(member));
        } catch (IllegalArgumentException e) {
            System.out.println("SHELL | " + e.getMessage());
        }
    }

    private void removeStaff() {
        String id = readLine("staff id: ");
        System.out.println("SHELL | removed: " + park.removeEmployee(id));
    }

    private void assign() {
        String venueId = readLine("venue id: ");
        String staffId = readLine("staff id: ");
        System.out.println("SHELL | assigned: "
                + park.assignOperator(venueId, staffId));
    }

    private void queue() {
        String venueId = readLine("venue id: ");
        String guestId = readLine("guest id: ");
        System.out.println("SHELL | queued: "
                + park.queueGuest(venueId, guestId));
    }

    private void runCycle() {
        String venueId = readLine("venue id: ");
        System.out.println("SHELL | served: " + park.runCycle(venueId));
    }

    private void inspect() {
        try {
            String targetId = readLine("target id: ");
            String staffId = readLine("inspector id: ");
            String result = readLine("result: ");
            Venue venue = park.getVenue(targetId);
            if (venue instanceof Coaster) {
                System.out.println("SHELL | inspected: "
                        + park.inspectCoaster(targetId, staffId, result));
                return;
            }
            for (Restroom restroom : park.getRestrooms()) {
                if (restroom.getId().equals(targetId)) {
                    System.out.println("SHELL | inspected: "
                            + park.inspectRestroom(targetId, staffId, result));
                    return;
                }
            }
            System.out.println("SHELL | no inspectable target with id " + targetId);
        } catch (IllegalArgumentException e) {
            System.out.println("SHELL | " + e.getMessage());
        }
    }

    private void addRestroom() {
        try {
            String id = readLine("restroom id: ");
            String location = readLine("location: ");
            System.out.println("SHELL | added: "
                    + park.addRestroom(new Restroom(id, location)));
        } catch (IllegalArgumentException e) {
            System.out.println("SHELL | " + e.getMessage());
        }
    }

    private void removeRestroom() {
        String id = readLine("restroom id: ");
        System.out.println("SHELL | removed: " + park.removeRestroom(id));
    }

    private void report() {
        park.reportSeatCounts();
        int cycles = 0;
        for (Venue venue : park.getVenues()) {
            cycles += venue.getCyclesRun();
        }
        System.out.println("SHELL | venues=" + park.getVenues().size()
                + " guests=" + park.getGuests().size()
                + " staff=" + park.getEmployee().size()
                + " restrooms=" + park.getRestrooms().size());
        System.out.println("SHELL | seats=" + park.totalSeatsServed()
                + " distinct=" + park.countDistinctGuests()
                + " cycles=" + cycles
                + " counter=" + park.getTotalGuestsServed());
    }

    private void save() {
        System.out.println("SHELL | saved: "
                + park.saveTo(ParkRegistry.DEFAULT_DATA_FILE));
    }

    private void load() {
        File file = new File(ParkRegistry.DEFAULT_DATA_FILE);
        if (!file.isFile()) {
            System.out.println("SHELL | no snapshot at " + ParkRegistry.DEFAULT_DATA_FILE);
            return;
        }
        ParkRegistry loaded = ParkRegistry.loadFrom(ParkRegistry.DEFAULT_DATA_FILE);
        if (loaded != null) {
            this.park = loaded;
            System.out.println("SHELL | loaded");
        }
    }

    private void quit() {
        String answer = readLine("save before exit? (y/n): ");
        if (answer != null && "y".equalsIgnoreCase(answer)) {
            save();
        }
        running = false;
    }

    private String readLine(String prompt) {
        System.out.print(prompt);
        try {
            String line = input.readLine();
            return line == null ? null : line.trim();
        } catch (IOException e) {
            System.out.println("SHELL | input error: " + e.getMessage());
            return null;
        }
    }

    private int readInt(String prompt, int fallback) {
        String line = readLine(prompt);
        if (line == null || line.isEmpty()) {
            return fallback;
        }
        try {
            return Integer.parseInt(line);
        } catch (NumberFormatException e) {
            System.out.println("SHELL | not a number: " + line + "; using " + fallback);
            return fallback;
        }
    }

    /**
     * Convenience entry point.
     *
     * @param park the park to manage
     */
    public static void run(ParkRegistry park) {
        new ConsoleShell(park, new BufferedReader(new InputStreamReader(System.in))).run();
    }
}
