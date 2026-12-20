package org.osmsurround.ra.export;

import static org.junit.Assert.*;

import java.io.ByteArrayOutputStream;

import org.junit.Test;
import org.osmsurround.ra.TestBase;
import org.osmsurround.ra.TestUtils;
import org.osmtools.ra.context.AnalyzerContext;
import org.springframework.beans.factory.annotation.Autowired;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public class ExportServiceTest extends TestBase {

	@Autowired
	private ExportService exportService;

	@Test
	public void testExportGpx() throws Exception {
		AnalyzerContext analyzerContext = helperService.createGraphContext(TestUtils.RELATION_12320_NECKARTAL_WEG);
		ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
		exportService.export(analyzerContext, byteArrayOutputStream, "gpx");
		assertTrue(byteArrayOutputStream.size() > 0);
	}

	@Test
	public void testExportJson() throws Exception {
		AnalyzerContext analyzerContext = helperService.createGraphContext(TestUtils.RELATION_12320_NECKARTAL_WEG);
		ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
		exportService.export(analyzerContext, byteArrayOutputStream, "json");
		assertTrue(byteArrayOutputStream.size() > 0);
		JsonNode featureCollection = new ObjectMapper().readTree(byteArrayOutputStream.toByteArray());
		assertEquals("FeatureCollection", featureCollection.path("type").asText());
		JsonNode feature = featureCollection.path("features").path(0);
		assertEquals("Feature", feature.path("type").asText());
		assertEquals("MultiLineString", feature.path("geometry").path("type").asText());
		JsonNode position = feature.path("geometry").path("coordinates").path(0).path(0);
		assertTrue(position.isArray());
		assertEquals(2, position.size());
	}
}
