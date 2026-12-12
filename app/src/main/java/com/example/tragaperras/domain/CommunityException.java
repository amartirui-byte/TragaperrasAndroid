package com.example.tragaperras.domain;

/** Clasifica los fallos de comunidad para traducirlos en la interfaz. */
public final class CommunityException extends RuntimeException {
    public enum Reason { CONFIGURATION, SIGN_IN, NO_ACCOUNT, CANCELLED, NETWORK, PERMISSION, PROFILE, ALIAS, COINS, LIMIT, PENDING, DATA }
    public final Reason reason;
    /** Crea un error sin incorporar tokens ni información de la cuenta en el mensaje. */
    public CommunityException(Reason reason) { super(reason.name()); this.reason = reason; }
}
