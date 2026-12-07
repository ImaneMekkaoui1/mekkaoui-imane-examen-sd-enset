package ma.enset.beneficiary;

import org.axonframework.config.EventProcessingConfigurer;
import org.axonframework.eventhandling.PropagatingErrorHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;

@Configuration
class ProjectionConfiguration {
    @Autowired
    void configure(EventProcessingConfigurer processors) {
        processors.registerListenerInvocationErrorHandler("beneficiary-projection",
                configuration -> PropagatingErrorHandler.instance());
    }
}
