package ma.enset.transfer.common.commands;

import ma.enset.transfer.common.enums.TransferType;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CreateTransferCommand(
        @TargetAggregateIdentifier String id,
        String beneficiaryId,
        String sourceRib,
        BigDecimal amount,
        String description,
        LocalDateTime date,
        TransferType type) {
}
