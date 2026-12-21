<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ attribute name="name" required="true" %>
<%@ attribute name="label" required="true" %>
<%@ attribute name="items" required="true" %>
<%@ attribute name="value" %>
<%@ attribute name="any" %>
<label>${label}<select name="${name}">
<c:if test="${not empty any}"><option value="">${any}</option></c:if>
<c:forTokens items="${items}" delims="," var="x"><option value="${x}" ${value eq x ? 'selected' : ''}>${x}</option></c:forTokens>
</select></label>
