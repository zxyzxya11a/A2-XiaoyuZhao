/**
 * Shared identity and validation for every person the park knows about.
 *
 * <p>A person is immutable on purpose: the id, name and age are checked once
 * in the constructor, so an object that exists can never be put into an
 * invalid state. Employee and visitors both inherit this class, which removes
 * duplicated identity code and gives the rest of the system one rule for
 * deciding whether two person objects refer to the same individual.</p>
 *
 * @author XiaoyuZhao
 */
public abstract class Person {

    /** Youngest age the system accepts. */
    public static final int MIN_AGE = 0;

    /** Oldest age the system accepts. */
    public static final int MAX_AGE = 120;

    /** Longest identifier accepted, so printed output stays readable. */
    private static final int MAX_ID_LENGTH = 10;

    /** Longest name accepted. */
    private static final int MAX_NAME_LENGTH = 60;

    private final String id;
    private final String name;
    private final int age;

    /**
     * Creates a validated person.
     *
     * @param id   digits only, for example {@code "1001"}
     * @param name full name; a comma is rejected because backup files use
     *             commas to separate fields
     * @param age  between {@link #MIN_AGE} and {@link #MAX_AGE}
     * @throws IllegalArgumentException if any argument is invalid
     */
    protected Person(String id, String name, int age) {
        this.id = checkId(id);
        this.name = checkName(name);
        this.age = checkAge(age);
    }

    /**
     * @return the numeric identifier of this person
     */
    public final String getId() {
        return id;
    }

    /**
     * @return the full name of this person
     */
    public final String getName() {
        return name;
    }

    /**
     * @return the age of this person in years
     */
    public final int getAge() {
        return age;
    }

    /**
     * Returns the concrete kind of person, used in logs and printed output.
     *
     * @return {@code "Employee"} or {@code "Guest"}
     */
    public abstract String getPersonType();

    /**
     * Builds the part of {@link #toString()} shared by all people.
     *
     * @return a readable description of the id, name and age
     */
    protected final String commonDetails() {
        return "id=" + id + ", name=" + name + ", age=" + age;
    }

    /**
     * Two people are the same only when they are the same kind of person and
     * their identifiers match. Comparing the runtime class prevents a staff
     * member and a visitor who happen to share a number from being merged.
     *
     * @param other the object to compare with
     * @return {@code true} when both objects describe the same person
     */
    @Override
    public final boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (other == null || getClass() != other.getClass()) {
            return false;
        }
        Person person = (Person) other;
        return id.equals(person.id);
    }

    /**
     * Hash code consistent with {@link #equals(Object)}: the person's kind and
     * identifier. This is what lets a {@code HashSet} recognise a repeated
     * visitor in Part 6.
     *
     * @return a hash code for this person
     */
    @Override
    public final int hashCode() {
        int result = getClass().getName().hashCode();
        result = 31 * result + id.hashCode();
        return result;
    }

    /**
     * @return a short, readable description of this person
     */
    @Override
    public String toString() {
        return getPersonType() + "{" + commonDetails() + "}";
    }

    private static String checkId(String id) {
        if (id == null) {
            throw new IllegalArgumentException("id must not be null");
        }
        String value = id.trim();
        if (value.isEmpty()) {
            throw new IllegalArgumentException("id must not be empty");
        }
        if (value.length() > MAX_ID_LENGTH) {
            throw new IllegalArgumentException("id is too long: " + value);
        }
        for (int i = 0; i < value.length(); i++) {
            if (!Character.isDigit(value.charAt(i))) {
                throw new IllegalArgumentException("id must contain digits only: " + value);
            }
        }
        return value;
    }

    private static String checkName(String name) {
        if (name == null) {
            throw new IllegalArgumentException("name must not be null");
        }
        String value = name.trim();
        if (value.isEmpty()) {
            throw new IllegalArgumentException("name must not be empty");
        }
        if (value.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("name is too long: " + value);
        }
        if (value.indexOf(',') >= 0) {
            throw new IllegalArgumentException("name must not contain a comma: " + value);
        }
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            if (character == '\n' || character == '\r') {
                throw new IllegalArgumentException("name must be a single line: " + value);
            }
        }
        return value;
    }

    private static int checkAge(int age) {
        if (age < MIN_AGE || age > MAX_AGE) {
            throw new IllegalArgumentException(
                    "age must be between " + MIN_AGE + " and " + MAX_AGE + ": " + age);
        }
        return age;
    }
}
