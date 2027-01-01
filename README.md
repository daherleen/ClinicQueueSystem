# Clinic Appointment and Patient Queue System

BTEC Unit 19 (Data Structures & Algorithms) — General Internal Medicine Clinic, Al-Hussein Hospital (KHMC).
Java 25 · Java Swing · NetBeans. All patient data used in the project is fictional.

**Submission version — in memory only.** As the assignment brief requires, all records are kept in memory while the
program runs. There is no database, no JDBC driver and no settings file. Closing the program clears all data; this is
intended.

## How to run
1. Open the folder `ClinicQueueSystem` in Apache NetBeans 27 (File → Open Project). The project is set to
   **JDK 25** (source and target level 25 in the project properties), so JDK 25 is required.
2. Run the project (F6). The main class is `clinicqueuesystem.ClinicQueueSystem`, which opens the GUI.
3. To run a test file: right-click it in `clinicqueuesystem.testing` (or `StackTests` in the root package) → Run File.

No other software is needed.

## What it does
- **Patient queue**: a custom indexed binary min-heap (`ds/PatientPriorityQueue`) with a `HashMap` index.
  Urgent = priority 1, regular = 2; FIFO by arrival order within the same priority. The patient being examined stays
  in the heap during the consultation and is then removed by Patient ID.
- **Appointments** (Activity 2): book, reschedule, cancel and no-show, each recorded in an undo stack of capacity 10
  (`ArrayActionStack`, LIFO).
- **Visits**: Waiting → In consultation → Completed, or Left (the patient leaves before being called).
- **Seven screens**: Dashboard, Patient Management, Appointments, Patient Queue, Consultation,
  Action History & Undo, Algorithm Visualizer (live heap tree, HashMap index, internal array, operation trace).

## Clinic days and hours
| Rule | Time |
|---|---|
| Working days | Saturday to Thursday |
| Weekly holiday | Friday (no appointments, no patients in the queue) |
| Patients can join the queue | 08:00 AM until just before 03:00 PM (08:00–14:59) |
| Last appointment that can be booked | 02:30 PM |
| Official end of the work day | 03:00 PM |
| Gap between appointments | 15 minutes |

- Appointments can only be booked (or rescheduled) at 08:00, 08:15 … 14:30, on Saturday to Thursday.
- The day the booking is *made* does not matter: on a Friday the reception can still book a future working day.
- A date or time that has already passed is refused for a new booking or a reschedule.
- Two booked appointments cannot share a time slot.
- Patients can join the queue from 08:00 until before 15:00, and not on Fridays.
- After 15:00, patients who are already waiting are still called and examined; nobody is removed automatically.

## End Work Day (Patient Queue screen)
The button is disabled before 15:00, on a Friday (there is no work day to end), while any patient is waiting, and
while a consultation is running. If patients of an earlier day are still being served, that earlier day can be ended
once they have finished, whatever today's date is.
Booked patients who did not come are not in the queue, so they do not block it. The end-of-day summary keeps
each case in one group only:

| Group | Meaning |
|---|---|
| Completed | The patient finished the consultation. |
| Left | The patient came and left before being called (even if the appointment is still Booked). |
| No-show | An appointment of the day recorded as No-show. |
| Unattended appointments | Appointments of the day whose patient did not come and that are not yet marked No-show. |

## Identifiers and numbering
| Item | Rule |
|---|---|
| Patient ID | Typed at registration (P101 …); unique and fixed. An ID that appears in earlier visits is not given to a new patient. |
| Appointment ID | Internal, given by the system: A01, A02 … A99, A100 … Kept when the appointment is rescheduled; never reused, even after Undo. |
| Visit ID | Given by the system to every visit: V01, V02 … V100 … |
| Daily appointment number | 1, 2, 3 … in time order among that date's appointments; updated after booking, rescheduling or cancelling. |
| Visits (count) | Number of visits recorded for each patient (Patient Management). |
| Arrival order | 1, 2, 3 … starting again for each work day. |
| Service order | Decided by priority, then arrival order. |

