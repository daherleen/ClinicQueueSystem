package clinicqueuesystem;

/** Linked-list implementation of the same ActionStack ADT. */
public class LinkedActionStack implements ActionStack {

    private static class Node {                // hidden inner structure
        final AppointmentAction action;
        final Node next;
        Node(AppointmentAction action, Node next) { this.action = action; this.next = next; }
    }

    private Node top;                          // most recent action
    private int size;
    private final int capacity;                // same logical capacity as the array version

    public LinkedActionStack(int capacity) {
        if (capacity <= 0) throw new IllegalArgumentException("Capacity must be > 0");
        this.capacity = capacity;
    }

    @Override
    public void push(AppointmentAction action) {
        if (action == null) throw new IllegalArgumentException("Action cannot be null");
        if (isFull()) throw new IllegalStateException("Stack overflow: stack is full");
        top = new Node(action, top);
        size++;
    }

    @Override
    public AppointmentAction pop() {
        if (isEmpty()) throw new IllegalStateException("Stack underflow: stack is empty");
        AppointmentAction action = top.action;
        top = top.next;
        size--;
        return action;
    }

    @Override
    public AppointmentAction peek() {
        if (isEmpty()) throw new IllegalStateException("Stack underflow: stack is empty");
        return top.action;
    }

    @Override public boolean isEmpty() { return size == 0; }
    @Override public boolean isFull()  { return size == capacity; }
    @Override public int size()        { return size; }
}
