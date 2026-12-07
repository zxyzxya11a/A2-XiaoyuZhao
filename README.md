# PROG2004 Assessment 2 - Park Console

Student: XiaoyuZhao
Student ID: 25259751

This is a pure Java terminal program for the theme park attraction and visitor
management assessment. It has a numbered start menu, a numbered management
menu, a sectioned text store and an append-only event log. There is no web
page, no HTML, no database and no third-party library.

## Requirements covered

- Pure Java program; all output is terminal text.
- `AssignmentTwo` contains the `main` method, the start menu and the eight-part
  demonstration in `runDemonstration`.
- Staff and guests, FIFO waiting line, visit history, Coaster and Performance
  rules, the inspection contract, the park registry, persistence and
  concurrency are all implemented.
- All Java comments are in English.
- The demonstration contains 39 checks.

## Compile and run

JDK 8 or newer is sufficient. The project was compiled with JDK 26.

    javac -encoding UTF-8 -d out src\*.java
    java -cp out AssignmentTwo

With no arguments the program opens a numbered start menu with a read-only
snapshot of the saved park:

    +==============================================================================+
      A2 THEME PARK CONSOLE                                       XiaoyuZhao
      25259751  -  Java terminal  -  sectioned store  -  no database
    +==============================================================================+
      RUNTIME
      Java 26.0.2.1  -  15 source files  -  8 assessment parts  -  39 checks
      --------------------------------------------------------------------------
      SAVED PARK SNAPSHOT
      Venues 3     Guests 8     Staff 3     Restrooms 1
      Seats  9     Distinct 7   Cycles 5
      Data   data/park.txt  (689 bytes)
      --------------------------------------------------------------------------
      [1] Run the eight-part assessment demonstration       39 checks
      [2] Open the management menu                          22 actions
      [3] Print the saved park report                       read-only
      [0] Exit
    +==============================================================================+

Option 1 runs the assessment demonstration. Option 2 is the operational
program: the management menu can add, remove, queue, run, inspect, save, load
and report. The program is not only a text demonstration.

Direct modes are also available:

    java -cp out AssignmentTwo demo
    java -cp out AssignmentTwo console
    java -cp out AssignmentTwo report

## Management menu

The management menu is a numbered list. Each option prompts for the fields it
needs, so names with spaces do not require a quoting parser.

1. List venues.
2. List guests.
3. List staff.
4. List restrooms.
5. View one venue's queue and history.
6. View the audit trail.
7. Add a coaster or performance.
8. Remove a venue.
9. Add a guest.
10. Remove a guest.
11. Add a staff member.
12. Remove a staff member.
13. Assign an operator.
14. Queue a guest.
15. Run one cycle.
16. Inspect a coaster or restroom.
17. Add a restroom.
18. Remove a restroom.
19. Print statistics.
20. Save the park.
21. Load the park.
22. Run the eight-part demonstration.
0. Exit, with a save prompt.

Example session:

    choice> 7
    type (coaster/performance): coaster
    venue id: C900
    venue name: Test Coaster
    visitors per cycle: 2
    choice> 9
    guest id (digits): 9001
    guest name: Test Guest
    age: 20
    ticket (blank for Day Pass):
    choice> 11
    staff id (digits): 9002
    staff name: Test Staff
    age: 30
    job (blank for Attendant): Operator
    choice> 13
    venue id: C900
    staff id: 9002
    choice> 14
    venue id: C900
    guest id: 9001
    choice> 15
    venue id: C900

## Sectioned backup format

The saved park is a single text file divided into named sections:

    [A2 PARK DATA]
    [STAFF]
    7001|Mina Park|34|Coaster Operator
    [GUESTS]
    5001|Aiden Cole|12|Day Pass
    [VENUES]
    C101|COASTER|Iron Serpent|3|2|7001
    P201|PERFORMANCE|Moonlight Circus|40|2|7002
    [RESTROOMS]
    W301|East Plaza
    [QUEUE:C101]
    5001
    [HISTORY:C101]
    5001

The loader follows section headers, validates field counts and numbers, skips a
bad line with its line number, and keeps the rest. A missing file, directory
path or unreadable file returns an empty registry. A single file is used
because venues, guests, staff and queue or history references must be restored
together.

## Class responsibilities

- `AssignmentTwo`: entry point, start menu, eight-part demonstration, console
  and report modes.
- `Person`: immutable id, name and age with constructor validation.
- `Guest`: person plus ticket type; ordered by age.
- `Employee`: person plus job; performs inspections.
- `Inspectable`: inspection contract shared by Coaster and Restroom.
- `Venue`: shared queue, history, operator, batch size and cycle template.
- `Coaster`: ride rule and inspectable state.
- `Performance`: show rule; runs to an empty house.
- `Restroom`: inspectable facility, not a venue.
- `NameTicketOrder`: name then ticket ordering, without age.
- `ParkRegistry`: HashMap lookup, CRUD, constraints, totals and concurrency.
- `SectionStore`: sectioned text save and load.
- `EventLog`: append-only operation log.
- `VenueTask`: thread-pool task.
- `ConsoleShell`: numbered management menu.

## Collections and design

- `LinkedList` as `Queue<Guest>` gives FIFO order and O(1) front removal.
- `ArrayList<Guest>` keeps history, duplicates and service order.
- `HashMap<String, Venue>` gives O(1) lookup; a separate list keeps report order.
- `HashSet<Guest>` counts distinct guests by class and id.
- `Comparator` orders by name and ticket type, never age.
- `SectionStore` uses `try-with-resources` and a bad-line policy.
- `ParkRegistry` uses synchronized methods for the shared total and a fixed
  thread pool with `invokeAll` for the concurrent run.

## Testing

The demonstration prints `[OK]` or `[XX]` for each check and ends with:

    DEMO RESULT: 39 passed, 0 failed

It covers identity and validation, inspection closing and reopening, FIFO
queue, history duplicates and ordering, Coaster refusals, empty Performance,
registry lookup and delete constraints, sectioned save and restore,
missing and damaged files, and three-way concurrency verification.

## Documentation

- Design notes: docs/A2-Design-Notes.md
- AI declaration: docs/AI-Declaration.md

## Academic integrity

If any part is submitted as a student's own work, the unit's GenAI Level 2
rules apply: the submitted code and comments must be the student's own, and the
video must be created by the student. Read the AI declaration before submitting
anything.
