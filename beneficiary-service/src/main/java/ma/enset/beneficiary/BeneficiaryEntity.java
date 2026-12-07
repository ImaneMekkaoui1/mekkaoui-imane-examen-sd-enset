package ma.enset.beneficiary;

import jakarta.persistence.*;
import ma.enset.common.BeneficiaryView;
import ma.enset.common.PersonType;

@Entity
@Table(name = "beneficiaries")
class BeneficiaryEntity {
    @Id
    private String id;
    @Column(nullable = false, length = 100)
    private String firstName;
    @Column(nullable = false, length = 100)
    private String lastName;
    @Column(nullable = false, length = 24)
    private String rib;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PersonType personType;

    protected BeneficiaryEntity() {}

    BeneficiaryEntity(BeneficiaryCreatedEvent event) {
        id = event.id();
        firstName = event.firstName();
        lastName = event.lastName();
        rib = event.rib();
        personType = event.personType();
    }

    BeneficiaryView view() {
        return new BeneficiaryView(id, firstName, lastName, rib, personType);
    }
}
