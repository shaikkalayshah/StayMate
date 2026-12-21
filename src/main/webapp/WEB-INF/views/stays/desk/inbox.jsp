<%@ page pageEncoding="UTF-8" %>
<%@ include file="base.jspf" %>
<div class="line"><h2>Notifications · ${unread} unread</h2><c:if test="${unread gt 0}"><s:task op="mark" label="Mark all as read"/></c:if></div>
<c:forEach items="${rows}" var="n">
<section class="tile ${not n.is_read?'todayCard':''}"><div class="line"><b><c:out value="${n.title}"/></b><small>${n.sent} IST</small></div>
<p><c:out value="${n.message}"/></p>
<c:if test="${not n.is_read}"><s:task op="mark" label="Mark as read" record="${n.notification_id}" kind="quiet"/></c:if></section></c:forEach>
