package org.osmsurround.ra;

import static org.junit.Assert.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.Test;
import org.osmsurround.ra.report.Report;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.ClientHttpRequest;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.social.test.client.MockRestServiceServer;
import org.springframework.social.test.client.RequestMatchers;
import org.springframework.social.test.client.ResponseCreator;
import org.springframework.social.test.client.ResponseCreators;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.servlet.ModelAndView;

public class AnalyzeRelationControllerTest extends TestBase {

	public static final long RELATION_NEVER_EXISTED = 204085889;

	@Autowired
	private AnalyzeRelationController analyzeRelationController;
	@Autowired
	private RestTemplate restTemplate;

	public static AnalyzeRelationModel createModel() {
		AnalyzeRelationModel analyzeRelationModel = new AnalyzeRelationModel();
		analyzeRelationModel.setRelationId(RELATION_NEVER_EXISTED);
		analyzeRelationModel.setNoCache(true);
		return analyzeRelationModel;
	}

	private Report getReport(HttpStatus status) {
		TestUtils.prepareRestTemplateForStatus(restTemplate, RELATION_NEVER_EXISTED, status);
		ModelAndView modelAndView = analyzeRelationController.get(createModel(), null);
		assertEquals("analyzeResult", modelAndView.getViewName());
		return (Report)modelAndView.getModel().get("report");
	}

	private String getJson(HttpStatus status) throws Exception {
		TestUtils.prepareRestTemplateForStatus(restTemplate, RELATION_NEVER_EXISTED, status);
		return new ObjectMapper().writeValueAsString(analyzeRelationController.getJson(createModel(), null));
	}

	@Test
	public void testRelationNotFound() throws Exception {
		Report report = getReport(HttpStatus.NOT_FOUND);
		assertFalse(report.isGone());
		assertEquals("relation.not.found", report.getErrorCode());
	}

	@Test
	public void testRelationNotFoundJson() throws Exception {
		String json = getJson(HttpStatus.NOT_FOUND);
		assertTrue(json.contains("\"gone\":false"));
		assertTrue(json.contains("\"errorCode\":\"relation.not.found\""));
	}

	@Test
	public void testRelationGone() throws Exception {
		Report report = getReport(HttpStatus.GONE);
		assertTrue(report.isGone());
		assertNull(report.getErrorCode());
	}

	@Test
	public void testRelationGoneJson() throws Exception {
		String json = getJson(HttpStatus.GONE);
		assertTrue(json.contains("\"gone\":true"));
		assertTrue(json.contains("\"errorCode\":null"));
	}

	@Test
	public void testApiBusy() throws Exception {
		assertEquals("osm.api.busy", getReport(HttpStatus.TOO_MANY_REQUESTS).getErrorCode());
		assertEquals("osm.api.busy", getReport(HttpStatus.BANDWIDTH_LIMIT_EXCEEDED).getErrorCode());
	}

	@Test
	public void testApiUnavailable() throws Exception {
		assertEquals("osm.api.unavailable", getReport(HttpStatus.INTERNAL_SERVER_ERROR).getErrorCode());
		assertEquals("osm.api.unavailable", getReport(HttpStatus.SERVICE_UNAVAILABLE).getErrorCode());
	}

	@Test
	public void testApiNotReachable() throws Exception {
		MockRestServiceServer mockServer = MockRestServiceServer.createServer(restTemplate);
		mockServer.expect(RequestMatchers.requestTo("https://api.openstreetmap.org/api/0.6/relation/"
						+ RELATION_NEVER_EXISTED + "/full"))
				.andRespond(new ResponseCreator() {

					public ClientHttpResponse createResponse(ClientHttpRequest request) {
						throw new ResourceAccessException("Connection refused");
					}
				});
		Report report = (Report)analyzeRelationController.get(createModel(), null).getModel().get("report");
		assertEquals("osm.api.unavailable", report.getErrorCode());
	}

	@Test
	public void testApiError() throws Exception {
		assertEquals("osm.api.error", getReport(HttpStatus.BAD_REQUEST).getErrorCode());
		assertTrue(getJson(HttpStatus.FORBIDDEN).contains("\"errorCode\":\"osm.api.error\""));
	}

	@Test
	public void testOverpassUnavailable() throws Exception {
		AnalyzeRelationModel analyzeRelationModel = createModel();
		analyzeRelationModel.setRelationId(TestUtils.RELATION_2206001_RHONE_SKATE);
		TestUtils.prepareRestTemplateForRouteRelation(restTemplate, TestUtils.RELATION_2206001_RHONE_SKATE,
				ResponseCreators.withResponse("", new HttpHeaders(), HttpStatus.GATEWAY_TIMEOUT, "Gateway Timeout"));
		Report report = (Report)analyzeRelationController.get(analyzeRelationModel, null).getModel().get("report");
		assertEquals("overpass.unavailable", report.getErrorCode());
	}

	@Test
	public void testSuperRouteJson() throws Exception {
		AnalyzeRelationModel analyzeRelationModel = createModel();
		analyzeRelationModel.setRelationId(TestUtils.RELATION_14102853_CONTEMPLATIO);
		TestUtils.prepareRestTemplateForRouteRelation(restTemplate, TestUtils.RELATION_14102853_CONTEMPLATIO);
		String json = new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(
				analyzeRelationController.getJson(analyzeRelationModel, null));
		assertTrue(json.contains("\"memberRoutes\":[{\"memberRoute\":{\"relationId\":14102852,"));
		assertTrue(json.contains("\"gap\":{\"inside\":true,"));
	}
}
