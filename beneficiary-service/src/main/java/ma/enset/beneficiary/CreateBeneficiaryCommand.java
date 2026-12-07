package ma.enset.beneficiary;

import ma.enset.common.PersonType;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

public record CreateBeneficiaryCommand(@TargetAggregateIdentifier String id, String firstName,
                                       String lastName, String rib, PersonType personType) {}
