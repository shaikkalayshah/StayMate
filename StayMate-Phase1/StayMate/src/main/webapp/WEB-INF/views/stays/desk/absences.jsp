<%@ page pageEncoding="UTF-8" %>
<%@ include file="base.jspf" %>
<h2>Leave requests</h2><p>During approved leave your bed stays allocated and rent continues.</p>
<c:if test="${living}"><details class="tile"><summary>Request leave</summary>
<s:task op="absence" label="Submit leave request"><div class="fields"><s:field name="start" label="From" type="date"/>
<s:field name="end" label="Through" type="date"/><s:field name="back" label="Expected return" type="date"/></div>
<s:field name="reason" label="Reason"/><s:field name="phone" label="Contact while away (optional)" optional="yes"/></s:task></details></c:if>
<c:forEach items="${rows}" var="a"><section class="tile"><div class="line">
<h3><c:out value="${a.full_name}"/> · <c:out value="${a.bed_number}"/></h3><span class="pill ${a.leave_status}">${a.leave_status}</span></div>
<b>${a.start_date} to ${a.end_date}</b> · Expected back ${a.expected_return_date}
<p><c:out value="${a.reason}"/> <c:out value="${a.contact_number}"/></p>
<c:if test="${not empty a.decision_reason}"><p>Staff response · <c:out value="${a.decision_reason}"/></p></c:if>
<c:choose><c:when test="${tenant and a.leave_status eq 'PENDING'}"><s:task op="decideLeave" label="Cancel request" record="${a.leave_id}" state="CANCELLED"/></c:when>
<c:when test="${not tenant and a.leave_status eq 'PENDING'}">
<s:task op="decideLeave" label="Save decision" record="${a.leave_id}">
<div class="fields"><s:choices name="state" label="Decision" items="APPROVED,REJECTED"/><s:field name="reason" label="Reason (required if rejecting)" optional="yes"/></div>
</s:task></c:when>
<c:when test="${not tenant and a.leave_status eq 'APPROVED'}"><s:task op="decideLeave" label="Mark returned" record="${a.leave_id}" state="COMPLETED"/></c:when></c:choose>
</section></c:forEach>
