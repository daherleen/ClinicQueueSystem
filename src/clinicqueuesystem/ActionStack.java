package clinicqueuesystem;

/**
 * Stack ADT for the history of appointment actions (LIFO).
 * State S = <a1, ..., an> from bottom to top, 0 <= n <= capacity.
 * A failed operation leaves the stack unchanged (S' = S).
 */
public interface ActionStack {

    /** pre: action != null and n < capacity   post: S' = S ++ <action> */
    void push(AppointmentAction action);

    /** pre: n > 0   post: result = an and S' = <a1, ..., an-1> */
    AppointmentAction pop();

    /** pre: n > 0   post: result = an and S' = S */
    AppointmentAction peek();

    boolean isEmpty();   // post: result = (n == 0), S' = S

    boolean isFull();    // post: result = (n == capacity), S' = S

    int size();          // post: result = n, S' = S
}
