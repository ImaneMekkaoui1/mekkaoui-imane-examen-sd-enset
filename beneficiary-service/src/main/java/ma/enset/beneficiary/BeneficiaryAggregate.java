package ma.enset.beneficiary;

import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;

import static ma.enset.common.DomainRules.*;
import static org.axonframework.modelling.command.AggregateLifecycle.apply;

@Aggregate
public class BeneficiaryAggregate {
    @AggregateIdentifier
    private String id;

    protected BeneficiaryAggregate() {}

    @CommandHandler
    public BeneficiaryAggregate(CreateBeneficiaryCommand command) {
        require(present(command.id()), 400, "Identifiant obligatoire.");
        require(present(command.firstName()) && command.firstName().length() <= 100, 400, "Prénom obligatoire, 100 caractères maximum.");
        require(present(command.lastName()) && command.lastName().length() <= 100, 400, "Nom obligatoire, 100 caractères maximum.");
        require(command.personType() != null, 400, "Type de personne obligatoire.");
        require(simulateRibValidation(command.rib()), 422, "Le RIB doit contenir exactement 24 chiffres.");
        apply(new BeneficiaryCreatedEvent(command.id(), command.firstName().strip(), command.lastName().strip(),
                command.rib(), command.personType()));
    }

    @EventSourcingHandler
    public void on(BeneficiaryCreatedEvent event) {
        id = event.id();
    }

    private boolean simulateRibValidation(String rib) {
        return isRib(rib);
    }
}
