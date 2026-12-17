package uk.co.bbr.services.people.dao;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import uk.co.bbr.services.bands.dao.BandDao;
import uk.co.bbr.services.framework.AbstractDao;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Getter
@Entity
@NoArgsConstructor
@Table(name="person_relationship")
public class PersonRelationshipDao extends AbstractDao {

    @ManyToOne(fetch=FetchType.EAGER, optional=false)
    @JoinColumn(name="left_person_id")
    @Setter
    private PersonDao leftPerson;

    @Column(name="left_person_name")
    @Setter
    private String leftPersonName;

    @ManyToOne(fetch=FetchType.EAGER, optional=false)
    @JoinColumn(name="relationship_id")
    @Setter
    private PersonRelationshipTypeDao relationship;

    @ManyToOne(fetch=FetchType.EAGER, optional=false)
    @JoinColumn(name="right_person_id")
    @Setter
    private PersonDao rightPerson;

    @Column(name="right_person_name")
    @Setter
    private String rightPersonName;

    public String relationshipName(PersonDao person) {
        if (this.leftPerson.getId().equals(person.getId())) {
            return this.relationship.getName();
        } else {
            return this.relationship.getReverseName();
        }
    }

    public String reverseRelationshipName(PersonDao person) {
        if (this.leftPerson.getId().equals(person.getId())) {
            return this.relationship.getReverseName();
        } else {
            return this.relationship.getName();
        }
    }

    public PersonDao otherPerson(PersonDao person) {
        if (this.leftPerson.getId().equals(person.getId())) {
            return this.rightPerson;
        } else {
            return this.leftPerson;
        }
    }

    public String otherPersonName(PersonDao person) {
        if (this.leftPerson.getId().equals(person.getId())) {
            return this.rightPersonName;
        } else {
            return this.leftPersonName;
        }
    }

    public String getCategory(PersonDao person) {
        if (this.leftPerson.getId().equals(person.getId())) {
            return this.relationship.getCategory();
        } else {
            // Person is on the right side, flip the category
            String category = this.relationship.getCategory();
            return switch (category) {
                case "above" -> "below";
                case "below" -> "above";
                default -> category;
            };
        }
    }

    public void setLeftPersonName(String value) {
        if (value != null) {
            value = value.strip();
        }
        this.leftPersonName = value;
    }

    public void setRightPersonName(String value) {
        if (value != null) {
            value = value.strip();
        }
        this.rightPersonName = value;
    }

}
