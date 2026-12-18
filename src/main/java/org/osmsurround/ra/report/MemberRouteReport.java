package org.osmsurround.ra.report;

import java.util.SortedSet;
import java.util.TreeSet;

import org.osmsurround.ra.analyzer.MemberRoute;

public class MemberRouteReport {

	private MemberRoute memberRoute;
	private int index;
	private double length;
	private Rating rating;
	private SortedSet<Integer> graphs = new TreeSet<Integer>();

	public MemberRouteReport(MemberRoute memberRoute, int index, double length, Rating rating) {
		this.memberRoute = memberRoute;
		this.index = index;
		this.length = length;
		this.rating = rating;
	}

	public MemberRoute getMemberRoute() {
		return memberRoute;
	}

	public int getIndex() {
		return index;
	}

	public double getLength() {
		return length;
	}

	public Rating getRating() {
		return rating;
	}

	public SortedSet<Integer> getGraphs() {
		return graphs;
	}

	void setGraphs(SortedSet<Integer> graphs) {
		this.graphs = graphs;
	}

	public boolean isBridged() {
		return rating == Rating.DISCONNECTED && graphs.size() == 1;
	}
}
