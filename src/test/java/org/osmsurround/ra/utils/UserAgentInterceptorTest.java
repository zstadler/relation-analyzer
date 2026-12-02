package org.osmsurround.ra.utils;

import java.util.Collections;

import org.junit.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.social.test.client.MockRestServiceServer;
import org.springframework.social.test.client.RequestMatchers;
import org.springframework.social.test.client.ResponseCreators;
import org.springframework.web.client.RestTemplate;

public class UserAgentInterceptorTest {

	private static final String USER_AGENT = "relation-analyzer/1.0 (+https://github.com/grundid/relation-analyzer)";

	@Test
	public void testUserAgent() throws Exception {
		RestTemplate restTemplate = new RestTemplate();
		restTemplate.setInterceptors(Collections.<ClientHttpRequestInterceptor> singletonList(new UserAgentInterceptor(
				USER_AGENT)));
		MockRestServiceServer mockServer = MockRestServiceServer.createServer(restTemplate);
		mockServer.expect(RequestMatchers.requestTo("https://example.org/api"))
				.andExpect(RequestMatchers.header("User-Agent", USER_AGENT))
				.andRespond(ResponseCreators.withResponse("ok", new HttpHeaders()));
		restTemplate.getForObject("https://example.org/api", String.class);
		mockServer.verify();
	}
}
