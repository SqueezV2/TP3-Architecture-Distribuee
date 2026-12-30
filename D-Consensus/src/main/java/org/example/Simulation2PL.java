package org.example;

public class Simulation2PL {
    public static void main(String[] args) throws InterruptedException {
        System.out.println("Valeur finale = " + simuler());
    }

    static int simuler() throws InterruptedException {
        RessourcePartagee ressource = new RessourcePartagee();
        GestionVerrou gestion = new GestionVerrou();
        Thread t1 = new Thread(new Transaction("T1", ressource, gestion));
        Thread t2 = new Thread(new Transaction("T2", ressource, gestion));
        t1.start();
        t2.start();
        t1.join();
        t2.join();
        return ressource.getValeur();
    }
}
