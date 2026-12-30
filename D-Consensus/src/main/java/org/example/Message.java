package org.example;

public record Message(Type type, int valeur, int emetteur) {
    public enum Type { PROPOSE, ACCEPT, REJECT, DECIDE }
}
