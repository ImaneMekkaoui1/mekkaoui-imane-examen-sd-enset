package ma.enset.transfer;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import ma.enset.common.BeneficiaryView;
import ma.enset.common.BusinessRejection;
import ma.enset.common.GetBeneficiaryByIdQuery;
import org.axonframework.commandhandling.CommandExecutionException;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.stereotype.Component;

import static org.axonframework.messaging.responsetypes.ResponseTypes.optionalInstanceOf;

@Component
class BeneficiaryDirectory {
    private final QueryGateway queries;

    BeneficiaryDirectory(QueryGateway queries) {
        this.queries = queries;
    }

    boolean exists(String id) {
        try {
            return queries.query(new GetBeneficiaryByIdQuery(id), optionalInstanceOf(BeneficiaryView.class))
                    .get(5, TimeUnit.SECONDS).isPresent();
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw unavailable(error);
        } catch (ExecutionException | TimeoutException error) {
            throw unavailable(error);
        }
    }

    private CommandExecutionException unavailable(Exception error) {
        String message = "Le service des bénéficiaires est indisponible. Réessayez.";
        return new CommandExecutionException(message, error, new BusinessRejection(503, message));
    }
}
