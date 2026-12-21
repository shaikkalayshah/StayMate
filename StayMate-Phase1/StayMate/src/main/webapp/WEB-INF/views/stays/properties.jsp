<%@ page pageEncoding="UTF-8" %>
<%@ include file="top.jspf" %>
<main class="stay container">
<section class="welcome"><div><p class="eyebrow">PGs &amp; hostels</p><h1>Better Living.<br><span>Smarter Management.</span></h1>
<p>Compare monthly rent, meals and available beds before requesting a stay.</p>
<div class="line start"><a class="go" href="#listings">Find Your Stay</a>
<a href="${base}${empty current ? '/register?role=OWNER' : home}">${empty current ? 'Manage Your Property' : 'My dashboard'} →</a></div></div>
<img src="${base}/assets/images/house.svg" alt="Illustration of a shared apartment building"></section>
<h2 id="listings">Find accommodation</h2>
<form class="tile" method="get" action="#listings">
<div class="fields"><s:field name="q" label="Property, city or locality" optional="yes" value="${param.q}"/>
<s:choices name="category" label="Accommodation" items="MEN,WOMEN,MIXED" any="All" value="${param.category}"/>
<label>Sort by<select name="sort"><option value="recent">Recently listed</option><option value="low" ${param.sort eq 'low'?'selected':''}>Lowest rent</option>
<option value="high" ${param.sort eq 'high'?'selected':''}>Highest rent</option><option value="free" ${param.sort eq 'free'?'selected':''}>Available beds</option></select></label></div>
<details><summary>Rent, sharing, food &amp; amenities</summary>
<div class="fields"><s:field name="min" label="Minimum ₹" type="number" optional="yes" value="${param.min}"/><s:field name="max" label="Maximum ₹" type="number" optional="yes" value="${param.max}"/>
<s:choices name="sharing" label="Sharing" items="1,2,3,4,5,6" any="Any" value="${param.sharing}"/>
<label>Meals<select name="food"><option value="">Any</option><option value="1" ${param.food eq '1'?'selected':''}>Provided</option><option value="0" ${param.food eq '0'?'selected':''}>Self-catering</option></select></label></div>
<div class="chips"><c:forEach items="${amenities}" var="a"><label><input type="checkbox" name="amenity" value="${a}" ${filters.contains(a)?'checked':''}> ${a}</label></c:forEach></div></details>
<div class="line start"><label><input type="checkbox" name="available" value="1" ${param.available eq '1'?'checked':''}> Available only</label>
<button>Search stays</button><a href="${base}/properties#listings">Clear</a></div></form>
<c:if test="${empty listings}"><div class="tile">No published stays match these filters.</div></c:if>
<div class="cards">
<c:forEach items="${listings}" var="p">
<article class="tile listing"><c:choose><c:when test="${empty p.cover_id}"><div class="placeholderPic">Photo not provided</div></c:when>
<c:otherwise><img loading="lazy" alt="Property exterior or room" src="${base}/photo?id=${p.cover_id}"></c:otherwise></c:choose>
<div><span class="pill">${p.free} beds available</span>
<h3><c:out value="${p.property_name}"/></h3><p><c:out value="${p.locality}"/>, <c:out value="${p.city}"/></p>
<small>${p.property_type} · ${p.accommodation_category} · ${p.food_available ? 'Meals offered' : 'Self-catering'}</small>
<p><c:out value="${p.extras}"/></p>
<p class="rate"><c:choose><c:when test="${not empty p.rent}">From ₹<fmt:formatNumber value="${p.rent}"/> / month</c:when>
<c:otherwise>Rooms not listed yet</c:otherwise></c:choose></p>
<a class="go" href="${base}/property/details?id=${p.property_id}">View details →</a></div></article>
</c:forEach></div><s:pager/>
<section class="tile"><h2>How it works</h2>
<p>Choose a stay, sign in as a resident and send your preferences. Staff can reserve a specific bed. Check your dashboard for the deadline before arriving.</p>
<details><summary>Is a request a confirmed booking?</summary>Availability can change. A bed is held after staff approval and occupied after check-in.</details>
<details><summary>How can I manage a property?</summary>Register as a property owner, add your rooms, then publish the listing. Managers see only properties assigned to them.</details>
<details><summary>How do I contact the property?</summary>Open the listing for any public contact information supplied by its owner. Demo properties are fictional.</details></section>
</main><%@ include file="../common/footer.jspf" %>
