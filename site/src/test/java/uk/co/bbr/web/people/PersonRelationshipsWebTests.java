package uk.co.bbr.web.people;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import uk.co.bbr.services.people.PersonRelationshipService;
import uk.co.bbr.services.people.PersonService;
import uk.co.bbr.services.people.dao.PersonDao;
import uk.co.bbr.services.people.dao.PersonRelationshipDao;
import uk.co.bbr.services.people.dao.PersonRelationshipTypeDao;
import uk.co.bbr.services.security.JwtService;
import uk.co.bbr.services.security.SecurityService;
import uk.co.bbr.services.security.ex.AuthenticationFailedException;
import uk.co.bbr.web.LoginMixin;
import uk.co.bbr.web.security.filter.SecurityFilter;
import uk.co.bbr.web.security.support.TestUser;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ActiveProfiles("test")
@SpringBootTest(properties = {  "spring.config.location=classpath:test-application.yml",
        "spring.datasource.url=jdbc:h2:mem:people-person-relationship-web-tests-admin-h2;DB_CLOSE_DELAY=-1;MODE=MSSQLServer;DATABASE_TO_LOWER=TRUE"},
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class PersonRelationshipsWebTests implements LoginMixin {

    @Autowired private SecurityService securityService;
    @Autowired private JwtService jwtService;
    @Autowired private PersonService personService;
    @Autowired private PersonRelationshipService personRelationshipService;
    @Autowired private CsrfTokenRepository csrfTokenRepository;
    @Autowired private RestTemplate restTemplate;
    @LocalServerPort private int port;

    @BeforeAll
    void setupUser() {
        loginTestUserByWeb(TestUser.TEST_MEMBER, this.restTemplate, this.csrfTokenRepository, this.port);
    }

    @BeforeAll
    void setupPeople() throws AuthenticationFailedException {
        loginTestUser(this.securityService, this.jwtService, TestUser.TEST_MEMBER);

        PersonDao alice = this.personService.create("Smith", "Alice");
        PersonDao bob = this.personService.create("Smith", "Bob");
        PersonDao charlie = this.personService.create("Jones", "Charlie");

        PersonRelationshipTypeDao isBrotherOf = this.personRelationshipService.fetchTypeByName("relationship.person.is-brother-of");

        PersonRelationshipDao relationship1 = new PersonRelationshipDao();
        relationship1.setLeftPerson(bob);
        relationship1.setRightPerson(alice);
        relationship1.setRelationship(isBrotherOf);
        this.personRelationshipService.createRelationship(relationship1);

        PersonRelationshipDao relationship2 = new PersonRelationshipDao();
        relationship2.setLeftPerson(alice);
        relationship2.setRightPerson(bob);
        relationship2.setRelationship(isBrotherOf);
        this.personRelationshipService.createRelationship(relationship2);

        PersonDao personWithRelationshipToDelete = this.personService.create("Brown", "Person To Delete");
        PersonRelationshipDao toDelete = new PersonRelationshipDao();
        toDelete.setLeftPerson(personWithRelationshipToDelete);
        toDelete.setRightPerson(alice);
        toDelete.setRelationship(isBrotherOf);
        this.personRelationshipService.createRelationship(toDelete);

        this.personService.create("New Relationship Person", "New1");
        this.personService.create("New Relationship Person", "New2");

        logoutTestUser();
    }

    @Test
    void testListRelationshipsWorksSuccessfully() {
        String response = this.restTemplate.getForObject("http://localhost:" + this.port + "/people/alice-smith/edit-relationships", String.class);
        assertNotNull(response);
        assertTrue(response.contains("<title>Alice Smith - Person Relationships - Brass Person Results</title>"));
        assertTrue(response.contains("Alice Smith"));
        assertTrue(response.contains("Relationships"));

        assertTrue(response.contains(">Bob Smith</a>"));
    }

    @Test
    void testListRelationshipsWithInvalidPersonSlugFailsAsExpected() {
        HttpClientErrorException ex = assertThrows(HttpClientErrorException.class, () -> this.restTemplate.getForObject("http://localhost:" + this.port + "/people/not-a-real-person/edit-relationships", String.class));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void testDeleteRelationshipWorksSuccessfully() throws AuthenticationFailedException {
        loginTestUser(this.securityService, this.jwtService, TestUser.TEST_MEMBER);

        Optional<PersonDao> personOptional = this.personService.fetchBySlug("person-to-delete-brown");
        assertTrue(personOptional.isPresent());

        List<PersonRelationshipDao> fetchedRelationships1 = this.personRelationshipService.fetchRelationshipsForPerson(personOptional.get());
        assertEquals(1, fetchedRelationships1.size());

        logoutTestUser();

        String response = this.restTemplate.getForObject("http://localhost:" + this.port + "/people/person-to-delete-brown/edit-relationships/" + fetchedRelationships1.get(0).getId() + "/delete", String.class);
        assertNotNull(response);

        List<PersonRelationshipDao> fetchedRelationships2 = this.personRelationshipService.fetchRelationshipsForPerson(personOptional.get());
        assertEquals(0, fetchedRelationships2.size());
    }

    @Test
    void testDeleteRelationshipWithInvalidPersonSlugFailsAsExpected() {
        HttpClientErrorException ex = assertThrows(HttpClientErrorException.class, () -> this.restTemplate.getForObject("http://localhost:" + this.port + "/people/not-a-real-person/edit-relationships/1/delete", String.class));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void testDeleteRelationshipWithInvalidRelationshipIdFailsAsExpected() {
        HttpClientErrorException ex = assertThrows(HttpClientErrorException.class, () -> this.restTemplate.getForObject("http://localhost:" + this.port + "/people/alice-smith/edit-relationships/999/delete", String.class));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void testCreateRelationshipWorksSuccessfully() {
        // arrange
        Optional<PersonDao> newRelationshipPerson = this.personService.fetchBySlug("new1-new-relationship-person");
        List<PersonRelationshipDao> fetchedRelationships1 = this.personRelationshipService.fetchRelationshipsForPerson(newRelationshipPerson.get());
        assertEquals(0, fetchedRelationships1.size());

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        CsrfToken csrfToken = csrfTokenRepository.generateToken(null);
        headers.add(csrfToken.getHeaderName(), csrfToken.getToken());
        headers.add("Cookie", SecurityFilter.CSRF_HEADER_NAME + "=" + csrfToken.getToken());

        PersonRelationshipTypeDao isMarriedTo = this.personRelationshipService.fetchTypeByName("relationship.person.is-married-to");

        MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
        map.add("RightPersonSlug", newRelationshipPerson.get().getSlug());
        map.add("RightPersonName", newRelationshipPerson.get().getName() + " Changed");
        map.add("RelationshipTypeId", String.valueOf(isMarriedTo.getId()));
        map.add("_csrf", csrfToken.getToken());
        map.add("_csrf_header", SecurityFilter.CSRF_HEADER_NAME);

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(map, headers);

        // act
        ResponseEntity<String> response = this.restTemplate.postForEntity("http://localhost:" + port + "/people/alice-smith/edit-relationships/add", request, String.class);

        // assert
        assertEquals(HttpStatus.OK, response.getStatusCode());

        List<PersonRelationshipDao> fetchedRelationships2 = this.personRelationshipService.fetchRelationshipsForPerson(newRelationshipPerson.get());
        assertEquals(1, fetchedRelationships2.size());
        assertEquals("Alice Smith", fetchedRelationships2.get(0).getLeftPersonName());
        assertEquals("alice-smith", fetchedRelationships2.get(0).getLeftPerson().getSlug());
        assertEquals("New1 New Relationship Person Changed", fetchedRelationships2.get(0).getRightPersonName());
        assertEquals("new1-new-relationship-person", fetchedRelationships2.get(0).getRightPerson().getSlug());
        assertEquals("relationship.person.is-married-to", fetchedRelationships2.get(0).getRelationship().getName());
    }

    @Test
    void testCreateRelationshipWithInvalidPersonSlugFailsAsExpected() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        CsrfToken csrfToken = csrfTokenRepository.generateToken(null);
        headers.add(csrfToken.getHeaderName(), csrfToken.getToken());
        headers.add("Cookie", SecurityFilter.CSRF_HEADER_NAME + "=" + csrfToken.getToken());

        MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
        map.add("RightPersonSlug", "slug");
        map.add("RightPersonName", "name");
        map.add("RelationshipTypeId", "999");
        map.add("_csrf", csrfToken.getToken());
        map.add("_csrf_header", SecurityFilter.CSRF_HEADER_NAME);

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(map, headers);

        HttpClientErrorException ex = assertThrows(HttpClientErrorException.class, () -> this.restTemplate.postForEntity("http://localhost:" + this.port + "/people/not-a-real-person/edit-relationships/add", request, String.class));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void testCreateRelationshipWithInvalidRightPersonSlugFailsAsExpected() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        CsrfToken csrfToken = csrfTokenRepository.generateToken(null);
        headers.add(csrfToken.getHeaderName(), csrfToken.getToken());
        headers.add("Cookie", SecurityFilter.CSRF_HEADER_NAME + "=" + csrfToken.getToken());

        MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
        map.add("RightPersonSlug", "slug");
        map.add("RightPersonName", "name");
        map.add("RelationshipTypeId", "1");
        map.add("_csrf", csrfToken.getToken());
        map.add("_csrf_header", SecurityFilter.CSRF_HEADER_NAME);

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(map, headers);

        HttpClientErrorException ex = assertThrows(HttpClientErrorException.class, () -> this.restTemplate.postForEntity("http://localhost:" + this.port + "/people/alice-smith/edit-relationships/add", request, String.class));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void testCreateRelationshipWithInvalidRelationshipIdFailsAsExpected() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        CsrfToken csrfToken = csrfTokenRepository.generateToken(null);
        headers.add(csrfToken.getHeaderName(), csrfToken.getToken());
        headers.add("Cookie", SecurityFilter.CSRF_HEADER_NAME + "=" + csrfToken.getToken());

        MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
        map.add("RightPersonSlug", "bob-smith");
        map.add("RightPersonName", "Bob Changed");
        map.add("RelationshipTypeId", "999");
        map.add("_csrf", csrfToken.getToken());
        map.add("_csrf_header", SecurityFilter.CSRF_HEADER_NAME);

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(map, headers);

        HttpClientErrorException ex = assertThrows(HttpClientErrorException.class, () -> this.restTemplate.postForEntity("http://localhost:" + this.port + "/people/alice-smith/edit-relationships/add", request, String.class));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void testCreateRelationshipWithReverseDirectionWorksSuccessfully() {
        // arrange
        Optional<PersonDao> alice = this.personService.fetchBySlug("alice-smith");
        Optional<PersonDao> bob = this.personService.fetchBySlug("bob-smith");

        // Count existing relationships between these two people
        List<PersonRelationshipDao> aliceRelationshipsBefore = this.personRelationshipService.fetchRelationshipsForPerson(alice.get());
        int aliceCountBefore = aliceRelationshipsBefore.size();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        CsrfToken csrfToken = csrfTokenRepository.generateToken(null);
        headers.add(csrfToken.getHeaderName(), csrfToken.getToken());
        headers.add("Cookie", SecurityFilter.CSRF_HEADER_NAME + "=" + csrfToken.getToken());

        PersonRelationshipTypeDao isMarriedTo = this.personRelationshipService.fetchTypeByName("relationship.person.is-married-to");

        MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
        map.add("RightPersonSlug", bob.get().getSlug());
        map.add("RightPersonName", bob.get().getName() + " Changed");
        map.add("RelationshipTypeId", String.valueOf(isMarriedTo.getId()));
        map.add("Direction", "reverse");
        map.add("_csrf", csrfToken.getToken());
        map.add("_csrf_header", SecurityFilter.CSRF_HEADER_NAME);

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(map, headers);

        // act
        ResponseEntity<String> response = this.restTemplate.postForEntity("http://localhost:" + port + "/people/alice-smith/edit-relationships/add", request, String.class);

        // assert
        assertEquals(HttpStatus.OK, response.getStatusCode());

        List<PersonRelationshipDao> aliceRelationshipsAfter = this.personRelationshipService.fetchRelationshipsForPerson(alice.get());
        assertEquals(aliceCountBefore + 1, aliceRelationshipsAfter.size());

        // Find the new relationship (the one where alice is on the right side and bob has changed name)
        PersonRelationshipDao newRelationship = aliceRelationshipsAfter.stream()
                .filter(r -> r.getRightPerson().getSlug().equals("alice-smith"))
                .filter(r -> r.getLeftPerson().getSlug().equals("bob-smith"))
                .filter(r -> "Bob Smith Changed".equals(r.getLeftPersonName()))
                .findFirst()
                .orElse(null);
        assertNotNull(newRelationship);
        assertEquals("bob-smith", newRelationship.getLeftPerson().getSlug());
        assertEquals("Bob Smith Changed", newRelationship.getLeftPersonName());
        assertEquals("alice-smith", newRelationship.getRightPerson().getSlug());
        assertEquals("Alice Smith", newRelationship.getRightPersonName());
        assertEquals("relationship.person.is-married-to", newRelationship.getRelationship().getName());
    }

    @Test
    void testCreateRelationshipWithForwardDirectionWorksSuccessfully() {
        // arrange
        Optional<PersonDao> alice = this.personService.fetchBySlug("alice-smith");
        Optional<PersonDao> bob = this.personService.fetchBySlug("bob-smith");

        List<PersonRelationshipDao> aliceRelationshipsBefore = this.personRelationshipService.fetchRelationshipsForPerson(alice.get());
        int aliceCountBefore = aliceRelationshipsBefore.size();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        CsrfToken csrfToken = csrfTokenRepository.generateToken(null);
        headers.add(csrfToken.getHeaderName(), csrfToken.getToken());
        headers.add("Cookie", SecurityFilter.CSRF_HEADER_NAME + "=" + csrfToken.getToken());

        PersonRelationshipTypeDao isMarriedTo = this.personRelationshipService.fetchTypeByName("relationship.person.is-married-to");

        MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
        map.add("RightPersonSlug", bob.get().getSlug());
        map.add("RelationshipTypeId", String.valueOf(isMarriedTo.getId()));
        map.add("Direction", "forward");
        map.add("_csrf", csrfToken.getToken());
        map.add("_csrf_header", SecurityFilter.CSRF_HEADER_NAME);

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(map, headers);

        // act
        ResponseEntity<String> response = this.restTemplate.postForEntity("http://localhost:" + port + "/people/alice-smith/edit-relationships/add", request, String.class);

        // assert
        assertEquals(HttpStatus.OK, response.getStatusCode());

        List<PersonRelationshipDao> aliceRelationshipsAfter = this.personRelationshipService.fetchRelationshipsForPerson(alice.get());
        assertEquals(aliceCountBefore + 1, aliceRelationshipsAfter.size());

        // Find the new relationship (the one where alice is on the left side and bob is on the right, and type is married-to)
        PersonRelationshipDao newRelationship = aliceRelationshipsAfter.stream()
                .filter(r -> r.getLeftPerson().getSlug().equals("alice-smith"))
                .filter(r -> r.getRightPerson().getSlug().equals("bob-smith"))
                .filter(r -> "Bob Smith".equals(r.getRightPersonName()))
                .filter(r -> "relationship.person.is-married-to".equals(r.getRelationship().getName()))
                .findFirst()
                .orElse(null);
        assertNotNull(newRelationship);
        assertEquals("alice-smith", newRelationship.getLeftPerson().getSlug());
        assertEquals("Alice Smith", newRelationship.getLeftPersonName());
        assertEquals("bob-smith", newRelationship.getRightPerson().getSlug());
        assertEquals("Bob Smith", newRelationship.getRightPersonName());
        assertEquals("relationship.person.is-married-to", newRelationship.getRelationship().getName());
    }
}
