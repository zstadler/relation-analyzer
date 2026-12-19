package org.osmsurround.ra.report;

import java.util.List;

import org.osmsurround.ra.analyzer.MemberRoute;

public class GapLabel {

	private boolean inside;
	private List<MemberRoute> first;
	private List<MemberRoute> second;

	public GapLabel(boolean inside, List<MemberRoute> first, List<MemberRoute> second) {
		this.inside = inside;
		this.first = first;
		this.second = second;
	}

	public boolean isInside() {
		return inside;
	}

	public List<MemberRoute> getFirst() {
		return first;
	}

	public List<MemberRoute> getSecond() {
		return second;
	}
}
