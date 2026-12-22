package org.osmsurround.ra.elevation;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.osmsurround.ra.export.ExportService;
import org.osmtools.api.LonLat;
import org.osmtools.api.Section;
import org.osmtools.ra.context.AnalyzerContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestOperations;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

@Service
public class ElevationService {

	private static final String DEFAULT_VALHALLA_URL = "https://valhalla1.openstreetmap.de";

	private Logger log = LoggerFactory.getLogger(getClass());

	@Value("${VALHALLA_URL:" + DEFAULT_VALHALLA_URL + "}")
	private String valhallaUrl;

	@Autowired
	private ExportService exportService;
	@Autowired
	private RestOperations restOperations;

	private ObjectMapper objectMapper = new ObjectMapper();

	public List<double[]> createElevationProfile(AnalyzerContext context) {
		List<double[]> list = new ArrayList<double[]>();
		if (valhallaUrl == null || valhallaUrl.isEmpty())
			return list;
		try {
			List<Section> sections = exportService.convertToSections(context);
			if (!sections.isEmpty()) {

				Section section = sections.get(0);
				if (!section.getCoordinateLists().isEmpty()) {

					ObjectNode request = objectMapper.createObjectNode().put("range", true);
					ArrayNode shape = request.putArray("shape");
					for (LonLat lonLat : section.getCoordinateLists().iterator().next())
						shape.addObject().put("lat", lonLat.getLat()).put("lon", lonLat.getLon());
					for (JsonNode point : loadHeights(request).path("range_height")) {
						if (!point.path(1).isNull())
							list.add(new double[] { point.path(0).asDouble() / 1000, point.path(1).asDouble() });
					}
				}
			}
		}
		catch (RestClientException e) {
			log.warn("Valhalla height request failed: {}", e.getMessage());
		}
		catch (Exception e) {
		}
		return list;
	}

	private JsonNode loadHeights(ObjectNode request) throws IOException {
		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);
		String response = restOperations.postForObject(valhallaUrl + "/height",
				new HttpEntity<String>(objectMapper.writeValueAsString(request), headers), String.class);
		return objectMapper.readTree(response);
	}
}
