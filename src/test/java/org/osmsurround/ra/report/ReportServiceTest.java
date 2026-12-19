package org.osmsurround.ra.report;

import static org.junit.Assert.*;

import java.util.List;
import java.util.Locale;

import org.junit.Test;
import org.osmsurround.ra.TestBase;
import org.osmsurround.ra.TestUtils;
import org.osmsurround.ra.analyzer.AnalyzerService;
import org.osmsurround.ra.analyzer.MemberRoute;
import org.osmtools.ra.context.AnalyzerContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.client.RestTemplate;

public class ReportServiceTest extends TestBase {

	@Autowired
	private ReportService reportService;
	@Autowired
	private AnalyzerService analyzerService;
	@Autowired
	private RestTemplate restTemplate;

	private Report generateRouteRelationReport(long relationId) {
		TestUtils.prepareRestTemplateForRouteRelation(restTemplate, relationId);
		return reportService.generateReport(analyzerService.analyzeRelation(relationId, false));
	}

	private String describePath(List<MemberRoute> path) {
		StringBuilder sb = new StringBuilder();
		for (MemberRoute memberRoute : path) {
			if (sb.length() > 0)
				sb.append(" > ");
			sb.append(memberRoute.isDirectWays() ? "Direct ways" : String.valueOf(memberRoute.getRelationId()));
		}
		return sb.toString();
	}

	private String describeMemberRoutes(Report report) {
		StringBuilder sb = new StringBuilder();
		for (MemberRouteReport memberRoute : report.getMemberRoutes())
			sb.append(String.format(Locale.US, "%d %s %.3f %s %s%s\n", memberRoute.getIndex(),
					describePath(memberRoute.getMemberRoute().getPath()), memberRoute.getLength(),
					memberRoute.getRating(), memberRoute.getGraphs(), memberRoute.isBridged() ? " bridged" : ""));
		return sb.toString();
	}

	private String describeReportItems(Report report) {
		StringBuilder sb = new StringBuilder();
		int graph = 0;
		for (ReportItem reportItem : report.getReportItems()) {
			sb.append(String.format(Locale.US, "Graph %d (%.3f)\n", ++graph, reportItem.getLength()));
			for (EndNodeDistances endNode : reportItem.getEndNodeDistances()) {
				sb.append("  End Node Id: ").append(endNode.getNode().getId()).append(" #")
						.append(endNode.getMemberRoute().getIndex()).append("\n");
				for (NodeDistance distanceNode : endNode.getDistances()) {
					sb.append(String.format(Locale.US, "    %d (%.3f)", distanceNode.getNode().getId(),
							distanceNode.getDistance()));
					GapLabel gap = distanceNode.getGap();
					if (gap != null && gap.isInside())
						sb.append(" inside ").append(describePath(gap.getFirst()));
					else if (gap != null)
						sb.append(" between ").append(describePath(gap.getFirst())).append(" and ")
								.append(describePath(gap.getSecond()));
					sb.append("\n");
				}
			}
		}
		return sb.toString();
	}

	@Test
	public void testGenerateReport() throws Exception {

		AnalyzerContext analyzerContext = helperService.createGraphContext(TestUtils.RELATION_959757_LINE_10);

		Report report = reportService.generateReport(analyzerContext);
		assertNotNull(report);
		assertNotNull(report.getRelationRating());
		assertNotNull(report.getRelationInfo());
		assertNotNull(report.getReportItems());

		assertEquals(1, report.getReportItems().size());

		ReportItem reportItem = report.getReportItems().get(0);

		assertEquals(2, reportItem.getEndNodeDistances().size());

		assertEquals(17.732, report.getRelationInfo().getLength(), 0.001);
	}

	@Test
	public void testGenerateReportIgnorePlatforms() throws Exception {
		AnalyzerContext analyzerContext = helperService.createGraphContext(TestUtils.RELATION_5504331_EP_EXPRESS);
		Report report = reportService.generateReport(analyzerContext);
		assertEquals(1, report.getReportItems().size());
		assertEquals(2.345, report.getRelationInfo().getLength(), 0.001);
	}

