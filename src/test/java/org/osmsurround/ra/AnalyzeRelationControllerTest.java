package org.osmsurround.ra;

import static org.junit.Assert.*;

import org.codehaus.jackson.map.ObjectMapper;
import org.junit.Test;
import org.osmsurround.ra.report.Report;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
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

	@Test
	public void testRelationNotFound() throws Exception {
		TestUtils.prepareRestTemplateForStatus(restTemplate, RELATION_NEVER_EXISTED, HttpStatus.NOT_FOUND);
		ModelAndView modelAndView = analyzeRelationController.get(createModel(), null);
		assertEquals("analyzeResult", modelAndView.getViewName());
		assertTrue(((Report)modelAndView.getModel().get("report")).isGone());
	}

	@Test
	public void testRelationNotFoundJson() throws Exception {
		TestUtils.prepareRestTemplateForStatus(restTemplate, RELATION_NEVER_EXISTED, HttpStatus.NOT_FOUND);
		Report report = analyzeRelationController.getJson(createModel(), null);
		assertTrue(report.isGone());
		assertTrue(new ObjectMapper().writeValueAsString(report).contains("\"gone\":true"));
	}

	@Test
	public void testRelationGone() throws Exception {
		TestUtils.prepareRestTemplateForStatus(restTemplate, RELATION_NEVER_EXISTED, HttpStatus.GONE);
		ModelAndView modelAndView = analyzeRelationController.get(createModel(), null);
		assertEquals("analyzeResult", modelAndView.getViewName());
		assertTrue(((Report)modelAndView.getModel().get("report")).isGone());
	}

	@Test
	public void testRelationGoneJson() throws Exception {
		TestUtils.prepareRestTemplateForStatus(restTemplate, RELATION_NEVER_EXISTED, HttpStatus.GONE);
		Report report = analyzeRelationController.getJson(createModel(), null);
		assertTrue(report.isGone());
		assertTrue(new ObjectMapper().writeValueAsString(report).contains("\"gone\":true"));
	}

	@Test(expected = HttpClientErrorException.class)
	public void testOtherClientError() throws Exception {
		TestUtils.prepareRestTemplateForStatus(restTemplate, RELATION_NEVER_EXISTED, HttpStatus.BAD_REQUEST);
		analyzeRelationController.getJson(createModel(), null);
	}
}
