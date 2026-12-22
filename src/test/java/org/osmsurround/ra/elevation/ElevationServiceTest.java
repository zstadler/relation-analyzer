package org.osmsurround.ra.elevation;

import static org.junit.Assert.*;

import java.io.IOException;
import java.util.List;

import org.junit.After;
import org.junit.Test;
import org.osmsurround.ra.TestBase;
import org.osmsurround.ra.TestUtils;
import org.osmtools.ra.context.AnalyzerContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequest;
import org.springframework.social.test.client.MockClientHttpRequest;
import org.springframework.social.test.client.MockRestServiceServer;
import org.springframework.social.test.client.RequestMatcher;
import org.springframework.social.test.client.RequestMatchers;
import org.springframework.social.test.client.ResponseCreator;
import org.springframework.social.test.client.ResponseCreators;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public class ElevationServiceTest extends TestBase {

	private static final String VALHALLA_URL = "http://valhalla.test";

	@Autowired
	private ElevationService elevationService;
	@Autowired
	private RestTemplate restTemplate;

	@After
	public void resetValhallaUrl() {
		ReflectionTestUtils.setField(elevationService, "valhallaUrl", "");
	}

	private MockRestServiceServer prepareValhalla(ResponseCreator responseCreator) {
		ReflectionTestUtils.setField(elevationService, "valhallaUrl", VALHALLA_URL);
		MockRestServiceServer mockServer = MockRestServiceServer.createServer(restTemplate);
		mockServer.expect(RequestMatchers.requestTo(VALHALLA_URL + "/height"))
				.andExpect(RequestMatchers.method(HttpMethod.POST))
				.andExpect(RequestMatchers.headerContains("Content-Type", "application/json"))
				.andExpect(new RequestMatcher() {

					@Override
					public void match(ClientHttpRequest request) throws IOException {
						JsonNode body = new ObjectMapper().readTree(((MockClientHttpRequest)request).getBodyContent());
						assertTrue(body.path("range").asBoolean());
						assertTrue(body.path("shape").size() > 1);
						assertTrue(body.path("shape").path(0).has("lat"));
						assertTrue(body.path("shape").path(0).has("lon"));
					}
				}).andRespond(responseCreator);
		return mockServer;
	}

	private ResponseCreator jsonResponse(String json) {
		HttpHeaders responseHeaders = new HttpHeaders();
		responseHeaders.setContentType(MediaType.APPLICATION_JSON);
		return ResponseCreators.withResponse(json, responseHeaders);
	}

	@Test
	public void testElevationProfile() throws Exception {
		AnalyzerContext analyzerContext = helperService.createGraphContext(TestUtils.RELATION_12320_NECKARTAL_WEG);
		MockRestServiceServer mockServer = prepareValhalla(jsonResponse(
				"{\"range_height\":[[0,100],[1500,null],[2500,120]]}"));
		List<double[]> profile = elevationService.createElevationProfile(analyzerContext);
		mockServer.verify();
		assertEquals(2, profile.size());
		assertArrayEquals(new double[] { 0, 100 }, profile.get(0), 0);
		assertArrayEquals(new double[] { 2.5, 120 }, profile.get(1), 0);
	}

	@Test
	public void testValhallaError() throws Exception {
		AnalyzerContext analyzerContext = helperService.createGraphContext(TestUtils.RELATION_12320_NECKARTAL_WEG);
		MockRestServiceServer mockServer = prepareValhalla(ResponseCreators.withResponse("", new HttpHeaders(),
				HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error"));
		assertTrue(elevationService.createElevationProfile(analyzerContext).isEmpty());
		mockServer.verify();
	}

	@Test
	public void testNoValhallaUrl() throws Exception {
		AnalyzerContext analyzerContext = helperService.createGraphContext(TestUtils.RELATION_12320_NECKARTAL_WEG);
		MockRestServiceServer mockServer = MockRestServiceServer.createServer(restTemplate);
		assertTrue(elevationService.createElevationProfile(analyzerContext).isEmpty());
		mockServer.verify();
	}
}