	@Test
	public void testGenerateReportIgnoreHighwayPlatforms() throws Exception {
		AnalyzerContext analyzerContext = helperService.createGraphContext(TestUtils.RELATION_2807115_TRAM_15);
		Report report = reportService.generateReport(analyzerContext);
		assertEquals(1, report.getReportItems().size());
	}

	@Test
	public void testGenerateReportIgnoreConnectedPlatforms() throws Exception {
		AnalyzerContext analyzerContext = helperService.createGraphContext(TestUtils.RELATION_1903644_FERRY_F2);
		Report report = reportService.generateReport(analyzerContext);
		assertEquals(1, report.getReportItems().size());
		assertEquals(0.380, report.getRelationInfo().getLength(), 0.001);
	}

	@Test
	public void testGenerateReportDisconnected() throws Exception {
		AnalyzerContext analyzerContext = helperService.createGraphContext(TestUtils.RELATION_11118267_DISCONNECTED);
		Report report = reportService.generateReport(analyzerContext);
		assertEquals(Rating.DISCONNECTED, report.getRelationRating().getRating());
		StringBuilder sb = new StringBuilder();
		int graph = 0;
		for (ReportItem reportItem : report.getReportItems()) {
			sb.append(String.format(Locale.US, "Graph %d (%.3f)\n", ++graph, reportItem.getLength()));
			for (EndNodeDistances endNode : reportItem.getEndNodeDistances()) {
				sb.append("  End Node Id: ").append(endNode.getNode().getId()).append("\n    Closest Nodes:");
				for (NodeDistance distanceNode : endNode.getDistances())
					sb.append(String.format(Locale.US, " %d (%.3f)", distanceNode.getNode().getId(),
							distanceNode.getDistance()));
				sb.append("\n");
			}
		}
		assertEquals("Graph 1 (1.061)\n"
				+ "  End Node Id: 13262556668\n    Closest Nodes: 4449137431 (0.040) 13188951698 (0.580) 1473008299 (0.588)\n"
				+ "  End Node Id: 863095540\n    Closest Nodes: 13262556668 (0.628) 4449137431 (0.641) 13188951698 (1.172)\n"
				+ "Graph 2 (1.585)\n"
				+ "  End Node Id: 13749130774\n    Closest Nodes: 13188951698 (0.513) 1473008299 (0.518) 13262556668 (0.670)\n"
				+ "  End Node Id: 3027726878\n    Closest Nodes: 1473008299 (0.845) 13188951698 (0.852) 13749130774 (0.989)\n"
				+ "  End Node Id: 1473008299\n    Closest Nodes: 13188951698 (0.009) 13749130774 (0.518) 4449137431 (0.560)\n"
				+ "Graph 3 (0.820)\n"
				+ "  End Node Id: 4449137431\n    Closest Nodes: 13262556668 (0.040) 13188951698 (0.552) 1473008299 (0.560)\n"
				+ "  End Node Id: 13188951698\n    Closest Nodes: 1473008299 (0.009) 13749130774 (0.513) 4449137431 (0.552)\n",
				sb.toString());
	}

	@Test
	public void testGenerateReportSuperRouteWithDirectWays() throws Exception {
		Report report = generateRouteRelationReport(TestUtils.RELATION_2206001_RHONE_SKATE);
		assertEquals(Rating.DISCONNECTED, report.getRelationRating().getRating());
		assertEquals("1 Direct ways 0.451 OK [1]\n"
				+ "2 1837059 33.678 DISCONNECTED [1] bridged\n"
				+ "3 1813327 3.264 DISCONNECTED [2, 3]\n", describeMemberRoutes(report));
		String reportItems = describeReportItems(report);
		assertTrue(reportItems.startsWith("Graph 1 (34.130)\n  End Node Id: 1683213705 #2\n"));
		assertTrue(reportItems.endsWith("Graph 2 (3.140)\n"
				+ "  End Node Id: 414665959 #3\n"
				+ "    3076357378 (0.352) inside 1813327\n"
				+ "    279864986 (0.359) inside 1813327\n"
				+ "    565614117 (2.642)\n"
				+ "  End Node Id: 565614117 #3\n"
				+ "    414665959 (2.642)\n"
				+ "    279864986 (2.951) inside 1813327\n"
				+ "    3076357378 (2.977) inside 1813327\n"
				+ "Graph 3 (0.124)\n"
				+ "  End Node Id: 279864986 #3\n"
				+ "    3076357378 (0.085)\n"
				+ "    414665959 (0.359) inside 1813327\n"
				+ "    565614117 (2.951) inside 1813327\n"
				+ "  End Node Id: 3076357378 #3\n"
				+ "    279864986 (0.085)\n"
				+ "    414665959 (0.352) inside 1813327\n"
				+ "    565614117 (2.977) inside 1813327\n"));
	}

