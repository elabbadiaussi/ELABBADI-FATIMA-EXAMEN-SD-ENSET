package ma.enset.transfer.common.commands;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

public record CancelTransferCommand(@TargetAggregateIdentifier String id) {
}
