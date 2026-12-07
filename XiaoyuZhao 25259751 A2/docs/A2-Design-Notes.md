# PROG2004 Assessment 2 - Design Notes

Student: XiaoyuZhao
Student ID: 25259751
Program: terminal-only Java park console

## 1. Purpose

The program models one day of a theme park: people, attractions, waiting
lines, visit histories, inspections, a park registry, persistence and a
concurrent run. It is a pure Java terminal program with no web page, database
or third-party library.

The start menu is a small dashboard. It shows the Java runtime, the source and
check counts, and a read-only snapshot of the saved park: venues, guests,
staff, restrooms, seats, distinct guests, cycles and file size. `MenuSnapshot`
reads the section file without constructing a park, so opening the menu does
not write a LOAD event or print loader diagnostics.

The program has four modes:

- Start menu: `java -cp out AssignmentTwo` shows the dashboard and options.
- Demo: `java -cp out AssignmentTwo demo` runs the eight parts.
- Console: `java -cp out AssignmentTwo console` opens the numbered management
  menu.
- Report: `java -cp out AssignmentTwo report` prints the saved park.

The no-argument path opens the start menu. Option 1 runs the eight-part
demonstration; `runDemonstration` contains the eight commented part blocks.

## 2. Classes

- `Person` holds an immutable id, name and age. The constructor validates the
  fields, and equality uses the runtime class and id.
- `Guest` adds a ticket type and implements `Comparable<Guest>` by age.
- `Employee` adds a job and performs inspections on `Inspectable` targets.
- `Inspectable` is the shared inspection contract for Coaster and Restroom.
- `Venue` holds the waiting line, visit history, operator, batch size, cycle
  counter and the cycle template.
- `Coaster` supplies the ride rule and the inspectable state.
- `Performance` supplies the show rule, including the empty-house case.
- `Restroom` is an inspectable facility, not a venue.
- `NameTicketOrder` sorts by name and ticket type, never by age.
- `ParkRegistry` stores venues, guests, employees and restrooms. It provides
  CRUD, duplicate-id checks, delete constraints, statistics and concurrency.
- `SectionStore` saves and loads the sectioned text file.
- `EventLog` appends one operation record per line.
- `VenueTask` runs one venue's cycles on a thread pool.
- `ConsoleShell` provides the numbered management menu.
- `AssignmentTwo` is the entry point and the eight-part demonstration.

## 3. Eight parts

- People: immutable `Person`, ticket-specific `Guest`, job-specific `Employee`,
  age ordering, identity by id, overloaded constructors and validation.
- Venues: abstract `Venue`, Coaster and Performance rules, unique ids, staff
  association, `Inspectable`, and closing during an inspection.
- Waiting line: `Queue<Guest>` backed by `LinkedList`, FIFO, duplicate guard and
  empty-line handling.
- History: `List<Guest>` backed by `ArrayList`, duplicates allowed, lookup by
  identity, age order and name plus ticket order.
- Operation: batch size, cycle counter, three Coaster refusal reasons, empty
  Performance and queue-to-history movement.
- Registry: `HashMap` lookup, duplicate rejection, seats, distinct guests and
  delete constraints.
- Persistence: sectioned text store, tolerant loading, missing and damaged file
  handling, and resource-safe streams.
- Concurrency: fixed thread pool, `Callable`, `invokeAll` and a synchronized
  park total checked three ways.

## 4. Sectioned store

The saved file is divided into sections rather than tagging every line. A
sample is shown below:

    [A2 PARK DATA]
    [STAFF]
    7001|Mina Park|34|Coaster Operator
    [GUESTS]
    5001|Aiden Cole|12|Day Pass
    [VENUES]
    C101|COASTER|Iron Serpent|3|2|7001
    [RESTROOMS]
    W301|East Plaza
    [QUEUE:C101]
    5001
    [HISTORY:C101]
    5001

`[QUEUE:id]` and `[HISTORY:id]` switch the parser to one venue's guest ids.
The loader follows section headers, validates field counts and numbers, skips a
bad line with its line number, and keeps the rest. A missing file, directory
path or unreadable file returns an empty registry.

A single snapshot file is used because the venues, guests, staff and queue or
history references must be restored together. One file per venue would store
the same guest repeatedly and make a consistent cross-venue restore harder.

## 5. Numbered management menu

The management menu reads one option number per prompt. Options 1 to 4 list
venues, guests, staff and restrooms. Option 5 views one venue's queue and
history, and option 6 shows the audit trail. Options 7 and 8 add or remove a
venue. Options 9 and 10 add or remove a guest. Options 11 and 12 add or remove a
staff member. Option 13 assigns an operator. Option 14 queues a guest. Option 15
runs one cycle. Option 16 inspects a coaster or restroom. Options 17 and 18 add
or remove a restroom. Option 19 prints statistics. Options 20 and 21 save and
load the park. Option 22 runs the eight-part demonstration. Option 0 exits and
asks whether to save.

Fields are prompted after the option, so names with spaces do not need a
quoting parser. Invalid arguments and failed operations are reported and the
menu continues.

## 6. Collections and rules

- `LinkedList` as `Queue<Guest>` gives FIFO order and O(1) front removal.
- `ArrayList<Guest>` keeps history, duplicates and service order.
- `HashMap<String, Venue>` gives O(1) lookup; a separate list keeps report order.
- `HashSet<Guest>` counts distinct guests by class and id.
- `Comparator` orders by name and ticket type, independent of age.
- `synchronized` methods guard the shared park counter.
- `invokeAll` waits for every venue task before the final report.

## 7. Testing

The demonstration contains 39 checks and prints `[OK]` or `[XX]`. It covers
identity, ordering, duplicate and invalid values; inspection closing and
reopening; FIFO queue and empty queue; history duplicates and both sorted
displays; batch sizes, cycle counts and empty Performance; duplicate venue,
lookup, seats, distinct and delete constraints; sectioned save and restore,
bad line, missing file and directory path; four cycles per venue and three-way
counter verification.

## 8. Boundaries

- Single-day simulation; no dates, bookings or payments.
- Inspection state is transient and is not written to the snapshot.
- The event log appends without rotation.
- The park counter is cumulative; removing a venue with history does not
  subtract old visits from the counter.
- The menu is text-based, not a graphical interface.
