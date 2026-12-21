<%@ page pageEncoding="UTF-8" %>
<%@ include file="base.jspf" %>
<h2>Food menu</h2><div class="line">
<a href="?tab=menu${suffix}&amp;day=${previous}">← Previous</a>
<a href="?tab=menu${suffix}">This week</a>
<a href="?tab=menu${suffix}&amp;day=${next}">Next →</a></div>
<c:if test="${not tenant}"><details class="tile"><summary>Add or change a meal</summary><%@ include file="meal.jspf" %></details>
<s:task op="publishWeek" label="Publish week" confirm="Publish all drafts for the selected week?"><input name="day" type="hidden" value="${monday}"/></s:task></c:if>
<p class="eyebrow">${monday} – ${sunday} · IST</p>
<c:forEach var="day" items="${week}">
<section class="tile ${day eq today?'todayCard':''}">
<div class="line"><h3>${day.dayOfWeek} · ${day}</h3><c:if test="${day eq today}"><span class="pill">Today</span></c:if></div>
<c:set var="found" value="${false}"/>
<c:forEach items="${items}" var="meal">
<c:if test="${meal.menu_date.toString() eq day.toString()}"><c:set var="found" value="${true}"/>
<article><div class="line"><b>${meal.meal_type} · ${meal.serving_start_time} – ${meal.serving_end_time}</b>
<span class="pill">${meal.availability_status} ${tenant?'':meal.publication_status}</span></div>
<h3><c:out value="${meal.food_items}"/></h3><p><c:out value="${meal.dietary_information}"/></p>
<c:choose><c:when test="${not tenant}">
<c:choose><c:when test="${empty meal.score}"><details><summary>Edit meal</summary><%@ include file="meal.jspf" %></details></c:when>
<c:otherwise><details><summary>Feedback · ${meal.score}/5</summary><c:forEach items="${meal.ratings}" var="rating"><p>${rating.rating}/5 · <c:out value="${rating.comments}"/></p></c:forEach></details></c:otherwise></c:choose>
</c:when><c:when test="${not empty meal.mine}">Your rating · ${meal.mine}/5</c:when>
<c:when test="${meal.served eq 1 and meal.availability_status eq 'AVAILABLE'}"><details><summary>Rate this meal</summary>
<s:task op="feedback" label="Send feedback" record="${meal.menu_id}"><input type="hidden" name="day" value="${day}"/><s:choices name="rating" label="Rating" items="5,4,3,2,1"/>
<s:field name="comments" label="Comments (optional)" optional="yes"/></s:task></details></c:when></c:choose>
</article></c:if></c:forEach>
<c:if test="${not found}"><p>No meals listed.</p></c:if></section></c:forEach>
