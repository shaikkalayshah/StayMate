<%@ page pageEncoding="UTF-8" %>
<%@ include file="base.jspf" %>
<h2>Visitor register</h2>
<c:if test="${not empty policy}"><p>Entry hours · ${policy.visitor_start_time} to ${policy.visitor_end_time} IST</p></c:if>
<c:if test="${living or not empty persons}"><details class="tile"><summary>${tenant?'Request visitor entry':'Register a visitor'}</summary>
<s:task op="visit" label="${tenant?'Request visit':'Register approved visit'}">
<c:if test="${not tenant}"><label>Resident<select name="person"><c:forEach items="${persons}" var="p"><option value="${p.user_id}"><c:out value="${p.full_name}"/> · <c:out value="${p.bed_number}"/></option></c:forEach></select></label></c:if>
<div class="fields"><s:field name="visitor" label="Visitor name"/><s:field name="phone" label="Phone (optional)" optional="yes"/>
<s:field name="arrival" label="Expected arrival (IST)" type="datetime-local"/></div><s:field name="purpose" label="Purpose"/></s:task></details></c:if>
<c:forEach items="${rows}" var="v"><section class="tile">
<div class="line"><h3><c:out value="${v.visitor_name}"/> → <c:out value="${v.full_name}"/></h3><span class="pill ${v.visitor_status}">${v.visitor_status}</span></div>
<p>Expected ${v.expected_arrival} IST · <c:out value="${v.visit_purpose}"/> · <c:out value="${v.visitor_phone}"/></p>
<c:if test="${not empty v.entered}"><p>Arrival ${v.entered} · Departure <c:out value="${v.departed}" default="On site"/> (IST)</p></c:if>
<div class="line start">
<c:if test="${not tenant}">
<c:if test="${v.visitor_status eq 'REQUESTED'}">
<s:task op="visitorState" label="Approve" record="${v.visitor_id}" state="APPROVED"/>
<s:task op="visitorState" label="Reject" record="${v.visitor_id}" state="REJECTED" kind="quiet"/></c:if>
<c:if test="${v.visitor_status eq 'APPROVED'}"><s:task op="visitorState" label="Check in" record="${v.visitor_id}" state="CHECKED_IN"/></c:if>
<c:if test="${v.visitor_status eq 'CHECKED_IN'}"><s:task op="visitorState" label="Check out" record="${v.visitor_id}" state="CHECKED_OUT"/></c:if>
</c:if>
<c:if test="${v.visitor_status eq 'APPROVED' or tenant and v.visitor_status eq 'REQUESTED'}"><s:task op="visitorState" label="Cancel visit" record="${v.visitor_id}" state="CANCELLED" kind="quiet"/></c:if></div>
</section></c:forEach>
