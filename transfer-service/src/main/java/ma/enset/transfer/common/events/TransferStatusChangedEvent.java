package ma.enset.transfer.common.events;

import ma.enset.transfer.common.enums.TransferStatus;

public record TransferStatusChangedEvent(
        String id,
        TransferStatus oldStatus,
        TransferStatus newStatus,
        String reason) {
}
