/**
 * This file is part of Relation Analyzer for OSM.
 * Copyright (c) 2001 by Adrian Stabiszewski, as@grundid.de
 *
 * Relation Analyzer is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Relation Analyzer is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with Relation Analyzer.  If not, see <http://www.gnu.org/licenses/>.
 */
package org.osmsurround.ra.report;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.TreeSet;

import org.codehaus.jackson.map.ObjectMapper;
import org.osmsurround.ra.analyzer.MemberRoute;
import org.osmsurround.ra.analyzer.RouteMemberFilter;
import org.osmsurround.ra.analyzer.RouteRelation;
import org.osmsurround.ra.elevation.ElevationService;
import org.osmsurround.ra.stats.StatisticsService;
import org.osmtools.ra.analyzer.AggregatedSegment;
import org.osmtools.ra.analyzer.AggregationService;
import org.osmtools.ra.context.AnalyzerContext;
import org.osmtools.ra.data.Member;
import org.osmtools.ra.data.Node;
import org.osmtools.ra.data.Relation;
import org.osmtools.ra.graph.Graph;
import org.osmtools.ra.graph.IntersectionNode;
import org.osmtools.ra.segment.ConnectableSegment;
import org.osmtools.ra.segment.SegmentFactory;
import org.osmtools.utils.LonLatMath;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class ReportService {

	private Logger log = LoggerFactory.getLogger(getClass());

	private static final NodeDistanceComparator NODE_DISTANCE_COMPARATOR = new NodeDistanceComparator();
	private static final String RELATION_NO_RATING = "relation.no.rating";
	private static final String RELATION_NO_WAYS = "relation.no.ways";

	private static final int MAX_DISTANCES = 3;

	@Autowired
	private List<RatingJuror> ratingJurors;
	@Autowired
	private StatisticsService statisticsService;
	@Autowired
	private ElevationService elevationService;
	@Autowired
	private ModifiedService modifiedService;
	@Autowired
	private SegmentFactory segmentFactory;
	@Autowired
	private AggregationService aggregationService;

	private ObjectMapper objectMapper = new ObjectMapper();

	public Report generateReport(AnalyzerContext analyzerContext) {

		Report report = new Report();
		report.setValidRelation(true);
		initReportItems(report, analyzerContext);
		if (analyzerContext.getRelation() instanceof RouteRelation)
			initMemberRoutes(report, analyzerContext);
		initRelationRating(report, analyzerContext);
		initRelationInfo(report, analyzerContext);
		initReportStatistics(report, analyzerContext);
		initElevationProfile(report, analyzerContext);
		return report;
	}

	private void initElevationProfile(Report report, AnalyzerContext analyzerContext) {

		try {
			List<double[]> elevationProfile = elevationService.createElevationProfile(analyzerContext);
			if (!elevationProfile.isEmpty()) {
				String json = objectMapper.writeValueAsString(elevationProfile);
				report.setElevationProfileJson(json);
			}
		} catch (Exception e) {
			log.info(e.getMessage());
		}
	}

	private void initReportStatistics(Report report, AnalyzerContext analyzerContext) {

		report.setHighwayStatistics(statisticsService.createRelationStatisticsHighway(analyzerContext.getRelation()));
		report.setSurfaceStatistics(statisticsService.createRelationStatisticsSurface(analyzerContext.getRelation()));
	}

	private void initRelationInfo(Report report, AnalyzerContext analyzerContext) {

		Relation relation = analyzerContext.getRelation();

		RelationInfo relationInfo = new RelationInfo();
		relationInfo.setRelationId(relation.getRelationId());
		relationInfo.setTimestamp(relation.getTimestamp());
		relationInfo.setUser(relation.getUser());
		relationInfo.setName(relation.getTags().get("name"));
		relationInfo.setType(relation.getTags().get("type"));

		List<RelationTag> tags = new ArrayList<RelationTag>();
		for (Entry<String, String> entry : relation.getTags().entrySet()) {
			tags.add(new RelationTag(entry.getKey(), entry.getValue()));
		}
		relationInfo.setTags(tags);

		double length = 0;
		for (ReportItem reportItem : report.getReportItems()) {
			length += reportItem.getLength();
		}
		relationInfo.setLength(length);

		relationInfo.setModifiedModel(modifiedService.calculateModified(relation.getTimestamp().getTimeInMillis()));

		report.setRelationInfo(relationInfo);

	}

	private void initReportItems(Report report, AnalyzerContext analyzerContext) {

		List<ReportItem> reportItems = new ArrayList<ReportItem>();
		List<Graph> graphs = analyzerContext.getGraphs();

		for (Graph graph : graphs) {
			Set<IntersectionNode> leaves = graph.getLeaves();

			List<EndNodeDistances> endNodeDistances = new ArrayList<EndNodeDistances>();

			for (IntersectionNode intersectionNode : leaves) {
				Node node = intersectionNode.getNode();
				Set<NodeDistance> distances = getDistances(graphs, node);
				filterDistances(distances);

				endNodeDistances.add(new EndNodeDistances(node, distances));
			}

			reportItems.add(new ReportItem(endNodeDistances, graph.getLength()));
		}

		report.setReportItems(reportItems);
	}

	private void initMemberRoutes(Report report, AnalyzerContext analyzerContext) {

		RouteRelation relation = (RouteRelation) analyzerContext.getRelation();
		Map<MemberRoute, MemberRouteReport> memberRoutes = new LinkedHashMap<MemberRoute, MemberRouteReport>();
		for (MemberRoute memberRoute : relation.getMemberRoutes())
			memberRoutes.put(memberRoute, createMemberRouteReport(memberRoute, memberRoutes.size() + 1));
		Map<ConnectableSegment, MemberRoute> segmentOwners = mapSegmentOwners(analyzerContext, relation);
		addGraphs(memberRoutes, analyzerContext.getAggregatedSegments(), segmentOwners);
		copyRepeatedGraphs(memberRoutes);
		labelEndNodes(report.getReportItems(), memberRoutes, analyzerContext.getAggregatedSegments(), segmentOwners);
		report.setMemberRoutes(new ArrayList<MemberRouteReport>(memberRoutes.values()));
	}

	private MemberRouteReport createMemberRouteReport(MemberRoute memberRoute, int index) {

		List<ConnectableSegment> segments = new ArrayList<ConnectableSegment>();
		double length = 0;
		for (Member member : memberRoute.getMembers()) {
			if (RouteMemberFilter.isRouteMember(member)) {
				ConnectableSegment segment = segmentFactory.createSegment(member);
				segments.add(segment);
				length += segment.getLength();
			}
		}
		int pieces = aggregationService.aggregateSegments(segments).size();
		Rating rating = pieces == 0 ? Rating.UNKNOWN : pieces == 1 ? Rating.OK : Rating.DISCONNECTED;
		return new MemberRouteReport(memberRoute, index, length, rating);
	}

	private Map<ConnectableSegment, MemberRoute> mapSegmentOwners(AnalyzerContext analyzerContext,
			RouteRelation relation) {

		Map<ConnectableSegment, MemberRoute> segmentOwners = new IdentityHashMap<ConnectableSegment, MemberRoute>();
		Iterator<ConnectableSegment> segments = analyzerContext.getSegments().iterator();
		for (Member member : relation.getMembers()) {
			if (RouteMemberFilter.isRouteMember(member))
				segmentOwners.put(segments.next(), relation.getOwner(member.getWay()));
		}
		return segmentOwners;
	}

	private void addGraphs(Map<MemberRoute, MemberRouteReport> memberRoutes,
			List<AggregatedSegment> aggregatedSegments, Map<ConnectableSegment, MemberRoute> segmentOwners) {

		for (int graph = 0; graph < aggregatedSegments.size(); graph++) {
			for (ConnectableSegment segment : aggregatedSegments.get(graph).getSegments()) {
				MemberRoute owner = segmentOwners.get(segment);
				if (owner != null) {
					for (MemberRoute memberRoute : owner.getPath())
						memberRoutes.get(memberRoute).getGraphs().add(graph + 1);
				}
			}
		}
	}

	private void copyRepeatedGraphs(Map<MemberRoute, MemberRouteReport> memberRoutes) {

		Map<Long, MemberRouteReport> firstReports = new HashMap<Long, MemberRouteReport>();
		for (MemberRouteReport memberRouteReport : memberRoutes.values()) {
			MemberRoute memberRoute = memberRouteReport.getMemberRoute();
			if (memberRoute.isDirectWays())
				continue;
			if (firstReports.containsKey(memberRoute.getRelationId())) {
				memberRouteReport.setGraphs(firstReports.get(memberRoute.getRelationId()).getGraphs());
				for (MemberRoute ancestor : memberRoute.getPath().subList(0, memberRoute.getDepth() - 1))
					memberRoutes.get(ancestor).getGraphs().addAll(memberRouteReport.getGraphs());
			}
			else
				firstReports.put(memberRoute.getRelationId(), memberRouteReport);
		}
	}

	private void labelEndNodes(List<ReportItem> reportItems, Map<MemberRoute, MemberRouteReport> memberRoutes,
			List<AggregatedSegment> aggregatedSegments, Map<ConnectableSegment, MemberRoute> segmentOwners) {

		Map<Node, Integer> endNodeGraphs = new HashMap<Node, Integer>();
		Map<Node, MemberRoute> endNodeOwners = new HashMap<Node, MemberRoute>();
		for (int graph = 0; graph < reportItems.size(); graph++) {
			for (EndNodeDistances endNode : reportItems.get(graph).getEndNodeDistances()) {
				endNodeGraphs.put(endNode.getNode(), graph);
				endNodeOwners.put(endNode.getNode(), findOwner(aggregatedSegments.get(graph), segmentOwners,
						endNode.getNode()));
			}
		}
		for (int graph = 0; graph < reportItems.size(); graph++) {
			for (EndNodeDistances endNode : reportItems.get(graph).getEndNodeDistances()) {
				MemberRoute owner = endNodeOwners.get(endNode.getNode());
				if (owner == null)
					continue;
				endNode.setMemberRoute(memberRoutes.get(owner));
				for (NodeDistance distance : endNode.getDistances()) {
					MemberRoute distanceOwner = endNodeOwners.get(distance.getNode());
					if (distanceOwner != null && endNodeGraphs.get(distance.getNode()).intValue() != graph)
						distance.setGap(createGapLabel(owner, distanceOwner));
				}
			}
		}
	}

	private MemberRoute findOwner(AggregatedSegment aggregatedSegment,
			Map<ConnectableSegment, MemberRoute> segmentOwners, Node node) {

		for (ConnectableSegment segment : aggregatedSegment.getSegments()) {
			if (segment.containsNodes(node))
				return segmentOwners.get(segment);
		}
		return null;
	}

	private GapLabel createGapLabel(MemberRoute owner, MemberRoute distanceOwner) {

		if (owner == distanceOwner)
			return new GapLabel(true, owner.getPath(), null);
		List<MemberRoute> path = owner.getPath();
		List<MemberRoute> distancePath = distanceOwner.getPath();
		int common = 0;
		while (common < path.size() - 1 && common < distancePath.size() - 1
				&& path.get(common) == distancePath.get(common))
			common++;
		return new GapLabel(false, path.subList(common, path.size()),
				distancePath.subList(common, distancePath.size()));
	}

	private void filterDistances(Set<NodeDistance> distances) {

		int count = 0;
		for (Iterator<NodeDistance> it = distances.iterator(); it.hasNext();) {
			it.next();
			count++;
			if (count > MAX_DISTANCES) {
				it.remove();
			}
		}
	}

	private Set<NodeDistance> getDistances(List<Graph> graphs, Node distantNode) {

		Set<NodeDistance> distances = new TreeSet<NodeDistance>(NODE_DISTANCE_COMPARATOR);
		for (Graph graph : graphs) {
			Set<IntersectionNode> leaves = graph.getLeaves();

			for (IntersectionNode intersectionNode : leaves) {
				Node node = intersectionNode.getNode();
				if (distantNode != node) {
					double distance = Math.abs(LonLatMath.distance(node.getLon(), node.getLat(), distantNode.getLon(),
							distantNode.getLat()));
					distances.add(new NodeDistance(node, distance));
				}
			}

		}
		return distances;
	}

	private void initRelationRating(Report report, AnalyzerContext analyzerContext) {

		if (analyzerContext.getGraphs().isEmpty()) {
			report.setRelationRating(new RelationRating(Rating.UNKNOWN, RELATION_NO_WAYS));
		} else {
			Map<String, String> tags = analyzerContext.getRelation().getTags();
			String relationType = tags.get("type");

			RelationRating relationRating = new RelationRating(Rating.UNKNOWN, RELATION_NO_RATING);

			for (RatingJuror ratingJuror : ratingJurors) {
				if (ratingJuror.canRate(relationType, tags)) {
					relationRating = ratingJuror.getRating(analyzerContext);
					break;
				}
			}

			report.setRelationRating(relationRating);
		}
	}

}
