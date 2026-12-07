package ma.enset.transfer;

import ma.enset.common.BusinessRejection;
import org.axonframework.commandhandling.CommandBus;
import org.axonframework.commandhandling.CommandExecutionException;
import org.axonframework.config.EventProcessingConfigurer;
import org.axonframework.eventhandling.PropagatingErrorHandler;
import org.axonframework.modelling.command.AggregateNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;

@Configuration
class TransferAxonConfiguration {
    @Autowired
    void configureCommandErrors(CommandBus commands) {
        commands.registerHandlerInterceptor((unitOfWork, chain) -> {
            try {
                return chain.proceed();
            } catch (AggregateNotFoundException error) {
                String message = "Virement introuvable.";
                throw new CommandExecutionException(message, error, new BusinessRejection(404, message));
            }
        });
    }

    @Autowired
    void configure(EventProcessingConfigurer processors) {
        processors.registerListenerInvocationErrorHandler("transfer-projection",
                configuration -> PropagatingErrorHandler.instance());
    }
}
