package com.avr.problems.lrucache;

import java.util.Map;

public class LRUCache<K,V> {
    Map<K, Node<K,V>> map;
    DoublyLinkedList<K,V> dll;
    int capacity = 0;
    LRUCache(int capacity) {
        this.capacity = capacity;
    }

    public synchronized V get(K key) {
        if(!map.containsKey(key)) {
            return null;
        }
        Node<K, V> node = map.get(key);
        dll.moveToHead(node);
        return node.value;
    }

    public synchronized void put(K key, V value) {
        if(!map.isEmpty() && !map.containsKey(key) && map.size() == capacity) {
            var node = dll.tail;
            dll.delete(node);
            map.remove(node);
            Node<K, V> newNode = new Node<>(key, value);
            map.put(key, newNode);
        }
        if(!map.isEmpty() && map.containsKey(key)) {
            var node = map.get(key);
            node.value = value;
            dll.moveToHead(node);
        }
    }
}
