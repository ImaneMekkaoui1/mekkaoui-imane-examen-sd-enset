package ma.enset.transfer;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.stereotype.Service;

import static org.axonframework.messaging.responsetypes.ResponseTypes.*;

@Service
class TransferReadService {
    private final QueryGateway gateway;

    TransferReadService(QueryGateway gateway) {
        this.gateway = gateway;
    }

    CompletableFuture<List<TransferView>> all() {
        return gateway.query(new GetAllTransfersQuery(), instanceOf(TransferList.class)).thenApply(TransferList::items);
    }

    CompletableFuture<Optional<TransferView>> byId(String id) {
        return gateway.query(new GetTransferByIdQuery(id), optionalInstanceOf(TransferView.class));
    }

    CompletableFuture<List<TransferView>> byBeneficiary(String beneficiaryId) {
        return gateway.query(new GetTransfersByBeneficiaryQuery(beneficiaryId), instanceOf(TransferList.class)).thenApply(TransferList::items);
    }

    CompletableFuture<List<TransferView>> byStatus(TransferStatus status) {
        return gateway.query(new GetTransfersByStatusQuery(status), instanceOf(TransferList.class)).thenApply(TransferList::items);
    }
}