IDs are stored as `int`; the letter and the leading zero are added only when they are shown (`Ids` class), the same
way on every screen, message, the undo history and the search box (A07, a7 and 7 all find A07). Identifiers are not restricted to two display
digits: after A99 comes A100. Patient, appointment and visit numbers are never reset while the program is running.

## Start and end of the work day
- A new work day starts by itself on the first working day after the last one (for example the Saturday after the
  Friday holiday), as soon as no patient of the earlier day is left: arrival order starts again from 1 and
  *Today's visits* shows only that day's visits. Appointments booked earlier for that date are shown as usual.
- If patients of an earlier day are still waiting or being examined, new patients cannot join. When the last of them
  has been seen or has left, the new work day starts on its own with the next patient who joins (arrival order 1).
  Ending the earlier day with End Work Day is allowed then, but not required.
- Records of earlier days stay available until the program closes.

## Appointments and visits
- When a patient joins the queue, the visit is linked to that patient's earliest booked appointment of the day.
- The link remembers the date and time the appointment had at arrival. If the patient leaves (Left) and the appointment
  is later rescheduled, the new time is a new occurrence: a No-show can be recorded for it if the patient does not come.
- A No-show cannot be recorded for an appointment the patient actually came to.
- While the patient is waiting or in consultation for an appointment, it cannot be rescheduled, cancelled or changed
  by Undo. Completing the consultation marks the linked appointment as Completed.

## Undo states
- *Top · next to undo*: Undo reverses the latest change (LIFO).
- *Locked for now*: the appointment's visit is in progress; Undo is available again when the patient is seen or leaves.
- *Can't be undone*: the change can never be reversed (for example the appointment was completed, or undoing a
  reschedule/cancellation would book a time that has already passed). Undo offers to remove that top action;
  LIFO order and the capacity of 10 are kept.

## Project layout
| Package | Role |
|---|---|
| `ds` | Priority queue ADT (heap + index), queue entries, operation trace |
| `clinicqueuesystem` (root) | Activity 1–2 classes: appointment book, action stack, undo service, sorting demos |
| `service` | Business rules (`ClinicSystem`), clinic hours, visits, validation |
| `ui` | Swing screens |
| `testing` | `QueueTests`, `SystemTests`, `PerformanceBenchmark`, `TestClock`, `SimulatedClock`, `GuiTimeTest` |

## Tests
| File | Cases |
|---|---|
| `testing/QueueTests` | TC01–TC32 (priority queue and Activity 3 service; TC33 is a GUI functional test of the seven screens) |
| `testing/SystemTests` | TC34–TC102 (visits, No-show, undo states, clinic hours, Friday holiday, reception hours, daily numbering, start and end of the work day, end-of-day summary, visit count, ID format, null patient) |
| `StackTests` | Activity 2 stack and undo tests |
| `testing/PerformanceBenchmark` | Algorithm timing; uses the heap directly, independent of the GUI and the clinic rules |

`SystemTests` uses `TestClock`, a clock the tests set and move forward, so the time rules give the same results on any day.

The full output of the last run on the laptop (JDK 25, 1 January 2027) is kept in `test-results/`: QueueTests 32/32, SystemTests 69/69, StackTests 29/29 (130/130), plus the PerformanceBenchmark output. Running each file again from NetBeans reproduces it.

### Evidence screenshots (testing only)
`ui/EvidenceShots` is the tool used to capture the Activity 3 screenshots. It opens the real screens on a `TestClock`,
runs the fictional six-patient scenario (Saturday 2 – Monday 4 January 2027) and saves each screen as a PNG into the
folder given as its first argument (Run File with an argument, e.g. `evidence`). It is never used when the program is run normally.

### Trying the GUI at other times (testing only)
Run File on `testing/GuiTimeTest`. It opens the normal program on a `SimulatedClock` together with a small
"Simulated time" window: buttons for 07:59, 08:00, 14:30, 14:59, 15:00, 15:20, +15 min, the next day at 08:00 and the next
Friday, or any date and time typed as `yyyy-MM-dd HH:mm`. The laptop clock is not changed. Running the project
normally (F6) always uses the real clock.
