package uk.co.bbr.web.tags;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import uk.co.bbr.services.groups.ContestGroupService;
import uk.co.bbr.services.contests.ContestService;
import uk.co.bbr.services.tags.ContestTagService;
import uk.co.bbr.services.contests.dao.ContestDao;
import uk.co.bbr.services.groups.dao.ContestGroupDao;
import uk.co.bbr.services.tags.dao.ContestTagDao;
import uk.co.bbr.services.security.JwtService;
import uk.co.bbr.services.security.SecurityService;
import uk.co.bbr.services.security.ex.AuthenticationFailedException;
import uk.co.bbr.web.LoginMixin;
import uk.co.bbr.web.security.filter.SecurityFilter;
import uk.co.bbr.web.security.support.TestUser;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ActiveProfiles("test")
@SpringBootTest(properties = {  "spring.config.location=classpath:test-application.yml",
                                "spring.datasource.url=jdbc:h2:mem:tags-contest-manage-web-tests-h2;DB_CLOSE_DELAY=-1;MODE=MSSQLServer;DATABASE_TO_LOWER=TRUE"},
                webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ContestTagManageWebTests implements LoginMixin {

    @Autowired private SecurityService securityService;
    @Autowired private JwtService jwtService;
    @Autowired private ContestService contestService;
    @Autowired private ContestTagService contestTagService;
    @Autowired private ContestGroupService contestGroupService;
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

    @Test
    void testSuperuserCanAddTagToContest() throws AuthenticationFailedException {
        // arrange
        loginTestUser(this.securityService, this.jwtService, TestUser.TEST_SUPERUSER);
        ContestTagDao newTag = this.contestTagService.create("Add Contest Tag");
        ContestDao testContest = this.contestService.create("Add Contest Test");
        logoutTestUser();

        Optional<ContestDao> contest = this.contestService.fetchBySlug("add-contest-test");
        assertTrue(contest.isPresent());
        assertEquals(0, contest.get().getTags().size());

        String url = "http://localhost:" + this.port + "/contests/add-contest-test/tags";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        CsrfToken csrfToken = this.csrfTokenRepository.generateToken(null);
        headers.add(csrfToken.getHeaderName(), csrfToken.getToken());
        headers.add("Cookie", SecurityFilter.CSRF_HEADER_NAME + "=" + csrfToken.getToken());

        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("tagToAdd", "Add Contest Tag");
        params.add("tagToRemove", "");
        params.add("_csrf", csrfToken.getToken());
        params.add("_csrf_header", SecurityFilter.CSRF_HEADER_NAME);

        HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(params, headers);

        // act
        this.restTemplate.exchange(url, HttpMethod.POST, entity, String.class);

        // assert
        Optional<ContestDao> contestAfter = this.contestService.fetchBySlug("add-contest-test");
        assertTrue(contestAfter.isPresent());
        assertEquals(1, contestAfter.get().getTags().size());
        assertTrue(contestAfter.get().getTags().stream().anyMatch(t -> t.getName().equals("Add Contest Tag")));
    }

    @Test
    void testSuperuserCanRemoveTagFromContest() throws AuthenticationFailedException {
        // arrange
        loginTestUser(this.securityService, this.jwtService, TestUser.TEST_SUPERUSER);
        ContestTagDao tagToRemove = this.contestTagService.create("Remove Contest Tag");
        ContestDao testContest = this.contestService.create("Remove Contest Test");
        this.contestService.addContestTag(testContest, tagToRemove);
        logoutTestUser();

        Optional<ContestDao> contest = this.contestService.fetchBySlug("remove-contest-test");
        assertTrue(contest.isPresent());
        assertEquals(1, contest.get().getTags().size());

        String url = "http://localhost:" + this.port + "/contests/remove-contest-test/tags";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        CsrfToken csrfToken = this.csrfTokenRepository.generateToken(null);
        headers.add(csrfToken.getHeaderName(), csrfToken.getToken());
        headers.add("Cookie", SecurityFilter.CSRF_HEADER_NAME + "=" + csrfToken.getToken());

        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("tagToAdd", "");
        params.add("tagToRemove", "remove-contest-tag");
        params.add("_csrf", csrfToken.getToken());
        params.add("_csrf_header", SecurityFilter.CSRF_HEADER_NAME);

        HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(params, headers);

        // act
        this.restTemplate.exchange(url, HttpMethod.POST, entity, String.class);

        // assert
        Optional<ContestDao> contestAfter = this.contestService.fetchBySlug("remove-contest-test");
        assertTrue(contestAfter.isPresent());
        assertEquals(0, contestAfter.get().getTags().size());
    }

    @Test
    void testSuperuserCanAddTagToGroup() throws AuthenticationFailedException {
        // arrange
        loginTestUser(this.securityService, this.jwtService, TestUser.TEST_SUPERUSER);
        ContestTagDao newTag = this.contestTagService.create("Add Group Tag");
        ContestGroupDao testGroup = this.contestGroupService.create("Add Group Test");
        logoutTestUser();

        Optional<ContestGroupDao> group = this.contestGroupService.fetchBySlug("ADD-GROUP-TEST");
        assertTrue(group.isPresent());
        assertEquals(0, group.get().getTags().size());

        String url = "http://localhost:" + this.port + "/contests/ADD-GROUP-TEST/tags";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        CsrfToken csrfToken = this.csrfTokenRepository.generateToken(null);
        headers.add(csrfToken.getHeaderName(), csrfToken.getToken());
        headers.add("Cookie", SecurityFilter.CSRF_HEADER_NAME + "=" + csrfToken.getToken());

        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("tagToAdd", "Add Group Tag");
        params.add("tagToRemove", "");
        params.add("_csrf", csrfToken.getToken());
        params.add("_csrf_header", SecurityFilter.CSRF_HEADER_NAME);

        HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(params, headers);

        // act
        this.restTemplate.exchange(url, HttpMethod.POST, entity, String.class);

        // assert
        Optional<ContestGroupDao> groupAfter = this.contestGroupService.fetchBySlug("ADD-GROUP-TEST");
        assertTrue(groupAfter.isPresent());
        assertEquals(1, groupAfter.get().getTags().size());
        assertTrue(groupAfter.get().getTags().stream().anyMatch(t -> t.getName().equals("Add Group Tag")));
    }

    @Test
    void testSuperuserCanRemoveTagFromGroup() throws AuthenticationFailedException {
        // arrange
        loginTestUser(this.securityService, this.jwtService, TestUser.TEST_SUPERUSER);
        ContestTagDao tagToRemove = this.contestTagService.create("Remove Group Tag");
        ContestGroupDao testGroup = this.contestGroupService.create("Remove Group Test");
        this.contestGroupService.addGroupTag(testGroup, tagToRemove);
        logoutTestUser();

        Optional<ContestGroupDao> group = this.contestGroupService.fetchBySlug("REMOVE-GROUP-TEST");
        assertTrue(group.isPresent());
        assertEquals(1, group.get().getTags().size());

        String url = "http://localhost:" + this.port + "/contests/REMOVE-GROUP-TEST/tags";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        CsrfToken csrfToken = this.csrfTokenRepository.generateToken(null);
        headers.add(csrfToken.getHeaderName(), csrfToken.getToken());
        headers.add("Cookie", SecurityFilter.CSRF_HEADER_NAME + "=" + csrfToken.getToken());

        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("tagToAdd", "");
        params.add("tagToRemove", "remove-group-tag");
        params.add("_csrf", csrfToken.getToken());
        params.add("_csrf_header", SecurityFilter.CSRF_HEADER_NAME);

        HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(params, headers);

        // act
        this.restTemplate.exchange(url, HttpMethod.POST, entity, String.class);

        // assert
        Optional<ContestGroupDao> groupAfter = this.contestGroupService.fetchBySlug("REMOVE-GROUP-TEST");
        assertTrue(groupAfter.isPresent());
        assertEquals(0, groupAfter.get().getTags().size());
    }
}
