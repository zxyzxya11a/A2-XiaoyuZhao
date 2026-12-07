import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

/**
 * Append-only audit log for park operations.
 *
 * <p>This is the closest thing to a database transaction log in the project.
 * It gives the system a durable record of who changed what, without a database
 * or an external library. Each entry is one line:
 * {@code timestamp|action|entity|id|details}. A comma is not used as the
 * separator because names and ticket types may contain spaces, but a pipe is
 * cleaned out of the fields before writing.</p>
 *
 * <p>The log is deliberately best-effort: if the file cannot be written the
 * park must keep working, so the failure is reported once and later records are
 * ignored.</p>
 *
 * @author XiaoyuZhao
 */
public final class EventLog {

    private final String fileName;
    private boolean available;

    /**
     * Creates an audit trail that writes to the supplied file. Missing parent
     * directories are created when the first record is written.
     *
     * @param fileName the file to append to
     * @throws IllegalArgumentException if the file name is blank
     */
    public EventLog(String fileName) {
        if (fileName == null || fileName.trim().isEmpty()) {
            throw new IllegalArgumentException("audit file name must not be blank");
        }
        this.fileName = fileName.trim();
        this.available = true;
    }

    /**
     * Appends one operation to the log.
     *
     * @param action  the operation, for example {@code "ADD_VISITOR"}
     * @param entity  the kind of record, for example {@code "visitor"}
     * @param id      the record identifier, or {@code "-"}
     * @param details a short human-readable description
     */
    public void record(String action, String entity, String id, String details) {
        if (!available) {
            return;
        }
        File file = new File(fileName);
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            disable("cannot create audit directory " + parent.getPath());
            return;
        }
        try (PrintWriter writer = new PrintWriter(
                new BufferedWriter(new FileWriter(file, true)))) {
            writer.println(System.currentTimeMillis() + "|" + clean(action) + "|"
                    + clean(entity) + "|" + clean(id) + "|" + clean(details));
        } catch (IOException e) {
            disable("cannot write " + file.getPath() + ": " + e.getMessage());
        }
    }

    /**
     * Reads every recorded entry, oldest first. A missing file simply means
     * that nothing has been recorded yet.
     *
     * @return the entries, one per line
     */
    public List<String> getEntries() {
        List<String> entries = new ArrayList<>();
        File file = new File(fileName);
        if (!file.exists() || !file.isFile()) {
            return entries;
        }
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.trim().isEmpty()) {
                    entries.add(line);
                }
            }
        } catch (IOException e) {
            System.out.println("AUDIT | cannot read " + file.getPath() + ": " + e.getMessage());
        }
        return entries;
    }

    /**
     * @return the file this trail writes to
     */
    public String getFileName() {
        return fileName;
    }

    /**
     * @return {@code true} while the trail can still write
     */
    public boolean isAvailable() {
        return available;
    }

    private void disable(String message) {
        available = false;
        System.out.println("AUDIT | " + message + "; further audit records are disabled");
    }

    private static String clean(String value) {
        if (value == null) {
            return "-";
        }
        return value.replace('|', '/').replace('\n', ' ').replace('\r', ' ').trim();
    }
}
