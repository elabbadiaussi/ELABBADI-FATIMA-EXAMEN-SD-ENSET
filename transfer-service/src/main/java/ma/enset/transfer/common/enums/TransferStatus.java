package ma.enset.transfer.common.enums;

import java.util.Set;

/**
 * Etats d'un virement et transitions autorisees :
 * PENDING -> EXECUTED | REJECTED | CANCELED
 * EXECUTED, REJECTED et CANCELED sont des etats finaux.
 */
public enum TransferStatus {
    PENDING, EXECUTED, REJECTED, CANCELED;

    public boolean canTransitionTo(TransferStatus target) {
        return switch (this) {
            case PENDING -> Set.of(EXECUTED, REJECTED, CANCELED).contains(target);
            case EXECUTED, REJECTED, CANCELED -> false;
        };
    }
}
