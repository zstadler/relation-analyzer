package org.osmsurround.ra.analyzer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.osmtools.ra.data.Member;
import org.osmtools.ra.data.Relation;
import org.osmtools.ra.data.Way;

public class RouteRelation extends Relation {

	private List<MemberRoute> memberRoutes = new ArrayList<MemberRoute>();
	private Map<Long, MemberRoute> wayOwners = new HashMap<Long, MemberRoute>();

	public RouteRelation(Relation relation) {
		super(relation.getRelationId(), new ArrayList<Member>(), relation.getTimestamp(), relation.getUser(),
				relation.getTags());
	}

	public List<MemberRoute> getMemberRoutes() {
		return memberRoutes;
	}

	public MemberRoute getOwner(Way way) {
		return way == null ? null : wayOwners.get(way.getId());
	}

	void addMemberRoute(MemberRoute memberRoute) {
		memberRoutes.add(memberRoute);
	}

	void addMembers(List<Member> members, MemberRoute owner) {
		getMembers().addAll(members);
		for (Member member : members) {
			if (member.getWay() != null && !wayOwners.containsKey(member.getWay().getId()))
				wayOwners.put(member.getWay().getId(), owner);
		}
	}
}
