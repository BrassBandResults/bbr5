package uk.co.bbr.services.people;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import uk.co.bbr.services.people.dao.PersonDao;
import uk.co.bbr.services.people.dao.PersonRelationshipDao;
import uk.co.bbr.services.people.dao.PersonRelationshipTypeDao;
import uk.co.bbr.services.security.JwtService;
import uk.co.bbr.services.security.SecurityService;
import uk.co.bbr.services.security.ex.AuthenticationFailedException;
import uk.co.bbr.web.LoginMixin;
import uk.co.bbr.web.security.support.TestUser;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ActiveProfiles("test")
@SpringBootTest(properties = {  "spring.config.location=classpath:test-application.yml",
        "spring.datasource.url=jdbc:h2:mem:people-relationship-services-tests-admin-h2;DB_CLOSE_DELAY=-1;MODE=MSSQLServer;DATABASE_TO_LOWER=TRUE"})
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class PersonRelationshipTests implements LoginMixin {
    @Autowired private PersonService personService;
    @Autowired private PersonRelationshipService personRelationshipService;
    @Autowired private SecurityService securityService;
    @Autowired private JwtService jwtService;

    @BeforeAll
    void setupPeople() throws AuthenticationFailedException {
        loginTestUser(this.securityService, this.jwtService, TestUser.TEST_MEMBER);

        PersonDao alice = this.personService.create("Smith", "Alice");
        PersonDao bob = this.personService.create("Smith", "Bob");
        PersonDao charlie = this.personService.create("Jones", "Charlie");

        logoutTestUser();
    }

    @Test
    void testCreatePersonRelationshipWorksSuccessfully() throws AuthenticationFailedException {
        // arrange
        loginTestUser(this.securityService, this.jwtService, TestUser.TEST_MEMBER);

        PersonDao alice = this.personService.fetchBySlug("alice-smith").get();
        PersonDao bob = this.personService.fetchBySlug("bob-smith").get();

        PersonRelationshipTypeDao isBrotherOf = this.personRelationshipService.fetchTypeByName("relationship.person.is-brother-of");

        PersonRelationshipDao newRelationship = new PersonRelationshipDao();
        newRelationship.setLeftPerson(bob);
        newRelationship.setRightPerson(alice);
        newRelationship.setRelationship(isBrotherOf);

        // act
        PersonRelationshipDao relationship = this.personRelationshipService.createRelationship(newRelationship);

        // assert
        assertEquals("Alice Smith", relationship.getRightPersonName());
        assertEquals("Bob Smith", relationship.getLeftPersonName());
        assertEquals("Alice Smith", relationship.getRightPerson().getName());
        assertEquals("Bob Smith", relationship.getLeftPerson().getName());
        assertEquals("relationship.person.is-brother-of", relationship.getRelationship().getName());
        assertEquals("relationship.person.is-sibling-of", relationship.getRelationship().getReverseName());

        logoutTestUser();
    }

    @Test
    void testCreatePersonRelationshipWithReverseDirectionWorksSuccessfully() throws AuthenticationFailedException {
        // arrange
        loginTestUser(this.securityService, this.jwtService, TestUser.TEST_MEMBER);

        PersonDao alice = this.personService.fetchBySlug("alice-smith").get();
        PersonDao charlie = this.personService.fetchBySlug("charlie-jones").get();

        PersonRelationshipTypeDao isMarriedTo = this.personRelationshipService.fetchTypeByName("relationship.person.is-married-to");

        PersonRelationshipDao newRelationship = new PersonRelationshipDao();
        newRelationship.setLeftPerson(charlie);
        newRelationship.setLeftPersonName(charlie.getName() + " Changed");
        newRelationship.setRightPerson(alice);
        newRelationship.setRightPersonName(alice.getName());
        newRelationship.setRelationship(isMarriedTo);

        // act
        PersonRelationshipDao relationship = this.personRelationshipService.createRelationship(newRelationship);

        // assert
        assertEquals("Charlie Jones Changed", relationship.getLeftPersonName());
        assertEquals("Alice Smith", relationship.getRightPersonName());
        assertEquals("charlie-jones", relationship.getLeftPerson().getSlug());
        assertEquals("alice-smith", relationship.getRightPerson().getSlug());
        assertEquals("relationship.person.is-married-to", relationship.getRelationship().getName());

        logoutTestUser();
    }

    @Test
    void testGetCategoryFlipsForRightSidePerson() throws AuthenticationFailedException {
        // arrange
        loginTestUser(this.securityService, this.jwtService, TestUser.TEST_MEMBER);

        PersonDao alice = this.personService.fetchBySlug("alice-smith").get();
        PersonDao bob = this.personService.fetchBySlug("bob-smith").get();

        // is-father-of has category "below" (right person is below left person)
        PersonRelationshipTypeDao isFatherOf = this.personRelationshipService.fetchTypeByName("relationship.person.is-father-of");
        PersonRelationshipDao relationship = new PersonRelationshipDao();
        relationship.setLeftPerson(bob);      // bob is the father
        relationship.setRightPerson(alice);   // alice is the child
        relationship.setRelationship(isFatherOf);
        this.personRelationshipService.createRelationship(relationship);

        // act & assert for left person (bob) - category should be "below"
        assertEquals("below", relationship.getCategory(bob));

        // act & assert for right person (alice) - category should be flipped to "above"
        assertEquals("above", relationship.getCategory(alice));
        logoutTestUser();
    }

    @Test
    void testGetCategoryStaysSameForSameCategory() throws AuthenticationFailedException {
        // arrange
        loginTestUser(this.securityService, this.jwtService, TestUser.TEST_MEMBER);

        PersonDao alice = this.personService.fetchBySlug("alice-smith").get();
        PersonDao bob = this.personService.fetchBySlug("bob-smith").get();

        // is-brother-of has category "same"
        PersonRelationshipTypeDao isBrotherOf = this.personRelationshipService.fetchTypeByName("relationship.person.is-brother-of");
        PersonRelationshipDao relationship = new PersonRelationshipDao();
        relationship.setLeftPerson(bob);
        relationship.setRightPerson(alice);
        relationship.setRelationship(isBrotherOf);
        this.personRelationshipService.createRelationship(relationship);

        // act & assert - category should stay "same" for both sides
        assertEquals("same", relationship.getCategory(bob));
        assertEquals("same", relationship.getCategory(alice));
        logoutTestUser();
    }

    @Test
    void testFetchRelationshipsForPersonIncludesReverseDirection() throws AuthenticationFailedException {
        // arrange
        loginTestUser(this.securityService, this.jwtService, TestUser.TEST_MEMBER);

        PersonDao alice = this.personService.fetchBySlug("alice-smith").get();
        PersonDao bob = this.personService.fetchBySlug("bob-smith").get();

        // Create a relationship where bob is left and alice is right
        PersonRelationshipTypeDao isBrotherOf = this.personRelationshipService.fetchTypeByName("relationship.person.is-brother-of");
        PersonRelationshipDao newRelationship = new PersonRelationshipDao();
        newRelationship.setLeftPerson(bob);
        newRelationship.setRightPerson(alice);
        newRelationship.setRelationship(isBrotherOf);
        this.personRelationshipService.createRelationship(newRelationship);

        // act
        List<PersonRelationshipDao> relationships = this.personRelationshipService.fetchRelationshipsForPerson(alice);

        // assert
        assertTrue(relationships.stream().anyMatch(r -> r.getLeftPerson().getSlug().equals("bob-smith") && r.getRightPerson().getSlug().equals("alice-smith")));

        logoutTestUser();
    }
}
