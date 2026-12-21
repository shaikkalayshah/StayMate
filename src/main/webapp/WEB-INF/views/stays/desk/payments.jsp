<%@ page pageEncoding="UTF-8" %>
<%@ include file="base.jspf" %>
<div class="line"><h2>Payments &amp; receipts</h2><a href="?tab=rent${suffix}">${tenant?'Submit payment':'Record payment'} →</a></div>
<%@ include file="filter.jspf" %>
<c:forEach items="${rows}" var="t"><section class="tile">
<div class="paper">
<div class="line"><p class="eyebrow">StayMate / ${t.verification_status eq 'VERIFIED'?'Payment receipt':'Payment record'}</p><span class="pill ${t.verification_status}">${t.verification_status}</span></div>
<h2>₹${t.amount} · <c:out value="${t.full_name}"/></h2>
<p><b><c:out value="${t.property_name}"/></b> · <c:out value="${t.address_line}"/>, <c:out value="${t.city}"/></p>
<p>Room <c:out value="${t.room_number}"/> · Bed <c:out value="${t.bed_number}"/> · Invoice <c:out value="${t.invoice_number}"/></p>
<p>${t.payment_method} · ${t.payment_date} · Reference <c:out value="${t.transaction_reference}" default="—"/></p>
<c:if test="${t.verification_status eq 'VERIFIED'}"><div class="moneyline"><b>Receipt <c:out value="${t.receipt_number}"/></b>
<span>Verified by <c:out value="${t.verifier}"/> · ${t.verified} IST</span></div></c:if>
<c:if test="${not empty t.rejection_reason}"><p>Reason · <c:out value="${t.rejection_reason}"/></p></c:if></div>
<c:if test="${not empty t.attachment_path}"><a target="_blank" rel="noopener" href="?tab=payments${suffix}&amp;image=payment&amp;id=${t.payment_id}">View payment proof ↗</a></c:if>
<c:if test="${t.verification_status eq 'VERIFIED'}">
<c:url var="receiptLink" value="${home}">
  <c:param name="tab" value="payments"/>
  <c:if test="${pid gt 0}"><c:param name="propertyId" value="${pid}"/></c:if>
  <c:param name="receipt" value="${t.payment_id}"/>
</c:url>
<a class="go" href="<c:out value='${receiptLink}'/>">Print receipt / Save as PDF</a>
<c:if test="${owner}"><details><summary>Reverse payment</summary>
<s:task op="reverse" label="Confirm reversal" confirm="Void the receipt and restore the balance?" record="${t.payment_id}"><s:field name="reason" label="Reason for reversal"/></s:task></details></c:if></c:if>
<c:if test="${not tenant and t.verification_status eq 'PENDING_VERIFICATION'}">
<s:task op="verify" label="Verify payment" record="${t.payment_id}" confirm="Issue a receipt for this payment?">
<label><input name="received" type="checkbox" value="1" required> I verified receipt of funds independently.</label></s:task>
<details><summary>Reject payment</summary>
<s:task op="rejectPayment" label="Reject payment" record="${t.payment_id}"><s:field name="reason" label="Reason for rejection"/></s:task>
</details></c:if></section></c:forEach>
