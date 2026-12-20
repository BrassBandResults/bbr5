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
import uk.co.bbr.services.security.JwtService;
import uk.co.bbr.services.security.SecurityService;
import uk.co.bbr.services.security.ex.AuthenticationFailedException;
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
                                "spring.datasource.url=jdbc:h2:mem:tags-edit-tag-web-tests-admin-h2;DB_CLOSE_DELAY=-1;MODE=MSSQLServer;DATABASE_TO_LOWER=TRUE"},
                webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class EditTagWebTests implements LoginMixin {

    @Autowired private SecurityService securityService;
    @Autowired private JwtService jwtService;
    @Autowired private ContestTagService contestTagService;
    @Autowired private RestTemplate restTemplate;
    @Autowired private CsrfTokenRepository csrfTokenRepository;
    @LocalServerPort private int port;

    @BeforeAll
    void setupUser() throws AuthenticationFailedException {
        loginTestUser(this.securityService, this.jwtService, TestUser.TEST_SUPERUSER);
        this.securityService.makeUserSuperuser(TestUser.TEST_SUPERUSER.getUsername());
        logoutTestUser();

        loginTestUserByWeb(TestUser.TEST_SUPERUSER, this.restTemplate, this.csrfTokenRepository, this.port);
    }

    @BeforeAll
    void setupTags() throws AuthenticationFailedException {
        loginTestUser(this.securityService, this.jwtService, TestUser.TEST_SUPERUSER);

        createTagIfNotExists("Get Test Tag");
        createTagIfNotExists("Post Test Tag");
        createTagIfNotExists("Empty Name Test Tag");
        createTagIfNotExists("Duplicate Name Source Tag");
        createTagIfNotExists("Duplicate Name Target Tag");

        logoutTestUser();
    }

    private void createTagIfNotExists(String name) {
        if (this.contestTagService.fetchByName(name).isEmpty()) {
            this.contestTagService.create(name);
        }
    }

    @Test
    void testGetEditTagPageWorksSuccessfully() {
        String response = this.restTemplate.getForObject("http://localhost:" + this.port + "/tags/get-test-tag/edit", String.class);
        assertNotNull(response);
        assertTrue(response.contains("<title>Get Test Tag - Edit Tag - Brass Band Results</title>"));
        assertTrue(response.contains("<h2>Get Test Tag - Edit Tag</h2>"));
        assertTrue(response.contains("Name:"));
        assertTrue(response.contains("value=\"Get Test Tag\""));
    }

    @Test
    void testPostEditTagWorksSuccessfully() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        CsrfToken csrfToken = csrfTokenRepository.generateToken(null);
        headers.add(csrfToken.getHeaderName(), csrfToken.getToken());
        headers.add("Cookie", SecurityFilter.CSRF_HEADER_NAME + "=" + csrfToken.getToken());

        Optional<ContestTagDao> tagBefore = this.contestTagService.fetchBySlug("post-test-tag");
        assertTrue(tagBefore.isPresent());
        assertEquals("Post Test Tag", tagBefore.get().getName());

        MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
        map.add("name", "  Updated       Post       Tag");
        map.add("_csrf", csrfToken.getToken());
        map.add("_csrf_header", SecurityFilter.CSRF_HEADER_NAME);

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(map, headers);

        // act
        ResponseEntity<String> response = this.restTemplate.postForEntity("http://localhost:" + port + "/tags/post-test-tag/edit", request, String.class);

        // assert
        assertEquals(HttpStatus.OK, response.getStatusCode());

        // old slug should no longer exist
        Optional<ContestTagDao> oldSlug = this.contestTagService.fetchBySlug("post-test-tag");
        assertTrue(oldSlug.isEmpty());

        // new slug should exist with updated name
        Optional<ContestTagDao> newSlug = this.contestTagService.fetchBySlug("updated-post-tag");
        assertTrue(newSlug.isPresent());
        assertEquals("Updated Post Tag", newSlug.get().getName());
        assertEquals("updated-post-tag", newSlug.get().getSlug());
    }

    @Test
    void testPostEditTagWithEmptyNameFailsAsExpected() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        CsrfToken csrfToken = csrfTokenRepository.generateToken(null);
        headers.add(csrfToken.getHeaderName(), csrfToken.getToken());
        headers.add("Cookie", SecurityFilter.CSRF_HEADER_NAME + "=" + csrfToken.getToken());

        Optional<ContestTagDao> tagBefore = this.contestTagService.fetchBySlug("empty-name-test-tag");
        assertTrue(tagBefore.isPresent());

        MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
        map.add("name", "  ");
        map.add("_csrf", csrfToken.getToken());
        map.add("_csrf_header", SecurityFilter.CSRF_HEADER_NAME);

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(map, headers);

        // act
        ResponseEntity<String> response = this.restTemplate.postForEntity("http://localhost:" + port + "/tags/empty-name-test-tag/edit", request, String.class);

        // assert
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(Objects.requireNonNull(response.getBody()).contains("Name:"));
        assertTrue(response.getBody().contains("A tag must have a name"));

        // tag should not have been updated
        Optional<ContestTagDao> tagAfter = this.contestTagService.fetchBySlug("empty-name-test-tag");
        assertTrue(tagAfter.isPresent());
        assertEquals("Empty Name Test Tag", tagAfter.get().getName());
    }

    @Test
    void testPostEditTagWithDuplicateNameFailsAsExpected() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        CsrfToken csrfToken = csrfTokenRepository.generateToken(null);
        headers.add(csrfToken.getHeaderName(), csrfToken.getToken());
        headers.add("Cookie", SecurityFilter.CSRF_HEADER_NAME + "=" + csrfToken.getToken());

        Optional<ContestTagDao> tagBefore = this.contestTagService.fetchBySlug("duplicate-name-source-tag");
        assertTrue(tagBefore.isPresent());

        MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
        map.add("name", "Duplicate Name Target Tag");
        map.add("_csrf", csrfToken.getToken());
        map.add("_csrf_header", SecurityFilter.CSRF_HEADER_NAME);

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(map, headers);

        // act
        ResponseEntity<String> response = this.restTemplate.postForEntity("http://localhost:" + port + "/tags/duplicate-name-source-tag/edit", request, String.class);

        // assert
        assertEquals(HttpStatus.OK, response.getStatusCode());
        String body = Objects.requireNonNull(response.getBody());
        assertTrue(body.contains("Contest Tag with name Duplicate Name Target Tag already exists."));

        // tag should not have been updated
        Optional<ContestTagDao> tagAfter = this.contestTagService.fetchBySlug("duplicate-name-source-tag");
        assertTrue(tagAfter.isPresent());
        assertEquals("Duplicate Name Source Tag", tagAfter.get().getName());
    }
}
