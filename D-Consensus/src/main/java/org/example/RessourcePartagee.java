package org.example;

public class RessourcePartagee {
    private int valeur;

    public synchronized void incrementer(String nom) {
        valeur++;
        System.out.println(nom + " modifie la ressource. Nouvelle valeur = " + valeur);
    }

    public synchronized int getValeur() {
        return valeur;
    }
}
