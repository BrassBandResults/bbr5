package uk.co.bbr;

import org.apache.hc.client5.http.cookie.BasicCookieStore;
import org.apache.hc.client5.http.cookie.Cookie;
import org.apache.hc.client5.http.cookie.CookieStore;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.protocol.HttpClientContext;
import org.apache.hc.core5.http.Header;
import org.apache.hc.core5.http.HttpHeaders;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;
import uk.co.bbr.services.map.LocationService;
import uk.co.bbr.mocks.TestLocationService;

import java.util.List;

@Profile("test")
@Configuration
public class TestConfiguration {
    @Bean
    public RestTemplate restTemplate(RestTemplateBuilder templateBuilder) {
        RestTemplate restTemplate = templateBuilder.build();
        BasicCookieStore cookieStore = new BasicCookieStore();
        CloseableHttpClient httpClient = HttpClients.custom()
                .setDefaultCookieStore(cookieStore)
                .addRequestInterceptorFirst((request, entityDetails, context) -> {
                    Header[] cookieHeaders = request.getHeaders(HttpHeaders.COOKIE);
                    if (cookieHeaders != null && cookieHeaders.length > 0) {
                        HttpClientContext clientContext = HttpClientContext.adapt(context);
                        CookieStore store = clientContext.getCookieStore();
                        if (store != null) {
                            List<Cookie> cookies = store.getCookies();
                            StringBuilder sb = new StringBuilder();
                            for (Header h : cookieHeaders) {
                                if (sb.length() > 0) sb.append("; ");
                                sb.append(h.getValue());
                            }
                            for (Cookie c : cookies) {
                                if (!sb.toString().contains(c.getName() + "=")) {
                                    sb.append("; ").append(c.getName()).append("=").append(c.getValue());
                                }
                            }
                            request.setHeader(HttpHeaders.COOKIE, sb.toString());
                        }
                    }
                })
                .build();
        HttpComponentsClientHttpRequestFactory clientHttpRequestFactory = new HttpComponentsClientHttpRequestFactory(httpClient);
        HttpClientContext context = HttpClientContext.create();
        context.setCookieStore(cookieStore);
        clientHttpRequestFactory.setHttpContextFactory((method, uri) -> context);
        ClientHttpRequestFactory requestFactory = new BufferingClientHttpRequestFactory(clientHttpRequestFactory);
        restTemplate.setRequestFactory(requestFactory);
        return restTemplate;
    }

    @Bean
    public LocationService locationService() {
        return new TestLocationService();
    }
}
