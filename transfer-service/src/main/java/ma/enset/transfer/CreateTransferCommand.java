package ma.enset.transfer;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

public record CreateTransferCommand(@TargetAggregateIdentifier String id, String beneficiaryId, String sourceAccountRib,
                       BigDecimal amount, String description, LocalDate date, TransferType transferType) {}
