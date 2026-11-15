package com.avr.problems.lrucache;

public class DoublyLinkedList<K, V> {
    Node<K, V> head;
    Node<K, V> tail;

    public DoublyLinkedList() {
        this.head = null;
        this.tail = null;
    }

    public void addHead(Node<K, V> node) {
        if(this.head == null && this.tail == null) {
            this.head = node;
            this.tail = node;
            return;
        }
        this.head.prev = node;
        this.head = this.head.prev;
    }

    public void addTail(Node<K, V> node) {
        if(this.head == null && this.tail == null) {
            this.head = node;
            this.tail = node;
            return;
        }
        this.tail.next = node;
        this.tail = this.tail.next;
    }

    public void delete(Node<K, V> node) {
        if(this.head == null && this.tail == null) {
            return;
        }
        if(node.next != null) {
            node.next = node.next.next;
        }
        if(node.prev != null) {
            node.prev = node.prev.prev;
        }
        return;
    }

    public void moveToHead(Node<K, V> node) {
        delete(node);
        addHead(node);
    }
}
