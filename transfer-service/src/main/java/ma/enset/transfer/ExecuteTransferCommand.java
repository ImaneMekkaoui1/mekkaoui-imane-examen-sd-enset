package ma.enset.transfer;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

public record ExecuteTransferCommand(@TargetAggregateIdentifier String id) {}
