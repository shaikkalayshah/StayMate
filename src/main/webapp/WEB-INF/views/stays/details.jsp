<%@ page pageEncoding="UTF-8" %>
<%@ include file="top.jspf" %>
<main class="stay container">
<a href="${base}/properties#listings">← Back to listings</a>
<section class="tile">
<p class="eyebrow">${prop.property_type} · ${prop.accommodation_category}</p>
<h1><c:out value="${prop.property_name}"/></h1>
<p><c:out value="${prop.address_line}"/>, <c:out value="${prop.locality}"/>, <c:out value="${prop.city}"/>, <c:out value="${prop.state}"/> <c:out value="${prop.pin_code}"/></p>
<div class="gallery"><c:forEach items="${photos}" var="im">
<a href="${base}/photo?id=${im.image_id}"><img loading="lazy" src="${base}/photo?id=${im.image_id}" alt="Open full property photo"></a></c:forEach></div>
<p><c:out value="${prop.description}"/></p>
<div class="chips"><span class="pill">${prop.food_available ? 'Food available' : 'Self-catering'}</span>
<c:forEach items="${extras}" var="a"><span class="pill"><c:out value="${a}"/></span></c:forEach></div>
</section>
<div class="columns"><section class="tile">
<h2>Room options</h2>
<c:if test="${empty options}">No active rooms.</c:if>
<c:forEach items="${options}" var="o"><article><b>${o.capacity} sharing · ${o.ac_available ? 'AC' : 'Non-AC'} · ${o.free} available</b>
<p>₹${o.monthly_rent} / month · Deposit ₹${o.security_deposit} · ${o.attached_bathroom ? 'Attached' : 'Shared'} bathroom</p></article></c:forEach>
<h3>House rules</h3><p><c:out value="${prop.house_rules}" default="Ask the property team."/></p>
<h3>Arrival</h3><p>Check-in ${prop.check_in_time} · Check-out ${prop.check_out_time}<br><c:out value="${prop.check_in_requirements}"/></p>
<h3>Public contact</h3><p><c:out value="${prop.contact_phone}"/> <c:out value="${prop.contact_email}"/>
<c:if test="${empty prop.contact_phone and empty prop.contact_email}">No public contact supplied.</c:if></p>
</section>
<section class="tile"><h2>Request accommodation</h2>
<c:choose><c:when test="${empty current}"><a class="go" href="${base}/login">Log in to request a stay</a></c:when>
<c:when test="${role ne 'RESIDENT'}">Only residents may submit requests.</c:when>
<c:when test="${empty options}">Check again when rooms are listed.</c:when>
<c:otherwise>
<s:action op="apply" label="Request accommodation">
<input type="hidden" name="listing" value="${prop.property_id}">
<label>Preferred sharing<select name="sharing"><c:forEach items="${shares}" var="option"><option value="${option.capacity}">${option.capacity} sharing</option></c:forEach></select></label>
<s:field name="arrival" label="Expected check-in" type="date" value="${today}"/>
<s:field name="duration" label="Duration (e.g. 6 months)"/>
<div class="fields"><s:field name="minRent" label="Minimum rent (₹)" type="number" value="0"/><s:field name="maxRent" label="Maximum rent (₹)" type="number" value="${options[0].monthly_rent}"/></div>
<label>Optional message<textarea name="message" maxlength="1000"></textarea></label></s:action></c:otherwise></c:choose></section></div></main>
<%@ include file="../common/footer.jspf" %>
