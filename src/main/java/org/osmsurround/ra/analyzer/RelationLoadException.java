package org.osmsurround.ra.analyzer;

public class RelationLoadException extends RuntimeException {

	private final String errorCode;

	public RelationLoadException(String errorCode, Throwable cause) {
		super(errorCode, cause);
		this.errorCode = errorCode;
	}

	public String getErrorCode() {
		return errorCode;
	}
}
