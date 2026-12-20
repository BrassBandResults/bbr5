package uk.co.bbr.web.tags;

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
import org.springframework.web.client.RestTemplate;
import uk.co.bbr.services.security.SecurityService;
import uk.co.bbr.services.tags.ContestTagService;
import uk.co.bbr.services.tags.dao.ContestTagDao;
import uk.co.bbr.web.LoginMixin;
import uk.co.bbr.web.security.filter.SecurityFilter;
import uk.co.bbr.web.security.support.TestUser;

import java.util.Objects;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ActiveProfiles("test")
@SpringBootTest(properties = {  "spring.config.location=classpath:test-application.yml",
                                "spring.datasource.url=jdbc:h2:mem:tags-create-tag-web-tests-admin-h2;DB_CLOSE_DELAY=-1;MODE=MSSQLServer;DATABASE_TO_LOWER=TRUE"},
                webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class CreateTagWebTests implements LoginMixin {

    @Autowired private SecurityService securityService;
    @Autowired private ContestTagService contestTagService;
    @Autowired private RestTemplate restTemplate;
    @Autowired private CsrfTokenRepository csrfTokenRepository;
    @LocalServerPort private int port;

    @BeforeAll
    void setupUser() {
        this.securityService.createUser(TestUser.TEST_MEMBER.getUsername(), TestUser.TEST_MEMBER.getPassword(), TestUser.TEST_MEMBER.getEmail());
        loginTestUserByWeb(TestUser.TEST_MEMBER, this.restTemplate, this.csrfTokenRepository, this.port);
    }

    @Test
    void testGetCreateTagPageWorksSuccessfully() {
        String response = this.restTemplate.getForObject("http://localhost:" + this.port + "/create/tag", String.class);
        assertNotNull(response);
        assertTrue(response.contains("<title>Create Tag - Brass Band Results</title>"));

        assertTrue(response.contains("Name:"));
    }

    @Test
    void testPostTagCreateWorksSuccessfully() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        CsrfToken csrfToken = csrfTokenRepository.generateToken(null);
        headers.add(csrfToken.getHeaderName(), csrfToken.getToken());
        headers.add("Cookie", SecurityFilter.CSRF_HEADER_NAME + "=" + csrfToken.getToken());

        Optional<ContestTagDao> contestTagBefore = this.contestTagService.fetchBySlug("test-tag");
        assertTrue(contestTagBefore.isEmpty());

        MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
        map.add("name", "  Test       Tag");
        map.add("_csrf", csrfToken.getToken());
        map.add("_csrf_header", SecurityFilter.CSRF_HEADER_NAME);

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(map, headers);

        // act
        ResponseEntity<String> response = this.restTemplate.postForEntity("http://localhost:" + port + "/create/tag", request, String.class);

        // assert
        assertEquals(HttpStatus.OK, response.getStatusCode());

        Optional<ContestTagDao> contestTagAfter = this.contestTagService.fetchBySlug("test-tag");
        assertTrue(contestTagAfter.isPresent());
        assertEquals("Test Tag", contestTagAfter.get().getName());
        assertEquals("test-tag", contestTagAfter.get().getSlug());
        assertNotNull(contestTagAfter.get().getCreated());
        assertNotNull(contestTagAfter.get().getCreatedBy());
        assertNotNull(contestTagAfter.get().getUpdated());
        assertNotNull(contestTagAfter.get().getUpdatedBy());
    }

    @Test
    void testPostTagCreateWithDuplicateNameShowsFriendlyError() {
        // first create the tag once
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        CsrfToken csrfToken = csrfTokenRepository.generateToken(null);
        headers.add(csrfToken.getHeaderName(), csrfToken.getToken());
        headers.add("Cookie", SecurityFilter.CSRF_HEADER_NAME + "=" + csrfToken.getToken());

        MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
        map.add("name", "Duplicate Create Test Tag");
        map.add("_csrf", csrfToken.getToken());
        map.add("_csrf_header", SecurityFilter.CSRF_HEADER_NAME);

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(map, headers);

        // act - create the tag
        ResponseEntity<String> firstResponse = this.restTemplate.postForEntity("http://localhost:" + port + "/create/tag", request, String.class);
        assertEquals(HttpStatus.OK, firstResponse.getStatusCode());

        Optional<ContestTagDao> contestTagAfterFirst = this.contestTagService.fetchBySlug("duplicate-create-test-tag");
        assertTrue(contestTagAfterFirst.isPresent());

        // now try to create the same tag again - should show a friendly error
        CsrfToken csrfToken2 = csrfTokenRepository.generateToken(null);
        headers.add(csrfToken2.getHeaderName(), csrfToken2.getToken());
        headers.add("Cookie", SecurityFilter.CSRF_HEADER_NAME + "=" + csrfToken2.getToken());

        MultiValueMap<String, String> map2 = new LinkedMultiValueMap<>();
        map2.add("name", "Duplicate Create Test Tag");
        map2.add("_csrf", csrfToken2.getToken());
        map2.add("_csrf_header", SecurityFilter.CSRF_HEADER_NAME);

        HttpEntity<MultiValueMap<String, String>> request2 = new HttpEntity<>(map2, headers);

        // act - try to create duplicate
        ResponseEntity<String> duplicateResponse = this.restTemplate.postForEntity("http://localhost:" + port + "/create/tag", request2, String.class);

        // assert - should be 200 OK with friendly error, not 400
        assertEquals(HttpStatus.OK, duplicateResponse.getStatusCode());
        String body = Objects.requireNonNull(duplicateResponse.getBody());
        assertTrue(body.contains("Name:"));
        assertTrue(body.contains("Contest Tag with slug duplicate-create-test-tag already exists."));

        // tag should still exist exactly once
        Optional<ContestTagDao> contestTagAfterDuplicate = this.contestTagService.fetchBySlug("duplicate-create-test-tag");
        assertTrue(contestTagAfterDuplicate.isPresent());
        assertEquals("Duplicate Create Test Tag", contestTagAfterDuplicate.get().getName());
    }

    @Test
    void testPostTagCreateWithNoNameFailsAsExpected() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        CsrfToken csrfToken = csrfTokenRepository.generateToken(null);
        headers.add(csrfToken.getHeaderName(), csrfToken.getToken());
        headers.add("Cookie", SecurityFilter.CSRF_HEADER_NAME + "=" + csrfToken.getToken());

        Optional<ContestTagDao> contestTagBefore = this.contestTagService.fetchBySlug("second-test-tag");
        assertTrue(contestTagBefore.isEmpty());

        MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
        map.add("name", "  ");
        map.add("_csrf", csrfToken.getToken());
        map.add("_csrf_header", SecurityFilter.CSRF_HEADER_NAME);

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(map, headers);

        // act
        ResponseEntity<String> response = this.restTemplate.postForEntity("http://localhost:" + port + "/create/tag", request, String.class);

        // assert
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(Objects.requireNonNull(response.getBody()).contains("Name:"));
        assertTrue(response.getBody().contains("A tag must have a name"));
    }
}
