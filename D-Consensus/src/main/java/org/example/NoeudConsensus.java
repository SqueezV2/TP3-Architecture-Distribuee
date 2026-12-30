package org.example;

import java.util.function.BooleanSupplier;

import static org.example.Message.Type.*;

public class NoeudConsensus {
    private final int id;
    private final BooleanSupplier vote;
    private Integer valeurChoisie;

    public NoeudConsensus(int id, BooleanSupplier vote) {
        this.id = id;
        this.vote = vote;
    }

    public Message proposer(int valeur) {
        System.out.println("Leader " + id + " propose la valeur " + valeur + " et vote pour.");
        return new Message(PROPOSE, valeur, id);
    }

    public Message voter(Message proposition) {
        if (proposition.type() != PROPOSE) {
            throw new IllegalArgumentException("Proposition attendue");
        }
        boolean accepte = vote.getAsBoolean();
        System.out.println("Nœud " + id + (accepte ? " accepte " : " rejette ") + proposition.valeur());
        return new Message(accepte ? ACCEPT : REJECT, proposition.valeur(), id);
    }

    public void appliquer(Message decision) {
        if (decision.type() != DECIDE) {
            throw new IllegalArgumentException("Décision attendue");
        }
        valeurChoisie = decision.valeur();
    }

    public Integer getValeurChoisie() {
        return valeurChoisie;
    }
}
