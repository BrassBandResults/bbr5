package uk.co.bbr.web.events;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.client.RestTemplate;
import uk.co.bbr.services.bands.BandService;
import uk.co.bbr.services.bands.dao.BandDao;
import uk.co.bbr.services.contests.ContestService;
import uk.co.bbr.services.contests.dao.ContestDao;
import uk.co.bbr.services.events.ContestEventService;
import uk.co.bbr.services.events.ResultService;
import uk.co.bbr.services.events.dao.ContestEventDao;
import uk.co.bbr.services.events.dao.ContestResultAwardDao;
import uk.co.bbr.services.events.dao.ContestResultAwardTypeDao;
import uk.co.bbr.services.events.dao.ContestResultDao;
import uk.co.bbr.services.events.repo.ContestResultAwardTypeRepository;
import uk.co.bbr.services.security.JwtService;
import uk.co.bbr.services.security.SecurityService;
import uk.co.bbr.services.security.ex.AuthenticationFailedException;
import uk.co.bbr.web.LoginMixin;
import uk.co.bbr.web.security.filter.SecurityFilter;
import uk.co.bbr.web.security.support.TestUser;

import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ActiveProfiles("test")
@SpringBootTest(properties = {  "spring.config.location=classpath:test-application.yml",
        "spring.datasource.url=jdbc:h2:mem:events-edit-result-awards-web-tests-admin-h2;DB_CLOSE_DELAY=-1;MODE=MSSQLServer;DATABASE_TO_LOWER=TRUE"},
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class EditResultAwardsWebTests implements LoginMixin {

    @Autowired
    private SecurityService securityService;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private ContestService contestService;
    @Autowired
    private BandService bandService;
    @Autowired
    private ContestEventService contestEventService;
    @Autowired
    private ResultService contestResultService;
    @Autowired
    private ContestResultAwardTypeRepository contestResultAwardTypeRepository;
    @Autowired
    private CsrfTokenRepository csrfTokenRepository;
    @Autowired
    private RestTemplate restTemplate;
    @LocalServerPort
    private int port;

    @BeforeAll
    void setupUser() {
        loginTestUserByWeb(TestUser.TEST_MEMBER, this.restTemplate, this.csrfTokenRepository, this.port);
    }

    @Test
    void testEditResultAwardsGetWorksSuccessfully() throws AuthenticationFailedException {
        // arrange
        loginTestUser(this.securityService, this.jwtService, TestUser.TEST_MEMBER);
        ContestDao northWestArea = this.contestService.create("North West Area Awards Test 1");
        ContestEventDao northWestArea2010 = this.contestEventService.create(northWestArea, LocalDate.of(2010, 3, 1));
        BandDao grimethorpe = this.bandService.create("Grimethorpe Colliery Band Test 1");
        ContestResultDao result = this.contestResultService.addResult(northWestArea2010, "1", grimethorpe, null);

        loginTestUserByWeb(TestUser.TEST_MEMBER, this.restTemplate, this.csrfTokenRepository, this.port);
        // act
        String response = this.restTemplate.getForObject("http://localhost:" + this.port + "/contests/north-west-area-awards-test-1/2010-03-01/result/" + result.getId() + "/edit-awards", String.class);

        // assert
        assertNotNull(response);
        assertTrue(response.contains("Edit Result Awards"));
        assertTrue(response.contains("<form action=\"/contests/north-west-area-awards-test-1/2010-03-01/result/" + result.getId() + "/edit-awards\""));
        assertTrue(response.contains("Select Award Type"));
    }

    @Test
    void testAddAwardToResultWorksSuccessfully() throws AuthenticationFailedException {
        // arrange
        loginTestUser(this.securityService, this.jwtService, TestUser.TEST_MEMBER);
        ContestDao northWestArea = this.contestService.create("North West Area Awards Test 2");
        ContestEventDao northWestArea2010 = this.contestEventService.create(northWestArea, LocalDate.of(2010, 3, 1));
        BandDao grimethorpe = this.bandService.create("Grimethorpe Colliery Band Test 2");
        ContestResultDao result = this.contestResultService.addResult(northWestArea2010, "1", grimethorpe, null);

        List<ContestResultAwardTypeDao> awardTypes = this.contestResultAwardTypeRepository.findAll();
        ContestResultAwardTypeDao bestPercussion = awardTypes.stream()
                .filter(a -> a.getName().equals("Best Percussion"))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Best Percussion award type not found"));

        // act
        loginTestUserByWeb(TestUser.TEST_MEMBER, this.restTemplate, this.csrfTokenRepository, this.port);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        CsrfToken csrfToken = this.csrfTokenRepository.generateToken(null);
        headers.add(csrfToken.getHeaderName(), csrfToken.getToken());
        headers.add("Cookie", SecurityFilter.CSRF_HEADER_NAME + "=" + csrfToken.getToken());

        MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
        map.add("awardTypeId", String.valueOf(bestPercussion.getId()));
        map.add("description", "Excellent drumming");
        map.add("_csrf", csrfToken.getToken());
        map.add("_csrf_header", SecurityFilter.CSRF_HEADER_NAME);

        HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(map, headers);
        ResponseEntity<String> response = this.restTemplate.postForEntity(
                "http://localhost:" + this.port + "/contests/north-west-area-awards-test-2/2010-03-01/result/" + result.getId() + "/edit-awards",
                entity, String.class);

        // assert - RestTemplate follows redirects, so we get 200 (the redirected page) instead of 302
        assertEquals(200, response.getStatusCode().value());
        List<ContestResultAwardDao> awards = this.contestResultService.listResultAwards(result);
        assertEquals(1, awards.size());
        assertEquals("Best Percussion", awards.get(0).getAwardType().getName());
        assertEquals("Excellent drumming", awards.get(0).getDescription());
    }

    @Test
    void testRemoveAwardFromResultWorksSuccessfully() throws AuthenticationFailedException {
        // arrange
        loginTestUser(this.securityService, this.jwtService, TestUser.TEST_MEMBER);
        ContestDao northWestArea = this.contestService.create("North West Area Awards Test 3");
        ContestEventDao northWestArea2010 = this.contestEventService.create(northWestArea, LocalDate.of(2010, 3, 1));
        BandDao grimethorpe = this.bandService.create("Grimethorpe Colliery Band Test 3");
        ContestResultDao result = this.contestResultService.addResult(northWestArea2010, "1", grimethorpe, null);

        List<ContestResultAwardTypeDao> awardTypes = this.contestResultAwardTypeRepository.findAll();
        ContestResultAwardTypeDao bestSoloist = awardTypes.stream()
                .filter(a -> a.getName().equals("Best Soloist"))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Best Soloist award type not found"));

        ContestResultAwardDao award = this.contestResultService.addAwardToResult(result, bestSoloist, "Great solo");

        // act
        loginTestUserByWeb(TestUser.TEST_MEMBER, this.restTemplate, this.csrfTokenRepository, this.port);
        String response = this.restTemplate.getForObject("http://localhost:" + this.port + "/contests/north-west-area-awards-test-3/2010-03-01/result/" + result.getId() + "/award/" + award.getId() + "/delete", String.class);

        // assert
        assertNotNull(response);
        List<ContestResultAwardDao> awards = this.contestResultService.listResultAwards(result);
        assertEquals(0, awards.size());
    }
}
