package ma.enset.transfer;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

public record CancelTransferCommand(@TargetAggregateIdentifier String id) {}
