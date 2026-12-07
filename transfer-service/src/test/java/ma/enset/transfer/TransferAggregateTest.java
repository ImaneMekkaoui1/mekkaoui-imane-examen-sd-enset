package ma.enset.transfer;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.stream.Stream;
import org.axonframework.commandhandling.CommandExecutionException;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.*;

class TransferAggregateTest {
    private static final String ID = "t1";
    private static final String RIB = "000000000000000000000022";
    private static final LocalDate DATE = LocalDate.of(2026, 12, 7);
    private final AggregateTestFixture<TransferAggregate> fixture = new AggregateTestFixture<>(TransferAggregate.class);

    @BeforeEach
    void registerBeneficiaryLookup() {
        BeneficiaryDirectory directory = mock(BeneficiaryDirectory.class);
        when(directory.exists("b1")).thenReturn(true);
        fixture.registerInjectableResource(directory);
    }

    @ParameterizedTest
    @EnumSource(TransferType.class)
    void publishesCreationForBothTypes(TransferType type) {
        fixture.givenNoPriorActivity()
                .when(create("100.01", "b1", type))
                .expectSuccessfulHandlerExecution()
                .expectEvents(created(type));
    }

    @ParameterizedTest
    @ValueSource(strings = {"100.00", "99.99", "10000.01", "100.001"})
    void rejectsInvalidAmount(String amount) {
        fixture.givenNoPriorActivity().when(create(amount, "b1", TransferType.NORMAL))
                .expectException(CommandExecutionException.class).expectNoEvents();
    }

    @Test
    void rejectsUnknownBeneficiary() {
        fixture.givenNoPriorActivity().when(create("150", "unknown", TransferType.NORMAL))
                .expectException(CommandExecutionException.class).expectNoEvents();
    }

    @ParameterizedTest
    @MethodSource("transitions")
    void replaysCreationAsPendingThenAllowsTerminalTransition(Object command, Object event) {
        fixture.given(created(TransferType.NORMAL)).when(command)
                .expectSuccessfulHandlerExecution().expectEvents(event);
    }

    @ParameterizedTest
    @MethodSource("terminalTransitions")
    void reconstructsTerminalStateAndRejectsLaterCommands(Object priorEvent, Object command) {
        fixture.given(created(TransferType.NORMAL), priorEvent).when(command)
                .expectException(CommandExecutionException.class).expectNoEvents();
    }

    static Stream<Arguments> transitions() {
        return Stream.of(
                Arguments.of(new ExecuteTransferCommand(ID), new TransferExecutedEvent(ID)),
                Arguments.of(new RejectTransferCommand(ID), new TransferRejectedEvent(ID)),
                Arguments.of(new CancelTransferCommand(ID), new TransferCanceledEvent(ID)));
    }

    static Stream<Arguments> terminalTransitions() {
        return Stream.of(new TransferExecutedEvent(ID), new TransferRejectedEvent(ID), new TransferCanceledEvent(ID))
                .flatMap(event -> Stream.of(new ExecuteTransferCommand(ID), new RejectTransferCommand(ID),
                        new CancelTransferCommand(ID)).map(command -> Arguments.of(event, command)));
    }

    private CreateTransferCommand create(String amount, String beneficiary, TransferType type) {
        return new CreateTransferCommand(ID, beneficiary, RIB, new BigDecimal(amount), "Essai", DATE, type);
    }

    private TransferCreatedEvent created(TransferType type) {
        return new TransferCreatedEvent(ID, "b1", RIB, new BigDecimal("100.01"), "Essai", DATE, type);
    }
}
