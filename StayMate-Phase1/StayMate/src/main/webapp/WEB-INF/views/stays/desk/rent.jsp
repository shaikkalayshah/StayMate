<%@ page pageEncoding="UTF-8" %>
<%@ include file="base.jspf" %>
<h2>Rent &amp; invoices</h2>
<c:if test="${owner}"><details id="generate-rent" class="tile"><summary>Generate monthly rent</summary>
<p>Generate missing invoices for the selected month. Existing invoices keep their charges. Also review overdue bills for the configured late fee.</p>
<s:task op="generate" label="Generate monthly rent" confirm="Run billing and review overdue balances?">
<s:field name="month" label="Billing month" value="${month}" type="month"/></s:task></details></c:if>
<%@ include file="filter.jspf" %>
<c:forEach items="${rows}" var="i">
<section class="tile"><div class="paper">
<div class="line"><p class="eyebrow">StayMate / Invoice · ${i.billing_month}</p><span class="pill ${i.invoice_status}">${i.invoice_status}</span></div>
<h3><c:out value="${i.full_name}"/> · Bed <c:out value="${i.bed_number}"/></h3>
<p><c:out value="${i.property_name}"/> · Room <c:out value="${i.room_number}"/><br><c:out value="${i.invoice_number}"/> · Due ${i.due_date}</p>
<dl class="invoiceLines">
<div><dt>Total rent</dt><dd>₹${i.total_amount}</dd></div>
<div><dt>Paid amount</dt><dd>₹${i.paid_amount}</dd></div>
<div><dt>Remaining balance</dt><dd>₹${i.invoice_status eq 'CANCELLED'?'0.00':i.outstanding_amount}</dd></div></dl>
<details class="breakdown"><summary>Invoice details</summary>
<div class="fields"><div>Base rent ₹${i.base_rent}</div><div>Electricity ₹${i.electricity_charge}</div><div>Water ₹${i.water_charge}</div>
<div>Food ₹${i.food_charge}</div><div>Other ₹${i.other_charges}</div><div>Late fee ₹${i.late_fee}</div><div>Discount −₹${i.discount}</div></div>
<c:forEach items="${i.events}" var="event"><p>${event.event_type} · ₹${event.before_amount} → ₹${event.after_amount} · <c:out value="${event.explanation}"/></p></c:forEach>
</details></div>
<button class="print" type="button">Print invoice / PDF</button>
<c:if test="${i.invoice_status ne 'CANCELLED'}">
<c:if test="${i.outstanding_amount gt 0}">
<details><summary>${tenant?'Submit payment details':'Record payment'}</summary>
<p>Record a payment made outside StayMate. Staff must verify it before the balance changes.</p>
<s:task op="pay" label="${tenant?'Submit for verification':'Record payment'}" record="${i.invoice_id}" confirm="Record these payment details?">
<div class="fields"><s:field name="amount" type="number" label="Amount (₹)" value="${i.outstanding_amount}"/>
<s:choices name="method" label="Payment method" items="${methods}"/>
<s:field name="date" type="date" label="Payment date" value="${today}"/>
<s:field name="reference" label="Transaction reference" optional="${tenant?'no':'yes'}"/></div>
<s:image/><c:if test="${not tenant}"><label><input type="checkbox" name="received" value="1"> I confirmed receipt of funds. Verify now.</label></c:if>
</s:task></details></c:if>
<c:if test="${owner and i.paid_amount eq 0}"><details><summary>Manage charges</summary>
<p>Amounts replace the existing charges. A verified payment locks the invoice.</p>
<s:task op="adjust" record="${i.invoice_id}" label="Save charges" confirm="Update this invoice?">
<div class="fields"><s:field name="electricity" type="number" label="Electricity (₹)" value="${i.electricity_charge}"/>
<s:field name="water" type="number" label="Water (₹)" value="${i.water_charge}"/>
<s:field name="food" type="number" label="Food (₹)" value="${i.food_charge}"/>
<s:field name="other" type="number" label="Other (₹)" value="${i.other_charges}"/>
<s:field name="discount" type="number" label="Discount (₹)" value="${i.discount}"/></div>
<s:field name="reason" label="Reason for adjustment"/></s:task>
<details><summary>Cancel invoice</summary>
<s:task op="cancelBill" label="Cancel invoice" record="${i.invoice_id}" confirm="Cancel permanently? This month cannot be generated again."><s:field name="reason" label="Cancellation reason"/></s:task>
</details></details></c:if></c:if></section></c:forEach>
