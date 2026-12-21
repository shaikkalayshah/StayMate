<%@ page pageEncoding="UTF-8" %>
<%@ include file="top.jspf" %>
<main class="stay container">
<section class="banner"><div><p>Resident dashboard</p><h1>Welcome, <c:out value="${displayName}"/></h1>
<c:out value="${email}"/> · <c:out value="${phone}"/></div>
<s:action op="/logout" label="Log out" kind="quiet"/></section>
<div class="columns"><div>
<section class="tile"><h2>My accommodation</h2>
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
<c:if test="${q.request_status eq 'COMPLETED'}"><br>Rent due ₹${q.rent_due} · Rent credit ₹${q.rent_credit} · Deposit refund pending ₹${q.refund_due}</c:if></p></c:forEach>
</section>
<section class="tile"><h2>My requests</h2><c:if test="${empty requests}">No requests yet.</c:if>
<c:forEach var="r" items="${requests}"><article><span class="pill">${r.request_status}</span>
<h3><c:out value="${r.property_name}"/></h3>
<p>Arrival ${r.expected_check_in_date} · ${r.preferred_sharing_type} sharing</p>
<c:if test="${r.request_status eq 'APPROVED'}"><p>Reserved · <c:out value="${r.bed_number}"/> until ${r.deadline} IST</p></c:if>
<c:out value="${r.decision_reason}"/>
<c:if test="${r.request_status eq 'PENDING' or r.request_status eq 'APPROVED'}">
<s:action op="cancel" label="Cancel request" kind="quiet" confirm="Cancel this request and release any reservation?"><input type="hidden" name="request" value="${r.request_id}"/></s:action></c:if></article></c:forEach></section>
<c:if test="${not empty bills}"><section class="tile"><h2>Rent invoices</h2><c:forEach var="i" items="${bills}">
<article>${i.billing_month} · ${i.invoice_status} · Due ₹${i.outstanding_amount}<br><small><c:out value="${i.invoice_number}"/></small></article></c:forEach></section></c:if>
</div><div>
<section class="tile"><h2>Updates</h2>
<c:choose><c:when test="${empty news}">No unread messages.</c:when><c:otherwise>
<c:forEach var="n" items="${news}"><article><c:out value="${n.message}"/></article></c:forEach>
<s:action op="read" label="Mark all as read" kind="quiet"/></c:otherwise></c:choose></section>
<details class="tile"><summary>My resident profile</summary>
<c:if test="${hasAvatar}"><img width="128" alt="My profile" src="${pageContext.request.contextPath}/photo?self=1">
<s:action op="removeAvatar" label="Remove photo" kind="quiet"/></c:if>
<s:action op="avatar" label="Save photo"><label>Private profile photo (up to 5 MB)
<input type="file" name="image" accept="image/jpeg,image/png,image/webp" required></label></s:action>
<s:action op="profile" label="Save profile">
<s:field name="dob" label="Date of birth (optional)" type="date" optional="yes" value="${profile.date_of_birth}"/>
<s:choices name="occupation" items="STUDENT,EMPLOYEE,JOB_SEEKER,INTERN,OTHER" label="Occupation" value="${profile.occupation}"/>
<s:field name="organization" label="College or company (optional)" optional="yes" value="${profile.organization_name}"/>
<s:field name="address" label="Permanent address" value="${profile.permanent_address}"/>
<s:field name="contact" label="Emergency contact" value="${profile.emergency_contact_name}"/>
<s:field name="phone" label="Emergency phone" type="tel" value="${profile.emergency_contact_phone}"/>
</s:action></details>
<c:if test="${not empty history}"><section class="tile"><h2>Stay history</h2>
<c:forEach items="${history}" var="h"><article><c:out value="${h.property_name}"/> · <c:out value="${h.bed_number}"/>
<br>${h.joining_date} – <c:out value="${h.actual_checkout_date}" default="Present"/> · ${h.allocation_status}</article></c:forEach></section></c:if>
</div></div></main>
<%@ include file="../common/footer.jspf" %>
