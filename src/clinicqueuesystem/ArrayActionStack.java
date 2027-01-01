package clinicqueuesystem;

/** Array-based implementation of the ActionStack ADT. */
public class ArrayActionStack implements ActionStack {

    private final AppointmentAction[] items;   // hidden storage
    private int top = -1;                      // index of the most recent action

    public ArrayActionStack(int capacity) {
        if (capacity <= 0) throw new IllegalArgumentException("Capacity must be > 0");
        items = new AppointmentAction[capacity];
    }

    @Override
    public void push(AppointmentAction action) {
        if (action == null) throw new IllegalArgumentException("Action cannot be null");
        if (isFull()) throw new IllegalStateException("Stack overflow: stack is full");
        items[++top] = action;
    }

    @Override
    public AppointmentAction pop() {
        if (isEmpty()) throw new IllegalStateException("Stack underflow: stack is empty");
        AppointmentAction action = items[top];
        items[top--] = null;                   // remove the reference
        return action;
    }

    @Override
    public AppointmentAction peek() {
        if (isEmpty()) throw new IllegalStateException("Stack underflow: stack is empty");
        return items[top];
    }

    @Override public boolean isEmpty() { return top == -1; }
    @Override public boolean isFull()  { return top == items.length - 1; }
    @Override public int size()        { return top + 1; }
}
