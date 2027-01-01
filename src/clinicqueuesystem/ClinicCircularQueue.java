package clinicqueuesystem;

/**
 * Circular-array FIFO queue for regular (non-urgent) patients
 * waiting at the General Internal Medicine Clinic.
 */
public class ClinicCircularQueue {

    private final String[] patients;   // stores patient IDs
    private int front;                 // index of the first patient
    private int rear;                  // index of the last patient
    private int size;                  // number of waiting patients

    public ClinicCircularQueue(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be greater than 0");
        }
        patients = new String[capacity];
        front = 0;
        rear = -1;
        size = 0;
    }

    // Add a patient to the rear of the queue
    public void enqueue(String patientId) {
        if (patientId == null || patientId.isBlank()) {
            throw new IllegalArgumentException("Patient ID cannot be empty");
        }
        if (isFull()) {
            throw new IllegalStateException("Queue is full: " + patientId + " cannot be added");
        }
        rear = (rear + 1) % patients.length;
        patients[rear] = patientId;
        size++;
    }

    // Remove and return the patient at the front of the queue
    public String dequeue() {
        if (isEmpty()) {
            throw new IllegalStateException("Queue is empty: no patient to call");
        }
        String patientId = patients[front];
        patients[front] = null;
        front = (front + 1) % patients.length;
        size--;
        return patientId;
    }

    // Return the first patient without removing them
    public String front() {
        if (isEmpty()) {
            throw new IllegalStateException("Queue is empty");
        }
        return patients[front];
    }

    // Return the last patient without removing them
    public String rear() {
        if (isEmpty()) {
            throw new IllegalStateException("Queue is empty");
        }
        return patients[rear];
    }

    public boolean isEmpty() { return size == 0; }

    public boolean isFull()  { return size == patients.length; }

    public int size()        { return size; }

    // Show the physical array together with the front and rear indexes
    public String state() {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < patients.length; i++) {
            sb.append(patients[i] == null ? "  -  " : patients[i]);
            if (i < patients.length - 1) sb.append(", ");
        }
        return sb.append("]  front=").append(front)
                 .append(" rear=").append(rear)
                 .append(" size=").append(size).toString();
    }

    public static void main(String[] args) {
        ClinicCircularQueue queue = new ClinicCircularQueue(5);

        queue.enqueue("P101");
        queue.enqueue("P102");
        queue.enqueue("P103");
        System.out.println("After 3 arrivals : " + queue.state());

        System.out.println("Called to doctor : " + queue.front());
        System.out.println("Examination completed : " + queue.dequeue());
        queue.enqueue("P104");
        queue.enqueue("P105");
        System.out.println("After P104, P105 : " + queue.state());

        System.out.println("Called to doctor : " + queue.front());
        System.out.println("Examination completed : " + queue.dequeue());
        queue.enqueue("P106");                       // rear wraps to index 0
        System.out.println("After P106       : " + queue.state());

        queue.enqueue("P107");
        System.out.println("After P107       : " + queue.state());
        System.out.println("Front patient    : " + queue.front()
                         + " | Rear patient: " + queue.rear());

        try {
            queue.enqueue("P108");                   // queue is full
        } catch (IllegalStateException e) {
            System.out.println("Error            : " + e.getMessage());
        }

        System.out.println("Called to doctor : " + queue.front());
        System.out.println("Examination completed : " + queue.dequeue());
        System.out.println("Final state      : " + queue.state());
    }
}
