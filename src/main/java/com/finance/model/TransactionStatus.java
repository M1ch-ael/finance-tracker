package com.finance.model;

import java.util.Set;

public enum TransactionStatus {
    PLANNED, COMPLETED, CANCELLED;

    public Set<TransactionStatus> allowedTransitions() {
        return switch (this) {
            case PLANNED -> Set.of(COMPLETED, CANCELLED);
            case COMPLETED -> Set.of(CANCELLED);
            case CANCELLED -> Set.of();
        };
    }

    public boolean canTransitionTo(TransactionStatus target) {
        return allowedTransitions().contains(target);
    }
}