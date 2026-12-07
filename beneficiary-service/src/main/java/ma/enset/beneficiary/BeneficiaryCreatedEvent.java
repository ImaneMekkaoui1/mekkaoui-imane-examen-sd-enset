package ma.enset.beneficiary;

import ma.enset.common.PersonType;

public record BeneficiaryCreatedEvent(String id, String firstName, String lastName,
                                      String rib, PersonType personType) {}
