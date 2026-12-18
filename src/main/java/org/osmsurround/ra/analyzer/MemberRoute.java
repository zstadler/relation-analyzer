package org.osmsurround.ra.analyzer;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import org.osmtools.ra.data.Member;

import com.fasterxml.jackson.annotation.JsonIgnore;

public class MemberRoute implements Serializable {

	private long relationId;
	private String name;
	private String type;
	private String role;
	private List<MemberRoute> path;
	private List<Member> members = new ArrayList<Member>();

	public MemberRoute(long relationId, String name, String type, String role, List<MemberRoute> parentPath) {
		this.relationId = relationId;
		this.name = name;
		this.type = type;
		this.role = role;
		path = new ArrayList<MemberRoute>(parentPath);
		path.add(this);
	}

	public long getRelationId() {
		return relationId;
	}

	public String getName() {
		return name;
	}

	public String getType() {
		return type;
	}

	public String getRole() {
		return role;
	}

	public boolean isDirectWays() {
		return relationId == 0;
	}

	public int getDepth() {
		return path.size();
	}

	@JsonIgnore
	public List<MemberRoute> getPath() {
		return path;
	}

	@JsonIgnore
	public List<Member> getMembers() {
		return members;
	}

	public void setMembers(List<Member> members) {
		this.members = members;
	}
}
