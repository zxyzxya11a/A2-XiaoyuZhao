import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads and writes the park as a sectioned text file.
 *
 * <p>The file is divided into named sections. Staff, guests, venues and
 * restrooms appear once, and each venue has its own queue and history section.
 * The loader follows the section headers, so the file is still human-editable
 * while the parser remains strict about field counts and numbers.</p>
 *
 * <p>A missing file, a directory path, a bad line or an unknown reference is
 * reported and skipped; one damaged section cannot lose the rest of the
 * park.</p>
 *
 * @author XiaoyuZhao
 */
public final class SectionStore {

    /** First line of every snapshot. */
    public static final String HEADER = "[A2 PARK DATA]";

    private static final String STAFF = "[STAFF]";
    private static final String GUESTS = "[GUESTS]";
    private static final String VENUES = "[VENUES]";
    private static final String RESTROOMS = "[RESTROOMS]";
    private static final String QUEUE_PREFIX = "[QUEUE:";
    private static final String HISTORY_PREFIX = "[HISTORY:";

    private SectionStore() {
        // Utility class: no instances.
    }

    /**
     * Writes the park to a sectioned text file.
     *
     * @param park     the park to save
     * @param fileName the destination file
     * @return {@code true} if the file was written completely
     */
    public static boolean save(ParkRegistry park, String fileName) {
        if (park == null) {
            System.out.println("SAVE  | cannot save a null park");
            return false;
        }
        if (fileName == null || fileName.trim().isEmpty()) {
            System.out.println("SAVE  | file name must not be blank");
            return false;
        }

        File file = new File(fileName.trim());
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            System.out.println("SAVE  | could not create directory " + parent.getPath());
            return false;
        }

        try (PrintWriter writer = new PrintWriter(
                new BufferedWriter(new FileWriter(file)))) {
            writer.println(HEADER);

            Map<String, Employee> staffById = new HashMap<>();
            Map<String, Guest> guestById = new HashMap<>();
            for (Employee member : park.getEmployee()) {
                staffById.put(member.getId(), member);
            }
            for (Guest guest : park.getGuests()) {
                guestById.put(guest.getId(), guest);
            }
            for (Venue venue : park.getVenues()) {
                if (venue.getOperator() != null) {
                    staffById.put(venue.getOperator().getId(), venue.getOperator());
                }
                for (Guest guest : venue.getWaitingLineSnapshot()) {
                    guestById.put(guest.getId(), guest);
                }
                for (Guest guest : venue.getHistorySnapshot()) {
                    guestById.put(guest.getId(), guest);
                }
            }

            writer.println(STAFF);
            List<String> staffIds = new ArrayList<>(staffById.keySet());
            Collections.sort(staffIds);
            for (String id : staffIds) {
                Employee member = staffById.get(id);
                writer.println(member.getId() + "|" + clean(member.getName()) + "|"
                        + member.getAge() + "|" + clean(member.getPosition()));
            }

            writer.println(GUESTS);
            List<String> guestIds = new ArrayList<>(guestById.keySet());
            Collections.sort(guestIds);
            for (String id : guestIds) {
                Guest guest = guestById.get(id);
                writer.println(guest.getId() + "|" + clean(guest.getName()) + "|"
                        + guest.getAge() + "|" + clean(guest.getTicketType()));
            }

            writer.println(VENUES);
            for (Venue venue : park.getVenues()) {
                writer.println(venue.getId() + "|" + venue.getType().toUpperCase() + "|"
                        + clean(venue.getName()) + "|" + venue.getGuestsPerCycle() + "|"
                        + venue.getCyclesRun() + "|"
                        + (venue.getOperator() == null ? "" : venue.getOperator().getId()));
            }

            writer.println(RESTROOMS);
            List<Restroom> restrooms = new ArrayList<>(park.getRestrooms());
            Collections.sort(restrooms, new Comparator<Restroom>() {
                @Override
                public int compare(Restroom first, Restroom second) {
                    return first.getId().compareTo(second.getId());
                }
            });
            for (Restroom restroom : restrooms) {
                writer.println(restroom.getId() + "|" + clean(restroom.getLocation()));
            }

            for (Venue venue : park.getVenues()) {
                writer.println("[QUEUE:" + venue.getId() + "]");
                for (Guest guest : venue.getWaitingLineSnapshot()) {
                    writer.println(guest.getId());
                }
                writer.println("[HISTORY:" + venue.getId() + "]");
                for (Guest guest : venue.getHistorySnapshot()) {
                    writer.println(guest.getId());
                }
            }

            writer.flush();
            if (writer.checkError()) {
                System.out.println("SAVE  | the file could not be written completely: "
                        + file.getPath());
                return false;
            }
        } catch (IOException e) {
            System.out.println("SAVE  | could not write " + file.getPath() + ": "
                    + e.getMessage());
            return false;
        }

