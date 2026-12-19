package org.osmsurround.ra;

import org.osmsurround.ra.analyzer.RouteRelationLoaderService;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.social.test.client.MockRestServiceServer;
import org.springframework.social.test.client.RequestMatchers;
import org.springframework.social.test.client.ResponseCreator;
import org.springframework.social.test.client.ResponseCreators;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriTemplate;

public abstract class TestUtils {

	public static final long RELATION_12320_NECKARTAL_WEG = 12320;
	public static final long RELATION_37415 = 37415;
	public static final long RELATION_959757_LINE_10 = 959757;
	public static final long RELATION_954995_LINE_11 = 954995;
	public static final long RELATION_5504331_EP_EXPRESS = 5504331;
	public static final long RELATION_2807115_TRAM_15 = 2807115;
	public static final long RELATION_73714_BUS = 73714;
	public static final long RELATION_1903644_FERRY_F2 = 1903644;
	public static final long RELATION_11118267_DISCONNECTED = 11118267;
	public static final long RELATION_2206001_RHONE_SKATE = 2206001;
	public static final long RELATION_19598237_ISRAEL_BIKE_TRAIL = 19598237;
	public static final long RELATION_14102853_CONTEMPLATIO = 14102853;
	public static final long RELATION_900001_CYCLE = 900001;

	private static final String OVERPASS_URL = "https://overpass-api.de/api/interpreter?data={data}";

	public static MockRestServiceServer prepareRestTemplateForRelation(RestTemplate restTemplate, long relationId) {
		MockRestServiceServer mockServer = MockRestServiceServer.createServer(restTemplate);
		HttpHeaders responseHeaders = new HttpHeaders();
		responseHeaders.setContentType(MediaType.APPLICATION_XML);
		mockServer.expect(RequestMatchers.requestTo("https://api.openstreetmap.org/api/0.6/relation/" + relationId
						+ "/full"))
				.andExpect(RequestMatchers.method(HttpMethod.GET))
				.andRespond(
						ResponseCreators.withResponse(new ClassPathResource("/relations/" + relationId + ".xml",
								ClassLoader.getSystemClassLoader()), responseHeaders));
		return mockServer;
	}

	public static MockRestServiceServer prepareRestTemplateForRouteRelation(RestTemplate restTemplate,
			long relationId) {
		return prepareRestTemplateForRouteRelation(restTemplate, relationId, ResponseCreators.withResponse(
				new ClassPathResource("/overpass/tree-" + relationId + ".xml", ClassLoader.getSystemClassLoader()),
				new HttpHeaders()));
	}

	public static MockRestServiceServer prepareRestTemplateForRouteRelation(RestTemplate restTemplate,
			long relationId, ResponseCreator overpassResponse) {
		MockRestServiceServer mockServer = prepareRestTemplateForRelation(restTemplate, relationId);
		mockServer.expect(RequestMatchers.requestTo(new UriTemplate(OVERPASS_URL).expand(
						RouteRelationLoaderService.createTreeQuery(relationId)).toString()))
				.andExpect(RequestMatchers.method(HttpMethod.GET))
				.andRespond(overpassResponse);
		return mockServer;
	}

	public static MockRestServiceServer prepareRestTemplateForStatus(RestTemplate restTemplate, long relationId,
			HttpStatus status) {
		MockRestServiceServer mockServer = MockRestServiceServer.createServer(restTemplate);
		mockServer.expect(RequestMatchers.requestTo("https://api.openstreetmap.org/api/0.6/relation/" + relationId
						+ "/full"))
				.andExpect(RequestMatchers.method(HttpMethod.GET))
				.andRespond(ResponseCreators.withResponse("", new HttpHeaders(), status, status.getReasonPhrase()));
		return mockServer;
	}

}
