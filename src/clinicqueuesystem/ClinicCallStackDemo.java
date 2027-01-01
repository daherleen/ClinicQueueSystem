package clinicqueuesystem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.PriorityQueue;

/**
 * Small clinic program used with the NetBeans debugger to show the call stack.
 * Chain shown in the report: main -> addPatient -> checkPatientExists
 * and main -> bookAppointment -> searchPatient.
 */
public class ClinicCallStackDemo {

    static class Patient implements Comparable<Patient> {
        int patientId;
        String name;
        int priority;          // 1 = urgent, 2 = normal
        long arrivalOrder;

        Patient(int patientId, String name, int priority, long arrivalOrder) {
            this.patientId = patientId;
            this.name = name;
            this.priority = priority;
            this.arrivalOrder = arrivalOrder;
        }

        @Override
        public int compareTo(Patient other) {
            if (priority != other.priority) return Integer.compare(priority, other.priority);
            return Long.compare(arrivalOrder, other.arrivalOrder);
        }
    }

    static HashMap<Integer, Patient> patientRecords = new HashMap<>();
    static ArrayList<String> appointments = new ArrayList<>();
    static PriorityQueue<Patient> waitingQueue = new PriorityQueue<>();
    static long arrivalCounter = 0;
    static Patient currentPatient = null;

    static boolean checkPatientExists(int patientId) {
        boolean exists = patientRecords.containsKey(patientId);   // breakpoint 1
        return exists;
    }

    static void addPatient(int patientId, String name, int priority) {
        if (checkPatientExists(patientId)) {
            System.out.println("Patient " + patientId + " already exists");
            return;
        }
        Patient newPatient = new Patient(patientId, name, priority, ++arrivalCounter);
        patientRecords.put(patientId, newPatient);
        waitingQueue.add(newPatient);
        System.out.println("Added patient " + patientId + " (priority " + priority + ")");
    }

    static Patient searchPatient(int patientId) {
        Patient result = patientRecords.get(patientId);            // breakpoint 2
        return result;
    }

    static void bookAppointment(int patientId, String date, String time) {
        Patient patient = searchPatient(patientId);
        if (patient == null) {
            System.out.println("Cannot book: patient " + patientId + " not found");
            return;
        }
        String appointment = patientId + " " + date + " " + time;
        appointments.add(appointment);
        System.out.println("Booked appointment: " + appointment);
    }

    static void processNextPatient() {
        if (waitingQueue.isEmpty()) {
            System.out.println("No patients waiting");
            return;
        }
        currentPatient = waitingQueue.peek();
        System.out.println("Now with doctor: " + currentPatient.patientId);
    }

    static void completeExamination() {
        if (currentPatient != null) {
            waitingQueue.remove(currentPatient);
            System.out.println("Examination completed: " + currentPatient.patientId);
            currentPatient = null;
        }
    }

    public static void main(String[] args) {
        addPatient(101, "Ahmad", 2);
        addPatient(102, "Sara", 1);
        bookAppointment(101, "2027-01-10", "09:00");
        processNextPatient();
        completeExamination();
        System.out.println("Patients still waiting: " + waitingQueue.size());
    }
}