        System.out.println("SAVE  | park written to " + file.getPath()
                + " (" + park.getVenues().size() + " venues)");
        return true;
    }

    /**
     * Loads a park from a sectioned file.
     *
     * @param fileName the file to read
     * @return a usable park, never {@code null}
     */
    public static ParkRegistry load(String fileName) {
        ParkRegistry empty = new ParkRegistry();
        if (fileName == null || fileName.trim().isEmpty()) {
            System.out.println("LOAD  | file name must not be blank");
            return empty;
        }

        File file = new File(fileName.trim());
        if (!file.exists()) {
            System.out.println("LOAD  | no snapshot at " + file.getPath()
                    + "; starting with an empty park");
            return empty;
        }
        if (!file.isFile()) {
            System.out.println("LOAD  | " + file.getPath() + " is not a file");
            return empty;
        }

        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                lines.add(line);
            }
        } catch (FileNotFoundException e) {
            System.out.println("LOAD  | could not open " + file.getPath() + ": "
                    + e.getMessage());
            return empty;
        } catch (IOException e) {
            System.out.println("LOAD  | could not read " + file.getPath() + ": "
                    + e.getMessage());
            return empty;
        }

        int skipped = 0;
        int warnings = 0;
        ParkRegistry park = new ParkRegistry();
        Map<String, Employee> staffById = new HashMap<>();
        Map<String, Guest> guestById = new HashMap<>();
        Map<String, Venue> venueById = new HashMap<>();
        Map<String, Restroom> restroomById = new HashMap<>();

        String section = "";
        Venue queueTarget = null;
        Venue historyTarget = null;

        for (int i = 0; i < lines.size(); i++) {
            String raw = lines.get(i);
            String line = raw.trim();
            int lineNumber = i + 1;
            if (line.isEmpty() || line.startsWith("#") || HEADER.equals(line)) {
                continue;
            }

            if (line.startsWith("[") && line.endsWith("]")) {
                section = line;
                queueTarget = null;
                historyTarget = null;
                if (line.startsWith(QUEUE_PREFIX)) {
                    String id = line.substring(QUEUE_PREFIX.length(),
                            line.length() - 1).trim();
                    queueTarget = venueById.get(id);
                    if (queueTarget == null) {
                        warnings++;
                        warn(lineNumber, "queue refers to unknown venue " + id);
                    }
                } else if (line.startsWith(HISTORY_PREFIX)) {
                    String id = line.substring(HISTORY_PREFIX.length(),
                            line.length() - 1).trim();
                    historyTarget = venueById.get(id);
                    if (historyTarget == null) {
                        warnings++;
                        warn(lineNumber, "history refers to unknown venue " + id);
                    }
                } else if (!STAFF.equals(line) && !GUESTS.equals(line)
                        && !VENUES.equals(line) && !RESTROOMS.equals(line)) {
                    skipped++;
                    warn(lineNumber, "unknown section '" + line + "'");
                }
                continue;
            }

            try {
                if (STAFF.equals(section)) {
                    String[] parts = split(line, lineNumber, 4);
                    Employee member = new Employee(parts[0], parts[1],
                            parseInt(parts[2], "age"), parts[3]);
                    if (staffById.containsKey(member.getId())) {
                        warnings++;
                        note(lineNumber, "duplicate staff id " + member.getId()
                                + "; first one kept");
                    } else {
                        staffById.put(member.getId(), member);
                        park.restoreEmployee(member);
                    }
                } else if (GUESTS.equals(section)) {
                    String[] parts = split(line, lineNumber, 4);
                    Guest guest = new Guest(parts[0], parts[1],
                            parseInt(parts[2], "age"), parts[3]);
                    if (guestById.containsKey(guest.getId())) {
                        warnings++;
                        note(lineNumber, "duplicate guest id " + guest.getId()
                                + "; first one kept");
                    } else {
                        guestById.put(guest.getId(), guest);
                        park.restoreGuest(guest);
                    }
                } else if (VENUES.equals(section)) {
                    String[] parts = split(line, lineNumber, 6);
                    String kind = parts[1].trim().toUpperCase();
                    Venue venue;
                    if ("COASTER".equals(kind)) {
                        venue = new Coaster(parts[0], parts[2],
                                parseInt(parts[3], "visitors per cycle"));
                    } else if ("PERFORMANCE".equals(kind)) {
                        venue = new Performance(parts[0], parts[2],
                                parseInt(parts[3], "visitors per cycle"));
                    } else {
                        throw new IllegalArgumentException("unknown venue kind '" + kind + "'");
                    }
                    venue.restoreCycles(parseInt(parts[4], "cycle count"));
                    if (!parts[5].trim().isEmpty()) {
                        Employee operator = staffById.get(parts[5].trim());
                        if (operator == null) {
                            warnings++;
                            note(lineNumber, "operator " + parts[5]
                                    + " not found; venue kept without one");
                        } else {
                            venue.restoreOperator(operator);
                        }
                    }
                    if (venueById.containsKey(venue.getId())) {
                        throw new IllegalArgumentException("duplicate venue id " + venue.getId());
                    }
                    venueById.put(venue.getId(), venue);
                    park.restoreVenue(venue);
                } else if (RESTROOMS.equals(section)) {
                    String[] parts = split(line, lineNumber, 2);
                    Restroom restroom = new Restroom(parts[0], parts[1]);
                    if (restroomById.containsKey(restroom.getId())) {
                        warnings++;
                        note(lineNumber, "duplicate restroom id " + restroom.getId()
                                + "; first one kept");
                    } else {
                        restroomById.put(restroom.getId(), restroom);
                        park.restoreRestroom(restroom);
                    }
                } else if (queueTarget != null) {
                    Guest guest = guestById.get(line);
                    if (guest == null) {
                        warnings++;
                        note(lineNumber, "guest " + line + " not found in the queue");
                    } else {
                        queueTarget.restoreGuestToLine(guest);
                    }
                } else if (historyTarget != null) {
                    Guest guest = guestById.get(line);
                    if (guest == null) {
                        warnings++;
                        note(lineNumber, "guest " + line + " not found in the history");
                    } else {
                        historyTarget.restoreVisit(guest);
                    }
                } else {
                    skipped++;
                    warn(lineNumber, "record outside a known section");
                }
            } catch (RuntimeException e) {
                skipped++;
                warn(lineNumber, e.getMessage());
            }
        }

        System.out.println("LOAD  | restored " + park.getVenues().size() + " venues, "
                + staffById.size() + " staff and " + guestById.size() + " guests from "
                + file.getName());
        if (skipped > 0 || warnings > 0) {
            System.out.println("LOAD  | skipped " + skipped + " line(s), " + warnings
                    + " warning(s)");
        }
        park.getEventLog().record("LOAD", "park", "-", file.getName());
        park.restoreTotalGuestsServed();
        return park;
    }

    private static String[] split(String line, int lineNumber, int expected) {
        String[] parts = line.split("\\|", -1);
        if (parts.length != expected) {
            throw new IllegalArgumentException("expected " + expected
                    + " fields, found " + parts.length + " on line " + lineNumber);
        }
        for (int i = 0; i < parts.length; i++) {
            parts[i] = parts[i].trim();
        }
        return parts;
    }

    private static int parseInt(String value, String field) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(field + " is not a number: " + value);
        }
    }

    private static String clean(String value) {
        return value == null ? "" : value.replace('|', '/').replace('\n', ' ')
                .replace('\r', ' ');
    }

    private static void warn(int line, String message) {
        System.out.println("LOAD  | line " + line + " skipped: " + message);
    }

    private static void note(int line, String message) {
        System.out.println("LOAD  | line " + line + ": " + message);
    }
}
