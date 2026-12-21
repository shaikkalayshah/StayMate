<%@ page pageEncoding="UTF-8" %>
<%@ include file="base.jspf" %>
<h2>Security deposits</h2><p>Deposit transactions are tracked separately from rent. Record a refund only after returning the money.</p>
<c:forEach items="${rows}" var="a"><section class="tile">
<div class="line"><h3><c:out value="${a.full_name}"/> · <c:out value="${a.property_name}"/> · <c:out value="${a.bed_number}"/></h3>
<span class="pill">${a.stage}</span></div>
<div class="moneyline"><span>Agreed ₹${a.agreed_security_deposit}</span><b>Held ₹${a.held}</b>
<c:choose><c:when test="${not empty a.active_bed}"><span>Still to collect ₹${a.leftover}</span></c:when>
<c:otherwise><span>Refund pending ₹${a.refund_due}</span></c:otherwise></c:choose></div>
<c:if test="${not empty a.notes}"><p>Checkout notes · <c:out value="${a.notes}"/></p></c:if>
<c:forEach items="${a.entries}" var="e"><article><b>${e.transaction_type} · ₹${e.amount}</b> · ${e.transaction_date} · <c:out value="${e.reason}"/> · <c:out value="${e.transaction_reference}"/></article></c:forEach>
<c:if test="${owner and ((not empty a.active_bed and a.leftover gt 0) or a.refund_due gt 0)}">
<details><summary>${empty a.active_bed?'Record completed refund':'Record deposit received'}</summary>
<s:task op="${empty a.active_bed?'refund':'deposit'}" label="Save transaction" confirm="Confirm this transaction has already taken place?" record="${a.allocation_id}">
<div class="fields"><s:field name="amount" type="number" label="Amount (₹)" value="${empty a.active_bed?a.refund_due:a.leftover}"/>
<s:field name="reference" label="Reference"/><s:field name="reason" label="Notes"/></div>
</s:task></details></c:if></section></c:forEach>
