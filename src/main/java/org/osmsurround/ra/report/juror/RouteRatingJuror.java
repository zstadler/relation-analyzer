package org.osmsurround.ra.report.juror;

import java.util.Map;

import org.osmsurround.ra.report.Rating;
import org.osmsurround.ra.report.RelationRating;
import org.osmtools.ra.context.AnalyzerContext;
import org.springframework.stereotype.Component;

@Component
public class RouteRatingJuror extends AbstractRatingJuror {

	public RouteRatingJuror() {
		super("route");
	}

	@Override
	public boolean canRate(String type, Map<String, String> tags) {
		return super.canRate(type, tags) || "superroute".equals(type);
	}

	@Override
	public RelationRating getRating(AnalyzerContext analyzerContext) {
		if (analyzerContext.getGraphs().size() == 1) {
			return new RelationRating(Rating.OK, RELATION_IN_ONE_PIECE);
		}
		else {
			return new RelationRating(Rating.DISCONNECTED, RELATION_DISCONNECTED);
		}
	}
}
