package ma.enset.transfer.common.events;

import ma.enset.transfer.common.enums.TransferStatus;
import ma.enset.transfer.common.enums.TransferType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransferCreatedEvent(
        String id,
        String beneficiaryId,
        String sourceRib,
        BigDecimal amount,
        String description,
        LocalDateTime date,
        TransferType type,
        TransferStatus status) {
}
