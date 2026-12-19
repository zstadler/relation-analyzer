package org.osmsurround.ra.analyzer;

import java.io.StringReader;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.xml.bind.JAXB;

import org.osm.schema.Osm;
import org.osm.schema.OsmMember;
import org.osm.schema.OsmRelation;
import org.osm.schema.OsmTag;
import org.osm.schema.OsmType;
import org.osmtools.ra.RelationGoneException;
import org.osmtools.ra.context.RelationLoaderService;
import org.osmtools.ra.converter.OsmSchemaConverterService;
import org.osmtools.ra.data.Member;
import org.osmtools.ra.data.Relation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestOperations;

@Service
@Primary
public class RouteRelationLoaderService extends RelationLoaderService {

	private static final String GET_RELATION_URL = "https://api.openstreetmap.org/api/0.6/relation/{relation}/full";
	private static final String TREE_QUERY = "[out:xml][timeout:180];rel(id:%d);(._;>>;)->.a;"
			+ "node.a;out skel qt;way.a;out qt;rel.a;out meta qt;";
	private static final Charset UTF_8 = Charset.forName("UTF-8");
	private static final Set<String> ROUTE_TYPES = new HashSet<String>(Arrays.asList("route", "superroute"));

	private Logger log = LoggerFactory.getLogger(getClass());
	@Autowired
	private RestOperations restOperations;
	@Autowired
	private OsmSchemaConverterService converterService;
	@Value("${overpassUrl}")
	private String overpassUrl;

	public static String createTreeQuery(long relationId) {
		return String.format(TREE_QUERY, relationId);
	}

	@Override
	@Cacheable("relation")
	public Relation loadRelation(long relationId) {
		Osm osm = loadFull(relationId);
		Map<Long, OsmRelation> osmRelations = mapRelations(osm);
		if (!isRoute(osmRelations.get(relationId)) || getMemberRoutes(osmRelations, relationId).isEmpty())
			return findRelation(converterService.convert(osm), relationId);
		Osm tree = loadTree(relationId);
		checkVersions(osmRelations, mapRelations(tree), relationId);
		return createRouteRelation(tree, relationId);
	}

	private void checkVersions(Map<Long, OsmRelation> osmRelations, Map<Long, OsmRelation> treeRelations,
			long relationId) {
		List<Long> relationIds = new ArrayList<Long>();
		relationIds.add(relationId);
		for (OsmMember osmMember : getMemberRoutes(osmRelations, relationId))
			relationIds.add(osmMember.getRef().longValue());
		for (Long id : relationIds) {
			OsmRelation treeRelation = treeRelations.get(id);
			if (treeRelation == null || !osmRelations.get(id).getVersion().equals(treeRelation.getVersion())) {
				log.info("Overpass is outdated for relation {} in relation {}: OSM API version {}, Overpass version {}",
						new Object[] { id, relationId, osmRelations.get(id).getVersion(),
								treeRelation == null ? "missing" : treeRelation.getVersion() });
				throw new RelationLoadException("overpass.outdated", null);
			}
		}
	}

	private Osm loadFull(long relationId) {
		try {
			return restOperations.getForObject(GET_RELATION_URL, Osm.class, String.valueOf(relationId));
		}
		catch (HttpClientErrorException e) {
			if (e.getStatusCode() == HttpStatus.GONE)
				throw new RelationGoneException();
			throw e;
		}
	}

	private Osm loadTree(long relationId) {
		String response;
		try {
			byte[] body = restOperations.getForObject(overpassUrl + "?data={data}", byte[].class,
					createTreeQuery(relationId));
			response = body == null ? null : new String(body, UTF_8);
		}
		catch (RestClientException e) {
			throw new RelationLoadException("overpass.unavailable", e);
		}
		if (response == null || response.contains("<remark>"))
			throw new RelationLoadException("overpass.unavailable", null);
		return JAXB.unmarshal(new StringReader(response), Osm.class);
	}

	private Relation findRelation(List<Relation> relations, long relationId) {
		for (Relation relation : relations) {
			if (relationId == relation.getRelationId())
				return relation;
		}
		throw new RuntimeException("Relation ID " + relationId + " not found");
	}

