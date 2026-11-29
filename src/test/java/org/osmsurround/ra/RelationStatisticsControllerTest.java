package org.osmsurround.ra;

import static org.junit.Assert.*;

import org.junit.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestTemplate;

public class RelationStatisticsControllerTest extends TestBase {

	@Autowired
	private RelationStatisticsController relationStatisticsController;
	@Autowired
	private RestTemplate restTemplate;

	@Test
	public void testRelationNotFound() throws Exception {
		TestUtils.prepareRestTemplateForStatus(restTemplate, AnalyzeRelationControllerTest.RELATION_NEVER_EXISTED,
				HttpStatus.NOT_FOUND);
		assertNull(relationStatisticsController.get(AnalyzeRelationControllerTest.createModel(), null));
	}
}
