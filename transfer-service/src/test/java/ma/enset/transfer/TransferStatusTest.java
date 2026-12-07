package ma.enset.transfer;

import ma.enset.transfer.common.enums.TransferStatus;
import org.junit.jupiter.api.Test;

import static ma.enset.transfer.common.enums.TransferStatus.*;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TransferStatusTest {

    @Test
    void transitionsAutorisees() {
        assertTrue(PENDING.canTransitionTo(EXECUTED));
        assertTrue(PENDING.canTransitionTo(REJECTED));
        assertTrue(PENDING.canTransitionTo(CANCELED));
    }

    @Test
    void etatsFinaux_aucuneTransition() {
        for (TransferStatus finalState : new TransferStatus[]{EXECUTED, REJECTED, CANCELED}) {
            for (TransferStatus target : TransferStatus.values()) {
                assertFalse(finalState.canTransitionTo(target), finalState + " -> " + target);
            }
        }
        assertFalse(PENDING.canTransitionTo(PENDING));
    }
}