	private RouteRelation createRouteRelation(Osm osm, long relationId) {
		Map<Long, Relation> relations = new HashMap<Long, Relation>();
		for (Relation relation : converterService.convert(osm))
			relations.put(relation.getRelationId(), relation);
		return new RouteRelationBuilder(mapRelations(osm), relations, relationId).routeRelation;
	}

	private static Map<Long, OsmRelation> mapRelations(Osm osm) {
		Map<Long, OsmRelation> relations = new HashMap<Long, OsmRelation>();
		for (OsmRelation osmRelation : osm.getRelation())
			relations.put(osmRelation.getId().longValue(), osmRelation);
		return relations;
	}

	private static List<OsmMember> getMemberRoutes(Map<Long, OsmRelation> osmRelations, long relationId) {
		List<OsmMember> memberRoutes = new ArrayList<OsmMember>();
		OsmRelation osmRelation = osmRelations.get(relationId);
		if (osmRelation != null) {
			for (OsmMember osmMember : osmRelation.getMember()) {
				if (OsmType.RELATION.equals(osmMember.getType())
						&& isRoute(osmRelations.get(osmMember.getRef().longValue())))
					memberRoutes.add(osmMember);
			}
		}
		return memberRoutes;
	}

	private static boolean isRoute(OsmRelation osmRelation) {
		return osmRelation != null && ROUTE_TYPES.contains(getTag(osmRelation, "type"));
	}

	private static String getTag(OsmRelation osmRelation, String key) {
		for (OsmTag osmTag : osmRelation.getTag()) {
			if (key.equals(osmTag.getK()))
				return osmTag.getV();
		}
		return null;
	}

	private static class RouteRelationBuilder {

		private final Map<Long, OsmRelation> osmRelations;
		private final Map<Long, Relation> relations;
		private final RouteRelation routeRelation;
		private final Set<Long> visited = new HashSet<Long>();
		private final Map<Long, MemberRoute> firstMemberRoutes = new HashMap<Long, MemberRoute>();

		RouteRelationBuilder(Map<Long, OsmRelation> osmRelations, Map<Long, Relation> relations, long relationId) {
			this.osmRelations = osmRelations;
			this.relations = relations;
			routeRelation = new RouteRelation(relations.get(relationId));
			visited.add(relationId);
			addMembers(relationId, Collections.<MemberRoute> emptyList(), null);
		}

		private List<Member> addMembers(long relationId, List<MemberRoute> path, MemberRoute parent) {
			List<Member> ownMembers = relations.get(relationId).getMembers();
			List<OsmMember> memberRoutes = getMemberRoutes(osmRelations, relationId);
			MemberRoute owner = parent;
			if (!ownMembers.isEmpty() && !memberRoutes.isEmpty()) {
				owner = new MemberRoute(0, null, null, null, path);
				owner.setMembers(ownMembers);
				routeRelation.addMemberRoute(owner);
			}
			routeRelation.addMembers(ownMembers, owner);
			List<Member> members = new ArrayList<Member>(ownMembers);
			for (OsmMember osmMember : memberRoutes)
				members.addAll(addMemberRoute(osmMember, path).getMembers());
			return members;
		}

		private MemberRoute addMemberRoute(OsmMember osmMember, List<MemberRoute> path) {
			long memberId = osmMember.getRef().longValue();
			OsmRelation osmRelation = osmRelations.get(memberId);
			String name = getTag(osmRelation, "name");
			MemberRoute memberRoute = new MemberRoute(memberId, name != null ? name : getTag(osmRelation, "ref"),
					getTag(osmRelation, "type"), osmMember.getRole(), path);
			routeRelation.addMemberRoute(memberRoute);
			if (visited.add(memberId)) {
				firstMemberRoutes.put(memberId, memberRoute);
				memberRoute.setMembers(addMembers(memberId, memberRoute.getPath(), memberRoute));
			}
			else if (firstMemberRoutes.containsKey(memberId))
				memberRoute.setMembers(firstMemberRoutes.get(memberId).getMembers());
			return memberRoute;
		}
	}
}
