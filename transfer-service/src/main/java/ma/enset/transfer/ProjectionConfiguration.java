package ma.enset.transfer;

import org.axonframework.config.EventProcessingConfigurer;
import org.axonframework.eventhandling.PropagatingErrorHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;

@Configuration
class ProjectionConfiguration {
    @Autowired
    void configure(EventProcessingConfigurer processors) {
        processors.registerListenerInvocationErrorHandler("transfer-projection",
                configuration -> PropagatingErrorHandler.instance());
    }
}
