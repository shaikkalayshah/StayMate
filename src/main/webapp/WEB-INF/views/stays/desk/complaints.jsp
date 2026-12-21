<%@ page pageEncoding="UTF-8" %>
<%@ include file="base.jspf" %>
<h2>Maintenance complaints</h2><p class="alertline">This inbox is for routine requests. For emergencies, contact local emergency services directly.</p>
<c:if test="${living}"><details class="tile"><summary>Raise complaint</summary>
<s:task op="complain" label="Submit complaint"><s:field name="title" label="Title"/>
<div class="fields"><s:choices name="category" label="Category" items="${categories}"/><s:choices name="priority" label="Priority" items="LOW,MEDIUM,HIGH,URGENT" value="MEDIUM"/></div>
<label>Description<textarea required maxlength="2000" name="description"></textarea></label><s:image/></s:task></details></c:if>
<%@ include file="filter.jspf" %>
<c:forEach items="${rows}" var="t"><section class="tile">
<div class="line"><h3>#${t.complaint_id} · <c:out value="${t.title}"/></h3><span class="pill ${t.complaint_status}">${t.complaint_status}</span></div>
<p><c:out value="${t.full_name}"/> · Room <c:out value="${t.room_number}"/> · ${t.category} · ${t.priority}</p>
<p class="copy"><c:out value="${t.description}"/></p>
<c:if test="${not empty t.attachment_path}"><a target="_blank" rel="noopener" href="?tab=complaints${suffix}&amp;image=complaint&amp;id=${t.complaint_id}">Photo ↗</a></c:if>
<p>Assigned to <c:out value="${t.responsible}" default="property team"/> <c:if test="${not empty t.resolution_rating}"> · Rated ${t.resolution_rating}/5</c:if></p>
<c:if test="${not empty t.resolution_notes}"><p>Resolution · <c:out value="${t.resolution_notes}"/></p></c:if>
<details><summary>History · ${t.updates.size()}</summary>
<c:forEach items="${t.updates}" var="log"><article><small>${log.logged} IST · <c:out value="${log.full_name}"/> · <c:out value="${log.new_status}"/></small>
<p><c:out value="${log.comment}"/></p></article></c:forEach></details>
<c:if test="${t.complaint_status ne 'CLOSED'}">
<c:choose><c:when test="${tenant and living and t.property_id eq history[0].property_id}">
<details><summary>Add comment</summary><s:task op="reply" label="Send" record="${t.complaint_id}"><s:field name="note" label="Follow-up"/></s:task></details>
<c:if test="${t.complaint_status eq 'RESOLVED'}">
<s:task op="rate" label="Confirm resolution" record="${t.complaint_id}"><s:choices name="rating" label="Rate the resolution" items="5,4,3,2,1"/><s:field name="note" label="Optional comment" optional="yes"/></s:task>
<c:if test="${t.eligible eq 1}"><details><summary>Reopen within seven days</summary>
<s:task op="reopen" label="Reopen" record="${t.complaint_id}"><s:field name="note" label="What is still wrong?"/></s:task></details></c:if></c:if>
</c:when><c:when test="${not tenant and t.complaint_status ne 'RESOLVED'}">
<details><summary>Assign or update</summary><s:task op="updateTicket" label="Save update" record="${t.complaint_id}">
<div class="fields"><label>Responsible staff<select name="staff"><c:forEach items="${team}" var="staff"><option value="${staff.user_id}" ${staff.user_id eq t.assigned_to?'selected':''}><c:out value="${staff.full_name}"/></option></c:forEach></select></label>
<s:choices name="state" label="Status" items="ASSIGNED,IN_PROGRESS,RESOLVED" value="${t.complaint_status}"/></div>
<s:field name="note" label="Update or resolution notes"/></s:task></details></c:when></c:choose></c:if></section></c:forEach>
