package org.example;

import java.util.concurrent.locks.ReentrantLock;

public class GestionVerrou {
    private final ReentrantLock verrou = new ReentrantLock();

    public void verrouiller(String transaction) throws InterruptedException {
        verrou.lockInterruptibly();
        System.out.println(transaction + " obtient le verrou.");
    }

    public void deverrouiller(String transaction) {
        // Afficher avant unlock pour conserver l'ordre des événements dans la trace.
        System.out.println(transaction + " libère le verrou.");
        verrou.unlock();
    }
}
