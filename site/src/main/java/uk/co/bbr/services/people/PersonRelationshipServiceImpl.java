package uk.co.bbr.services.people;

import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import uk.co.bbr.services.framework.ValidationException;
import uk.co.bbr.services.framework.mixins.SlugTools;
import uk.co.bbr.services.people.dao.PersonDao;
import uk.co.bbr.services.people.dao.PersonRelationshipDao;
import uk.co.bbr.services.people.dao.PersonRelationshipTypeDao;
import uk.co.bbr.services.people.repo.PersonRelationshipRepository;
import uk.co.bbr.services.people.repo.PersonRelationshipTypeRepository;
import uk.co.bbr.services.security.SecurityService;
import uk.co.bbr.web.security.annotations.IsBbrMember;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PersonRelationshipServiceImpl implements PersonRelationshipService, SlugTools {

    private final SecurityService securityService;

    private final PersonRelationshipRepository personRelationshipRepository;
    private final PersonRelationshipTypeRepository personRelationshipTypeRepository;

    @Override
    @IsBbrMember
    public PersonRelationshipDao createRelationship(PersonRelationshipDao relationship) {
        if (relationship.getId() != null) {
            throw new ValidationException("ID must not be supplied to create");
        }

        relationship.setCreated(LocalDateTime.now());
        relationship.setCreatedBy(this.securityService.getCurrentUsername());
        relationship.setUpdated(LocalDateTime.now());
        relationship.setUpdatedBy(this.securityService.getCurrentUsername());

        return this.saveRelationship(relationship);
    }

    @Override
    public PersonRelationshipDao createRelationship(PersonDao leftPerson, PersonDao rightPerson, PersonRelationshipTypeDao relationship) {
        PersonRelationshipDao newRelationship = new PersonRelationshipDao();
        newRelationship.setLeftPerson(leftPerson);
        newRelationship.setRightPerson(rightPerson);
        newRelationship.setRelationship(relationship);
        return this.createRelationship(newRelationship);
    }

    private PersonRelationshipDao saveRelationship(PersonRelationshipDao relationship){
        if (relationship.getLeftPerson() != null) {
            if (StringUtils.isBlank(relationship.getLeftPersonName())) {
                relationship.setLeftPersonName(relationship.getLeftPerson().getName());
            }
        }

        if (relationship.getRightPerson() != null) {
            if (StringUtils.isBlank(relationship.getRightPersonName())) {
                relationship.setRightPersonName(relationship.getRightPerson().getName());
            }
        }

        return this.personRelationshipRepository.saveAndFlush(relationship);
    }

    @Override
    public List<PersonRelationshipDao> fetchRelationshipsForPerson(PersonDao person) {
        return this.personRelationshipRepository.findForPerson(person.getId());
    }

    @Override
    public List<PersonRelationshipDao> fetchParentRelationshipsForPerson(PersonDao person) {
        return this.fetchRelationshipsForPerson(person).stream()
                .filter(r -> "above".equals(r.getCategory(person)))
                .toList();
    }

    @Override
    public List<PersonRelationshipDao> fetchSiblingRelationshipsForPerson(PersonDao person) {
        return this.fetchRelationshipsForPerson(person).stream()
                .filter(r -> "same".equals(r.getCategory(person)))
                .toList();
    }

    @Override
    public List<PersonRelationshipDao> fetchChildRelationshipsForPerson(PersonDao person) {
        return this.fetchRelationshipsForPerson(person).stream()
                .filter(r -> "below".equals(r.getCategory(person)))
                .toList();
    }

    @Override
    public Optional<PersonRelationshipDao> fetchById(Long relationshipId) {
        return this.personRelationshipRepository.fetchById(relationshipId);
    }

    @Override
    public void deleteRelationship(PersonRelationshipDao personRelationship) {
        this.personRelationshipRepository.delete(personRelationship);
    }

    @Override
    public Optional<PersonRelationshipTypeDao> fetchTypeById(long relationshipTypeId) {
        return this.personRelationshipTypeRepository.findById(relationshipTypeId);
    }

    @Override
    public List<PersonRelationshipTypeDao> listTypes() {
        return this.personRelationshipTypeRepository.findAllOrderByName();
    }

    @Override
    public PersonRelationshipTypeDao fetchTypeByName(String typeName) {
        return this.personRelationshipTypeRepository.fetchByName(typeName);
    }
}
