package ma.enset.transfer;

import java.math.BigDecimal;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;

import static ma.enset.common.DomainRules.*;
import static org.axonframework.modelling.command.AggregateLifecycle.apply;

@Aggregate
public class TransferAggregate {
    private static final BigDecimal MINIMUM = new BigDecimal("100.00");
    private static final BigDecimal DEMO_BALANCE = new BigDecimal("10000.00");

    @AggregateIdentifier
    private String id;
    private TransferStatus status;

    protected TransferAggregate() {}

    @CommandHandler
    public TransferAggregate(CreateTransferCommand command, BeneficiaryDirectory beneficiaries) {
        require(present(command.id()), 400, "Identifiant obligatoire.");
        require(present(command.beneficiaryId()), 400, "Bénéficiaire obligatoire.");
        require(isRib(command.sourceAccountRib()), 422, "Le RIB du compte débité doit contenir 24 chiffres.");
        require(command.date() != null, 400, "Date obligatoire.");
        require(command.transferType() != null, 400, "Type de virement obligatoire.");
        require(present(command.description()) && command.description().length() <= 255, 400,
                "Description obligatoire, 255 caractères maximum.");
        require(command.amount() != null && command.amount().compareTo(MINIMUM) > 0, 422,
                "Le montant doit être strictement supérieur à 100 DH.");
        require(command.amount().stripTrailingZeros().scale() <= 2, 422, "Deux décimales au maximum.");
        require(simulateSufficientBalance(command.amount()), 422, "Solde du compte source insuffisant.");
        require(beneficiaries.exists(command.beneficiaryId()), 404, "Bénéficiaire introuvable dans la projection.");
        apply(new TransferCreatedEvent(command.id(), command.beneficiaryId(), command.sourceAccountRib(),
                command.amount().setScale(2), command.description().strip(), command.date(), command.transferType()));
    }

    private boolean simulateSufficientBalance(BigDecimal amount) {
        return amount.compareTo(DEMO_BALANCE) <= 0;
    }

    @CommandHandler
    public void execute(ExecuteTransferCommand command) {
        requirePending();
        apply(new TransferExecutedEvent(id));
    }

    @CommandHandler
    public void reject(RejectTransferCommand command) {
        requirePending();
        apply(new TransferRejectedEvent(id));
    }

    @CommandHandler
    public void cancel(CancelTransferCommand command) {
        requirePending();
        apply(new TransferCanceledEvent(id));
    }

    private void requirePending() {
        require(status == TransferStatus.PENDING, 409, "Transition interdite depuis l’état " + status + ".");
    }

    @EventSourcingHandler
    public void on(TransferCreatedEvent event) {
        id = event.id();
        status = TransferStatus.PENDING;
    }

    @EventSourcingHandler
    public void on(TransferExecutedEvent event) {
        status = TransferStatus.EXECUTED;
    }

    @EventSourcingHandler
    public void on(TransferRejectedEvent event) {
        status = TransferStatus.REJECTED;
    }

    @EventSourcingHandler
    public void on(TransferCanceledEvent event) {
        status = TransferStatus.CANCELED;
    }
}
