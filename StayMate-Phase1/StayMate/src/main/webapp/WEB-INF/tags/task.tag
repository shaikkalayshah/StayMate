<%@ tag pageEncoding="UTF-8" body-content="scriptless" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ attribute name="op" required="true" %>
<%@ attribute name="label" required="true" %>
<%@ attribute name="record" %>
<%@ attribute name="confirm" %>
<%@ attribute name="kind" %>
<%@ attribute name="state" %>
<form method="post" class="action ${kind}" action="${pageContext.request.contextPath}${requestScope.home}"
 enctype="${op eq 'pay' or op eq 'complain' or op eq 'expense' ? 'multipart/form-data' : 'application/x-www-form-urlencoded'}" data-confirm="${confirm}">
<input type="hidden" name="csrf" value="${sessionScope.csrf}">
<input type="hidden" name="op" value="${op}">
<input type="hidden" name="submission" value="${requestScope.submission}">
<input type="hidden" name="desk" value="1">
<c:if test="${not empty record}"><input type="hidden" name="id" value="${record}"></c:if>
<c:if test="${not empty state}"><input type="hidden" name="state" value="${state}"></c:if>
<c:if test="${requestScope.pid gt 0}"><input type="hidden" name="propertyId" value="${requestScope.pid}"></c:if>
<jsp:doBody/>
<button type="submit" class="go">${label}</button></form>
