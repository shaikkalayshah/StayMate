<%@ tag pageEncoding="UTF-8" body-content="scriptless" %>
<%@ attribute name="op" required="true" %>
<%@ attribute name="label" required="true" %>
<%@ attribute name="confirm" %>
<%@ attribute name="kind" %>
<form method="post" class="action ${kind}" action="${pageContext.request.contextPath}${op eq '/logout' ? '/logout' : requestScope.home}" enctype="${(op eq 'upload' or op eq 'avatar') ? 'multipart/form-data' : 'application/x-www-form-urlencoded'}" data-confirm="${confirm}">
<input type="hidden" name="csrf" value="${sessionScope.csrf}">
<input type="hidden" name="op" value="${op}">
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:if test="${requestScope.pid gt 0}"><input type="hidden" name="propertyId" value="${requestScope.pid}"></c:if>
<jsp:doBody/>
<button type="submit" class="go">${label}</button>
</form>
