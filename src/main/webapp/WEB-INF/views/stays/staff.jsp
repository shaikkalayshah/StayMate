<%@ page pageEncoding="UTF-8" %>
<%@ include file="top.jspf" %>
<main class="stay shell">
<aside>
  <p class="eyebrow">${owner ? 'Owner' : 'Manager'} workspace</p>
  <a class="${tab eq 'overview' ? 'on' : ''}" href="?tab=overview<c:if test="${pid gt 0}">&amp;propertyId=${pid}</c:if>">Overview</a>
  <c:if test="${pid gt 0}">
    <c:forTokens items="rooms,requests,residents,departures,settings" delims="," var="item">
    <c:if test="${owner or item ne 'settings'}"><a class="${tab eq item ? 'on' : ''}" href="?tab=${item}&amp;propertyId=${pid}">${item eq 'rooms' ? 'Rooms & beds' : item eq 'settings' ? 'Property settings' : item eq 'departures' ? 'Check-outs' : item}</a></c:if>
    </c:forTokens>
  </c:if>
  <c:if test="${owner}"><a href="?tab=new" class="${tab eq 'new' ? 'on' : ''}">+ Add property</a></c:if>
  <s:action op="/logout" kind="quiet" label="Log out"/>
</aside>
<section class="desk">
  <div class="line"><div><p class="eyebrow">${owner ? 'Property owner' : 'Property manager'} dashboard</p>
  <h1>Welcome, <c:out value="${displayName}"/></h1></div>
  <c:if test="${not empty portfolio}"><form method="get" class="line"><label>Current property<select name="propertyId">
    <c:forEach items="${portfolio}" var="p"><option value="${p.property_id}" ${pid eq p.property_id ? 'selected' : ''}><c:out value="${p.property_name}"/></option></c:forEach></select></label>
    <button>Open</button></form></c:if></div>
  <c:choose>
    <c:when test="${tab eq 'new' or (tab eq 'settings' and pid gt 0)}"><%@ include file="settings.jspf" %></c:when>
    <c:when test="${pid eq 0}"><div class="tile"><h2>No active properties</h2>
      <c:choose><c:when test="${owner}"><p>Start with the address and house rules. You can publish once your rooms are ready.</p><a class="go" href="?tab=new">Add property</a></c:when>
      <c:otherwise>Contact the owner for a property assignment.</c:otherwise></c:choose></div></c:when>
    <c:when test="${tab eq 'overview'}"><%@ include file="overview.jspf" %></c:when>
    <c:when test="${tab eq 'rooms'}"><%@ include file="rooms.jspf" %></c:when>
    <c:otherwise><%@ include file="people.jspf" %></c:otherwise>
  </c:choose>
</section></main>
<%@ include file="../common/footer.jspf" %>
