package ma.enset.beneficiary;

import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;

@Component
@ProcessingGroup("beneficiary-projection")
class BeneficiaryProjection {
    private final BeneficiaryRepository repository;

    BeneficiaryProjection(BeneficiaryRepository repository) {
        this.repository = repository;
    }

    @EventHandler
    public void on(BeneficiaryCreatedEvent event) {
        repository.save(new BeneficiaryEntity(event));
    }
}
