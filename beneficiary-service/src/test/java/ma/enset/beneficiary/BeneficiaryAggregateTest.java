package ma.enset.beneficiary;

import ma.enset.common.BusinessRejection;
import ma.enset.common.PersonType;
import org.axonframework.commandhandling.CommandExecutionException;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class BeneficiaryAggregateTest {
    private static final String RIB = "000000000000000000000011";
    private final AggregateTestFixture<BeneficiaryAggregate> fixture =
            new AggregateTestFixture<>(BeneficiaryAggregate.class);

    @ParameterizedTest
    @EnumSource(PersonType.class)
    void publishesCreatedForBothTypes(PersonType type) {
        fixture.givenNoPriorActivity()
                .when(new CreateBeneficiaryCommand("b1", " Alice ", "Démo", RIB, type))
                .expectSuccessfulHandlerExecution()
                .expectEvents(new BeneficiaryCreatedEvent("b1", "Alice", "Démo", RIB, type));
    }

    @Test
    void rejectsInvalidRib() {
        fixture.givenNoPriorActivity()
                .when(new CreateBeneficiaryCommand("b1", "Alice", "Démo", "123", PersonType.PHYSICAL))
                .expectException(CommandExecutionException.class)
                .expectExceptionDetails(new BusinessRejection(422, "Le RIB doit contenir exactement 24 chiffres."))
                .expectNoEvents();
    }

    @Test
    void rejectsBlankName() {
        fixture.givenNoPriorActivity()
                .when(new CreateBeneficiaryCommand("b1", " ", "Démo", RIB, PersonType.PHYSICAL))
                .expectException(CommandExecutionException.class)
                .expectNoEvents();
    }

    @Test
    void rejectsMissingPersonType() {
        fixture.givenNoPriorActivity()
                .when(new CreateBeneficiaryCommand("b1", "Alice", "Démo", RIB, null))
                .expectException(CommandExecutionException.class)
                .expectNoEvents();
    }
}
