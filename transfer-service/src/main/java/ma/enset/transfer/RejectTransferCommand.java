package ma.enset.transfer;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

public record RejectTransferCommand(@TargetAggregateIdentifier String id) {}
