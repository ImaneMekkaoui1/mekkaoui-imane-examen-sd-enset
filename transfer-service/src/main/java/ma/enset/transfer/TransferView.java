package ma.enset.transfer;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TransferView(String id, String beneficiaryId, String sourceAccountRib,
                       BigDecimal amount, String description, LocalDate date, TransferType transferType, TransferStatus status) {}
