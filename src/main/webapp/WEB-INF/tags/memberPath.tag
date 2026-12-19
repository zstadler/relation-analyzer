<%@ tag pageEncoding="UTF-8" body-content="empty" trimDirectiveWhitespaces="true" %>
<%@ attribute name="path" required="true" type="java.util.List" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<c:forEach items="${path}" var="memberRoute" varStatus="status"><c:if test="${not status.first}"> &rsaquo; </c:if><c:choose><c:when test="${memberRoute.directWays}"><spring:message code="label.direct.ways" /></c:when><c:when test="${not empty memberRoute.name}"><spring:escapeBody>${memberRoute.name}</spring:escapeBody></c:when><c:otherwise>${memberRoute.relationId}</c:otherwise></c:choose></c:forEach>
