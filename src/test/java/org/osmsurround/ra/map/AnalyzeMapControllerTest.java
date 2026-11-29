package org.osmsurround.ra.map;

import static org.junit.Assert.*;

import org.junit.Test;
import org.osmsurround.ra.AnalyzeRelationControllerTest;
import org.osmsurround.ra.TestBase;
import org.osmsurround.ra.TestUtils;
import org.osmsurround.ra.report.Report;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.servlet.ModelAndView;

public class AnalyzeMapControllerTest extends TestBase {

	@Autowired
	private AnalyzeMapController analyzeMapController;
	@Autowired
	private RestTemplate restTemplate;

	@Test
	public void testRelationNotFound() throws Exception {
		TestUtils.prepareRestTemplateForStatus(restTemplate, AnalyzeRelationControllerTest.RELATION_NEVER_EXISTED,
				HttpStatus.NOT_FOUND);
		ModelAndView modelAndView = analyzeMapController.get(AnalyzeRelationControllerTest.createModel(), null);
		assertEquals("analyzeResult", modelAndView.getViewName());
		assertEquals("relation.not.found", ((Report)modelAndView.getModel().get("report")).getErrorCode());
	}
}
