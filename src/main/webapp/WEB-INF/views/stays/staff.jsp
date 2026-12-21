<%@ page pageEncoding="UTF-8" %>
<%@ include file="top.jspf" %>
<main class="stay shell">
<aside aria-label="Workspace navigation">
  <p class="eyebrow">${owner ? 'Owner' : 'Manager'} workspace</p>
  <a class="${tab eq 'overview' ? 'on' : ''}" href="?tab=overview<c:if test="${pid gt 0}">&amp;propertyId=${pid}</c:if>">Overview</a>
  <c:if test="${pid gt 0}">
    <c:if test="${owner}"><a href="?tab=reports&amp;propertyId=${pid}" class="${tab eq 'reports'?'on':''}">Reports</a></c:if>
    <c:forTokens items="rooms,requests,residents,departures,settings" delims="," var="item">
    <c:if test="${owner or item ne 'settings'}"><a class="${tab eq item ? 'on' : ''}" href="?tab=${item}&amp;propertyId=${pid}">${item eq 'rooms' ? 'Rooms & beds' : item eq 'settings' ? 'Property settings' : item eq 'departures' ? 'Check-outs' : item}</a></c:if>
    </c:forTokens>
    <%@ include file="extras.jspf" %>
  </c:if>
  <c:if test="${owner}"><a href="?tab=new" class="${tab eq 'new' ? 'on' : ''}">Add property</a></c:if>
  <s:action op="/logout" kind="quiet" label="Log out"/>
</aside>
<section class="desk" id="content" tabindex="-1">
<div class="deskHeading"><div><p class="eyebrow">${owner ? 'Owner' : 'Manager'} workspace</p>
<h1>${tab eq 'reports'?'Reports':tab eq 'overview'?'Overview':tab eq 'new'?'Add property':'Property dashboard'}</h1></div>
<c:if test="${not empty portfolio and tab ne 'reports' and tab ne 'new'}">
<form method="get" class="propertySelect"><input type="hidden" name="tab" value="${tab}">
<c:if test="${customRange}"><input type="hidden" name="from" value="${from}"><input type="hidden" name="to" value="${to}"></c:if>
<label><span class="visually-hidden">Current property</span><select name="propertyId">
<c:forEach items="${portfolio}" var="p"><option value="${p.property_id}" ${pid eq p.property_id ? 'selected' : ''}><c:out value="${p.property_name}"/></option></c:forEach></select></label>
<button>Open</button></form></c:if></div>
  <c:choose>
    <c:when test="${tab eq 'new' or (tab eq 'settings' and pid gt 0)}"><%@ include file="settings.jspf" %></c:when>
    <c:when test="${pid eq 0}"><div class="tile"><h2>No active properties</h2>
      <c:choose><c:when test="${owner}"><p>Start with the address and house rules. You can publish once your rooms are ready.</p><a class="go" href="?tab=new">Add property</a></c:when>
      <c:otherwise>Contact the owner for a property assignment.</c:otherwise></c:choose></div></c:when>
    <c:when test="${tab eq 'overview'}"><%@ include file="overview.jspf" %></c:when>
    <c:when test="${tab eq 'reports' and owner}"><jsp:include page="reports.jsp"/></c:when>
    <c:when test="${section}"><p class="propertyHint"><c:out value="${prop.property_name}"/> · <c:out value="${prop.city}"/></p><%@ include file="section.jspf" %></c:when>
    <c:when test="${tab eq 'rooms'}"><%@ include file="rooms.jspf" %></c:when>
    <c:otherwise><%@ include file="people.jspf" %></c:otherwise>
  </c:choose>
</section></main>
<%@ include file="../common/footer.jspf" %>
