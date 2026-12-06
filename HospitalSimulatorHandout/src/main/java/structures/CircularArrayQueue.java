// Educational alternative queue; the live waiting room uses linked FIFO queues.

package structures;

public class CircularArrayQueue<T> {
    private T[] data;
    private int front;
    private int rear;
    private int size;

    @SuppressWarnings("unchecked")
    public CircularArrayQueue(int capacity) {
        data = (T[]) new Object[capacity];
        front = 0;
        rear = -1;
        size = 0;
    }

    public void enqueue(T item) {
        if (size == data.length) {
            throw new IllegalStateException("Full");
        }
        rear = (rear + 1) % data.length;
        data[rear] = item;
        size++;
    }

    public T dequeue() {
        if (isEmpty()) return null;
        T item = data[front];
        data[front] = null;
        front = (front + 1) % data.length;
        size--;
        return item;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public int size() {
        return size;
    }
}

// A circular array has fixed capacity and reuses slots; a linked queue grows dynamically.