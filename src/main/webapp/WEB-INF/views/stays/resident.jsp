<%@ page pageEncoding="UTF-8" %>
<%@ include file="top.jspf" %>
<main class="stay shell"><aside aria-label="Workspace navigation"><p class="eyebrow">Resident workspace</p>
<a class="${tab eq 'overview'?'on':''}" href="?tab=overview">Dashboard</a>
<%@ include file="extras.jspf" %>
<s:action op="/logout" label="Log out" kind="quiet"/></aside>
<section class="desk" id="content" tabindex="-1"><div class="line"><div><p class="eyebrow">Resident dashboard</p>
<h1>Welcome, <c:out value="${displayName}"/></h1></div><a href="?tab=inbox">Updates · ${unread}</a></div>
<c:choose><c:when test="${section}"><%@ include file="section.jspf" %></c:when>
<c:otherwise>
<c:if test="${tab eq 'overview'}">
<section class="banner"><div><p>${living?'Your current stay':'Your next stay'}</p>
<h2><c:out value="${living?history[0].property_name:'Explore available rooms'}"/></h2>
<c:if test="${living}">Room <c:out value="${history[0].room_number}"/> · Bed <c:out value="${history[0].bed_number}"/></c:if></div>
<a href="${living?'?tab=stay':pageContext.request.contextPath.concat('/properties')}">${living?'My stay & checkout':'Find a stay'} →</a></section>
<div class="metrics">
<div>Outstanding rent<strong>₹${money.balance}</strong><a href="?tab=rent">Invoices &amp; pay →</a></div>
<div>Next due<strong class="compact"><c:out value="${money.due}" default="All clear"/></strong><a href="?tab=payments">Receipts →</a></div>
<div>${living?'Deposit held':'Refund pending'}<strong>₹${living?held:refunds}</strong><a href="?tab=deposits">Ledger →</a></div>
<div>Open complaints<strong>${openTickets}</strong><a href="?tab=complaints">${living?'Get help':'History'} →</a></div></div>
<c:if test="${not empty lastPayment}"><p class="mt-3">Latest payment · ₹${lastPayment.amount} · ${lastPayment.verification_status}</p></c:if>
<c:if test="${living}"><div class="links"><a href="?tab=complaints">Raise complaint</a><a href="?tab=menu">Food menu</a><a href="?tab=absences">Request leave</a><a href="?tab=visits">Visitor entry</a></div></c:if>
</c:if>
<div class="columns"><div><section class="tile"><h2>My accommodation</h2>
<c:set var="a" value="${history[0]}"/>
<c:choose><c:when test="${not empty a.active_bed}">
<h3><c:out value="${a.property_name}"/></h3><p>Room <c:out value="${a.room_number}"/> · Bed <c:out value="${a.bed_number}"/></p>
<p>From ${a.joining_date} · Monthly rent ₹${a.agreed_monthly_rent} · Deposit agreed ₹${a.agreed_security_deposit}</p>
<p>House rules · <c:out value="${a.house_rules}"/></p>
<c:if test="${a.allocation_status eq 'ACTIVE'}"><details><summary>Request check-out</summary>
<p>Notice period · ${a.notice_period_days} days</p>
<s:action op="leave" label="Submit request"><s:field name="departure" label="Expected departure" type="date"/>
<s:field name="reason" label="Reason"/></s:action></details></c:if>
</c:when><c:otherwise><p>You have no active bed allocation.</p><a class="go" href="${base}/properties">Find your stay →</a></c:otherwise></c:choose>
<c:forEach var="q" items="${exits}"><p>Check-out · ${q.requested_checkout_date} · ${q.request_status}<br><c:out value="${q.decision_reason}"/>
<c:if test="${q.request_status eq 'COMPLETED'}"><br>Rent at checkout ₹${q.rent_due} · Rent credit ₹${q.rent_credit} · Deposit refund pending ₹${q.refund_due}</c:if></p></c:forEach>
</section>
<section class="tile"><h2>My requests</h2><c:if test="${empty requests}">No requests yet.</c:if>
<c:forEach var="r" items="${requests}"><article><span class="pill">${r.request_status}</span>
<h3><c:out value="${r.property_name}"/></h3>
<p>Arrival ${r.expected_check_in_date} · ${r.preferred_sharing_type} sharing</p>
<c:if test="${r.request_status eq 'APPROVED'}"><p>Reserved · <c:out value="${r.bed_number}"/> until ${r.deadline} IST</p></c:if>
<c:out value="${r.decision_reason}"/>
<c:if test="${r.request_status eq 'PENDING' or r.request_status eq 'APPROVED'}">
<s:action op="cancel" label="Cancel request" kind="quiet" confirm="Cancel this request and release any reservation?"><input type="hidden" name="request" value="${r.request_id}"/></s:action></c:if></article></c:forEach></section>
</div><div>
<c:if test="${living and tab eq 'overview'}">
<section class="tile"><h2>Today’s meals</h2><c:if test="${empty todayMeals}">No meals published for today.</c:if>
<c:forEach items="${todayMeals}" var="meal"><article><b>${meal.meal_type} · ${meal.serving_start_time}</b><br><c:out value="${meal.food_items}"/></article></c:forEach>
<p><a href="?tab=menu">Full week →</a></p></section>
<section class="tile"><h2>Property news</h2><c:if test="${empty headlines}">No current announcements.</c:if>
<c:forEach items="${headlines}" var="newsItem"><article><c:out value="${newsItem.title}"/> · ${newsItem.priority}</article></c:forEach>
<p><a href="?tab=notices">View announcements →</a></p></section>
<c:if test="${not empty upcoming}"><section class="tile">Leave · ${upcoming.start_date} to ${upcoming.end_date} · ${upcoming.leave_status}</section></c:if></c:if>
<c:if test="${not empty history}"><section class="tile"><h2>Stay history</h2>
<c:forEach items="${history}" var="h"><article><c:out value="${h.property_name}"/> · <c:out value="${h.bed_number}"/>
<br>${h.joining_date} – <c:out value="${h.actual_checkout_date}" default="Present"/> · ${h.allocation_status}</article></c:forEach></section></c:if>
</div></div></c:otherwise></c:choose></section></main>
<%@ include file="../common/footer.jspf" %>