package org.osmsurround.ra;

import static org.junit.Assert.*;

import org.codehaus.jackson.map.ObjectMapper;
import org.junit.Test;
import org.osmsurround.ra.report.Report;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.social.test.client.MockRestServiceServer;
import org.springframework.social.test.client.RequestMatchers;
import org.springframework.social.test.client.ResponseCreators;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.servlet.ModelAndView;

public class AnalyzeRelationControllerTest extends TestBase {

	private static final long RELATION_NEVER_EXISTED = 204085889;

	@Autowired
	private AnalyzeRelationController analyzeRelationController;
	@Autowired
	private RestTemplate restTemplate;

	private void prepareRestTemplateForStatus(HttpStatus status) {
		MockRestServiceServer mockServer = MockRestServiceServer.createServer(restTemplate);
		mockServer.expect(RequestMatchers.requestTo("https://api.openstreetmap.org/api/0.6/relation/"
						+ RELATION_NEVER_EXISTED + "/full"))
				.andExpect(RequestMatchers.method(HttpMethod.GET))
				.andRespond(ResponseCreators.withResponse("", new HttpHeaders(), status, status.getReasonPhrase()));
	}

	private AnalyzeRelationModel createModel() {
		AnalyzeRelationModel analyzeRelationModel = new AnalyzeRelationModel();
		analyzeRelationModel.setRelationId(RELATION_NEVER_EXISTED);
		analyzeRelationModel.setNoCache(true);
		return analyzeRelationModel;
	}

	@Test
	public void testRelationNotFound() throws Exception {
		prepareRestTemplateForStatus(HttpStatus.NOT_FOUND);
		ModelAndView modelAndView = analyzeRelationController.get(createModel(), null);
		assertEquals("analyzeResult", modelAndView.getViewName());
		assertTrue(((Report)modelAndView.getModel().get("report")).isGone());
	}

	@Test
	public void testRelationNotFoundJson() throws Exception {
		prepareRestTemplateForStatus(HttpStatus.NOT_FOUND);
		Report report = analyzeRelationController.getJson(createModel(), null);
		assertTrue(report.isGone());
		assertTrue(new ObjectMapper().writeValueAsString(report).contains("\"gone\":true"));
	}

	@Test
	public void testRelationGone() throws Exception {
		prepareRestTemplateForStatus(HttpStatus.GONE);
		assertTrue(analyzeRelationController.getJson(createModel(), null).isGone());
	}

	@Test(expected = HttpClientErrorException.class)
	public void testOtherClientError() throws Exception {
		prepareRestTemplateForStatus(HttpStatus.BAD_REQUEST);
		analyzeRelationController.getJson(createModel(), null);
	}
}
