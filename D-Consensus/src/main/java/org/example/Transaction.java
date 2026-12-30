package org.example;

public record Transaction(String nom, RessourcePartagee ressource, GestionVerrou gestion)
        implements Runnable {
    @Override
    public void run() {
        try {
            // Phase 1 : acquisition de l'unique verrou nécessaire.
            gestion.verrouiller(nom);
            try {
                Thread.sleep(500);
                ressource.incrementer(nom);
            } finally {
                // Phase 2 : libération définitive, même en cas d'interruption.
                gestion.deverrouiller(nom);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println(nom + " interrompue.");
        }
    }
}
