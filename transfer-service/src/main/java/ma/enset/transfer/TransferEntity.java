package ma.enset.transfer;

import java.math.BigDecimal;
import java.time.LocalDate;
import jakarta.persistence.*;

@Entity
@Table(name = "transfers", indexes = {
        @Index(name = "transfer_beneficiary_idx", columnList = "beneficiaryId"),
        @Index(name = "transfer_status_idx", columnList = "status")
})
class TransferEntity {
    @Id
    private String id;
    @Column(nullable = false)
    private String beneficiaryId;
    @Column(nullable = false, length = 24)
    private String sourceAccountRib;
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;
    @Column(nullable = false)
    private String description;
    @Column(nullable = false)
    private LocalDate date;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransferType transferType;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransferStatus status;

    protected TransferEntity() {}

    TransferEntity(TransferCreatedEvent event) {
        id = event.id();
        beneficiaryId = event.beneficiaryId();
        sourceAccountRib = event.sourceAccountRib();
        amount = event.amount();
        description = event.description();
        date = event.date();
        transferType = event.transferType();
        status = TransferStatus.PENDING;
    }

    void changeStatus(TransferStatus status) {
        this.status = status;
    }

    TransferView view() {
        return new TransferView(id, beneficiaryId, sourceAccountRib, amount, description, date, transferType, status);
    }
}
