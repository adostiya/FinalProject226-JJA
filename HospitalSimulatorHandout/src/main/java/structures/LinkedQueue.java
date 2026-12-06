package structures;

import java.util.ArrayList;
import java.util.List;

public class LinkedQueue<T> {
    private class Node {
        private T data;
        private Node next;

        private Node(T data) {
            this.data = data;
        }
    }

    private Node front;
    private Node rear;
    private int size;

    public LinkedQueue() {
        this.front = null;
        this.rear = null;
        this.size = 0;
    }

    public void enqueue(T item) {
        if (item == null) {
            throw new IllegalArgumentException();
        }
        Node newNode = new Node(item);
        if (isEmpty()) {
            front = newNode;
            rear = newNode;
            size++;
        }
        else {
            rear.next = newNode;
            rear = newNode;
            size++;
        }
    }

    public T dequeue() {
        if (isEmpty()) {
            return null;
        }
        else {
            if (front == rear){
                Node oldFront = front;
                size--;
                front = null;
                rear = null;
                return oldFront.data;
            }
            else {
                Node oldFront = front;
                front = front.next;
                size--;
                return oldFront.data;
            }
        }
    }

    public T peekFront() {
        if (isEmpty()) return null;
        return front.data;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public int size() {
        return size;
    }

    @Override
    public String toString() {
        StringBuilder result = new StringBuilder();
        result.append("[");
        appendNodesRecursively(front, result);
        result.append("]");
        return result.toString();
    }

    private void appendNodesRecursively(Node current, StringBuilder result) {
        if (current == null) {
            return;
        }

        result.append(current.data);

        if (current.next != null) {
            result.append(", ");
        }

        appendNodesRecursively(current.next, result);
    }

    public List<T> toList() {
        List<T> items = new ArrayList<T>();
        Node current = front;
        while (current != null) {
            items.add(current.data);
            current = current.next;
        }
        return items;
    }

    // Add a recursive method that counts the nodes in a queue and 
    // compare its result with size(); test empty and multi-node queues
    public int recursiveSize() {
        return countRecursively(front);
    }

    private int countRecursively(Node current) {
        if (current == null) {
            return 0;
        }
        return 1 + countRecursively(current.next);
    }
}
