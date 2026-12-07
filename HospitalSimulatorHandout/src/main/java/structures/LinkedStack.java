package structures;

import java.util.ArrayList;
import java.util.List;

public class LinkedStack<T> {
    private class Node {
        private T data;
        private Node next;

        private Node(T data) {
            this.data = data;
        }
    }

    private Node top;
    private int size;

    public void push(T item) {
        if (item == null) {
            throw new IllegalArgumentException();
        }
        else {
            Node newNode = new Node(item);
            newNode.next = top;
            top = newNode;
            size++;
        }
    }

    public T pop() {
        if (isEmpty()) {
            return null;
        }
        else {
            Node oldTop = top;
            top = top.next;
            size--;
            return oldTop.data;
        }
    }

    public T peek() {
        if (isEmpty()) return null;
        return top.data;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public int size() {
        return size;
    }

    public List<T> toList() {
        List<T> items = new ArrayList<T>();
        Node current = top;
        while (current != null) {
            items.add(current.data);
            current = current.next;
        }
        return items;
    }

    @Override
    public String toString() {
        StringBuilder result = new StringBuilder();
        result.append("[");
        Node current = top;
        while (current != null) {
            result.append(current.data);
            if (current.next != null) {
                result.append(", ");
            }
            current = current.next;
        }
        result.append("]");
        return result.toString();
    }
}
