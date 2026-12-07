package ma.enset.transfer;

import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;

@Component
@ProcessingGroup("transfer-projection")
class TransferProjection {
    private final TransferRepository repository;

    TransferProjection(TransferRepository repository) {
        this.repository = repository;
    }

    @EventHandler
    public void on(TransferCreatedEvent event) {
        if (!repository.existsById(event.id())) {
            repository.save(new TransferEntity(event));
        }
    }

    @EventHandler
    public void on(TransferExecutedEvent event) {
        update(event.id(), TransferStatus.EXECUTED);
    }

    @EventHandler
    public void on(TransferRejectedEvent event) {
        update(event.id(), TransferStatus.REJECTED);
    }

    @EventHandler
    public void on(TransferCanceledEvent event) {
        update(event.id(), TransferStatus.CANCELED);
    }

    private void update(String id, TransferStatus status) {
        TransferEntity entity = repository.findById(id).orElseThrow();
        entity.changeStatus(status);
        repository.save(entity);
    }
}
