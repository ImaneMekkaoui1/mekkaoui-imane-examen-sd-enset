package ma.enset.beneficiary;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import ma.enset.common.ApiErrors;
import org.springframework.context.annotation.Import;

@SpringBootApplication
@Import(ApiErrors.class)
public class BeneficiaryApplication {
    public static void main(String[] args) {
        SpringApplication.run(BeneficiaryApplication.class, args);
    }
}