	@Test
	public void testGenerateReportRouteWithGapBetweenMembers() throws Exception {
		Report report = generateRouteRelationReport(TestUtils.RELATION_19598237_ISRAEL_BIKE_TRAIL);
		assertEquals(Rating.DISCONNECTED, report.getRelationRating().getRating());
		String memberRoutes = describeMemberRoutes(report);
		assertTrue(memberRoutes.contains("\n6 10477887 35.134 OK [1]\n7 7964494 52.259 OK [2]\n"));
		assertFalse(memberRoutes.contains("DISCONNECTED"));
		assertEquals("Graph 1 (175.458)\n"
				+ "  End Node Id: 10733269702 #6\n"
				+ "    7257579406 (57.924) between 10477887 and 7964494\n"
				+ "    3250938939 (59.864)\n"
				+ "    1368804807 (159.917) between 10477887 and 3153811\n"
				+ "  End Node Id: 3250938939 #1\n"
				+ "    7257579406 (56.546) between 19400157 and 7964494\n"
				+ "    10733269702 (59.864)\n"
				+ "    1368804807 (198.972) between 19400157 and 3153811\n"
				+ "Graph 2 (343.371)\n"
				+ "  End Node Id: 7257579406 #7\n"
				+ "    3250938939 (56.546) between 7964494 and 19400157\n"
				+ "    10733269702 (57.924) between 7964494 and 10477887\n"
				+ "    1368804807 (146.003)\n"
				+ "  End Node Id: 1368804807 #15\n"
				+ "    7257579406 (146.003)\n"
				+ "    10733269702 (159.917) between 3153811 and 10477887\n"
				+ "    3250938939 (198.972) between 3153811 and 19400157\n", describeReportItems(report));
	}

	@Test
	public void testGenerateReportNestedSuperRoute() throws Exception {
		Report report = generateRouteRelationReport(TestUtils.RELATION_14102853_CONTEMPLATIO);
		assertEquals("1 14102852 33.128 DISCONNECTED [1, 2]\n"
				+ "2 14102852 > 14102851 3.864 OK [1]\n"
				+ "3 14102852 > 15081659 17.098 OK [1]\n"
				+ "4 14102852 > 17859075 12.166 DISCONNECTED [1, 2]\n", describeMemberRoutes(report));
		String reportItems = describeReportItems(report);
		assertTrue(reportItems.contains("  End Node Id: 5809758996 #2\n"
				+ "    295809114 (13.346)\n"
				+ "    307105298 (13.490) between 14102851 and 17859075\n"));
		assertTrue(reportItems.contains("  End Node Id: 295809114 #4\n"
				+ "    307105298 (0.517) inside 14102852 > 17859075\n"));
	}

	@Test
	public void testGenerateReportCycleAndSharedMemberRoute() throws Exception {
		Report report = generateRouteRelationReport(TestUtils.RELATION_900001_CYCLE);
		assertEquals(Rating.OK, report.getRelationRating().getRating());
		assertEquals("1 900002 0.221 OK [1]\n"
				+ "2 900003 0.331 OK [1]\n"
				+ "3 900003 > 900002 0.221 OK [1]\n"
				+ "4 900003 > 900004 0.110 OK [1]\n"
				+ "5 900003 > 900001 0.000 UNKNOWN []\n", describeMemberRoutes(report));
	}
}
