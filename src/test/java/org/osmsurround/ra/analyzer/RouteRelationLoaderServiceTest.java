package org.osmsurround.ra.analyzer;

import static org.junit.Assert.*;

import org.junit.Test;
import org.osmsurround.ra.TestBase;
import org.osmsurround.ra.TestUtils;
import org.osmtools.ra.context.RelationLoaderService;
import org.osmtools.ra.data.Relation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.social.test.client.ResponseCreators;
import org.springframework.util.FileCopyUtils;
import org.springframework.web.client.RestTemplate;

public class RouteRelationLoaderServiceTest extends TestBase {

	@Autowired
	private RelationLoaderService relationLoaderService;
	@Autowired
	private RestTemplate restTemplate;

	private String describe(RouteRelation routeRelation) {
		StringBuilder sb = new StringBuilder();
		for (MemberRoute memberRoute : routeRelation.getMemberRoutes())
			sb.append(memberRoute.getDepth()).append(" ").append(memberRoute.getRelationId()).append(" ")
					.append(memberRoute.getMembers().size()).append("\n");
		return sb.toString();
	}

	private String readTree(long relationId) throws Exception {
		Resource resource = new ClassPathResource("/overpass/tree-" + relationId + ".xml",
				ClassLoader.getSystemClassLoader());
		return new String(FileCopyUtils.copyToByteArray(resource.getInputStream()), "UTF-8");
	}

	private RelationLoadException loadForException(long relationId) {
		try {
			relationLoaderService.loadRelation(relationId);
		}
		catch (RelationLoadException e) {
			return e;
		}
		fail("RelationLoadException expected");
		return null;
	}

	@Test
	public void testLoadRouteWithoutMemberRoutes() throws Exception {
		TestUtils.prepareRestTemplateForRelation(restTemplate, TestUtils.RELATION_11118267_DISCONNECTED);
		Relation relation = relationLoaderService.loadRelation(TestUtils.RELATION_11118267_DISCONNECTED);
		assertFalse(relation instanceof RouteRelation);
		assertEquals(TestUtils.RELATION_11118267_DISCONNECTED, relation.getRelationId());
	}

	@Test
	public void testLoadSuperRouteWithDirectWays() throws Exception {
		TestUtils.prepareRestTemplateForRouteRelation(restTemplate, TestUtils.RELATION_2206001_RHONE_SKATE);
		RouteRelation relation = (RouteRelation)relationLoaderService
				.loadRelation(TestUtils.RELATION_2206001_RHONE_SKATE);
		assertEquals("superroute", relation.getTags().get("type"));
		assertEquals("1 0 6\n1 1837059 121\n1 1813327 16\n", describe(relation));
		assertEquals(143, relation.getMembers().size());
		assertTrue(relation.getMemberRoutes().get(0).isDirectWays());
		assertSame(relation.getMemberRoutes().get(0),
				relation.getOwner(relation.getMemberRoutes().get(0).getMembers().get(0).getWay()));
	}

	@Test
	public void testLoadRouteWithMemberRoutes() throws Exception {
		TestUtils.prepareRestTemplateForRouteRelation(restTemplate, TestUtils.RELATION_19598237_ISRAEL_BIKE_TRAIL);
		RouteRelation relation = (RouteRelation)relationLoaderService
				.loadRelation(TestUtils.RELATION_19598237_ISRAEL_BIKE_TRAIL);
		assertEquals("route", relation.getTags().get("type"));
		assertEquals(15, relation.getMemberRoutes().size());
		assertEquals(612, relation.getMembers().size());
	}

	@Test
	public void testLoadNestedSuperRoute() throws Exception {
		TestUtils.prepareRestTemplateForRouteRelation(restTemplate, TestUtils.RELATION_14102853_CONTEMPLATIO);
		RouteRelation relation = (RouteRelation)relationLoaderService
				.loadRelation(TestUtils.RELATION_14102853_CONTEMPLATIO);
		assertEquals("1 14102852 249\n2 14102851 81\n2 15081659 107\n2 17859075 61\n", describe(relation));
		MemberRoute stage = relation.getMemberRoutes().get(3);
		assertSame(relation.getMemberRoutes().get(0), stage.getPath().get(0));
		assertSame(stage, relation.getOwner(stage.getMembers().get(0).getWay()));
	}

	@Test
	public void testLoadCycleAndSharedMemberRoute() throws Exception {
		TestUtils.prepareRestTemplateForRouteRelation(restTemplate, TestUtils.RELATION_900001_CYCLE);
		RouteRelation relation = (RouteRelation)relationLoaderService.loadRelation(TestUtils.RELATION_900001_CYCLE);
		assertEquals("1 900002 2\n1 900003 3\n2 900002 2\n2 900004 1\n2 900001 0\n", describe(relation));
		assertEquals(3, relation.getMembers().size());
		assertSame(relation.getMemberRoutes().get(0),
				relation.getOwner(relation.getMemberRoutes().get(2).getMembers().get(0).getWay()));
	}

	@Test
	public void testOverpassUnavailable() throws Exception {
		TestUtils.prepareRestTemplateForRouteRelation(restTemplate, TestUtils.RELATION_2206001_RHONE_SKATE,
				ResponseCreators.withResponse("", new HttpHeaders(), HttpStatus.TOO_MANY_REQUESTS,
						"Too Many Requests"));
		assertEquals("overpass.unavailable", loadForException(TestUtils.RELATION_2206001_RHONE_SKATE).getErrorCode());
	}

	@Test
	public void testOverpassRemark() throws Exception {
		TestUtils.prepareRestTemplateForRouteRelation(restTemplate, TestUtils.RELATION_2206001_RHONE_SKATE,
				ResponseCreators.withResponse("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<osm version=\"0.6\" "
						+ "generator=\"Overpass API\">\n<remark> runtime error: Query timed out </remark>\n</osm>\n",
						new HttpHeaders()));
		assertEquals("overpass.unavailable", loadForException(TestUtils.RELATION_2206001_RHONE_SKATE).getErrorCode());
	}

	@Test
	public void testOverpassOutdatedMemberRoute() throws Exception {
		String tree = readTree(TestUtils.RELATION_2206001_RHONE_SKATE).replace(
				"<relation id=\"1837059\" version=\"57\"", "<relation id=\"1837059\" version=\"56\"");
		TestUtils.prepareRestTemplateForRouteRelation(restTemplate, TestUtils.RELATION_2206001_RHONE_SKATE,
				ResponseCreators.withResponse(tree, new HttpHeaders()));
		assertEquals("overpass.outdated", loadForException(TestUtils.RELATION_2206001_RHONE_SKATE).getErrorCode());
	}

	@Test
	public void testOverpassMissingRelation() throws Exception {
		String tree = readTree(TestUtils.RELATION_2206001_RHONE_SKATE).replaceAll(
				"(?s)<relation id=\"2206001\".*?</relation>", "");
		TestUtils.prepareRestTemplateForRouteRelation(restTemplate, TestUtils.RELATION_2206001_RHONE_SKATE,
				ResponseCreators.withResponse(tree, new HttpHeaders()));
		assertEquals("overpass.outdated", loadForException(TestUtils.RELATION_2206001_RHONE_SKATE).getErrorCode());
	}
}
