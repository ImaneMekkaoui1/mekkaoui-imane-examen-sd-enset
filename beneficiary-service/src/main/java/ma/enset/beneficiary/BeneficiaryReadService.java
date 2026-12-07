package ma.enset.beneficiary;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import ma.enset.common.BeneficiaryView;
import ma.enset.common.GetBeneficiaryByIdQuery;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.stereotype.Service;

import static org.axonframework.messaging.responsetypes.ResponseTypes.*;

@Service
class BeneficiaryReadService {
    private final QueryGateway gateway;

    BeneficiaryReadService(QueryGateway gateway) {
        this.gateway = gateway;
    }

    CompletableFuture<List<BeneficiaryView>> all() {
        return gateway.query(new GetAllBeneficiariesQuery(), instanceOf(BeneficiaryList.class)).thenApply(BeneficiaryList::items);
    }

    CompletableFuture<Optional<BeneficiaryView>> byId(String id) {
        return gateway.query(new GetBeneficiaryByIdQuery(id), optionalInstanceOf(BeneficiaryView.class));
    }
}
