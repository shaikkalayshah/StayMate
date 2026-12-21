<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ attribute name="name" required="true" %>
<%@ attribute name="label" required="true" %>
<%@ attribute name="value" %>
<%@ attribute name="type" %>
<%@ attribute name="optional" %>
<label>${label}<input type="${empty type ? 'text' : type}" name="${name}" value="<c:out value='${value}'/>" ${optional eq 'yes' ? '' : 'required'} ${type eq 'number' ? 'min="0" step="0.01"' : ''}></label>
