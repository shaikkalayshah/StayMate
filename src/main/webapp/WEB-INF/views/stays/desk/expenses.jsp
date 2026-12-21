<%@ page pageEncoding="UTF-8" %>
<%@ include file="base.jspf" %>
<h2>Operating cash flow · ${month}</h2>
<p>All categories, by payment date. Verified rent and service income excludes refundable deposits.</p>
<div class="metrics"><div>Verified income<strong>₹${income}</strong></div><div>Operating expenses<strong>₹${costs}</strong></div><div>Net cash flow<strong>₹${net}</strong></div></div>
<details class="tile"><summary>Add expense</summary><%@ include file="expenseForm.jspf" %></details>
<%@ include file="filter.jspf" %>
<c:forEach items="${rows}" var="cost"><section class="tile">
<div class="line"><h3>${cost.category} · ₹${cost.amount}</h3><span>${cost.expense_date} · ${cost.payment_method}</span></div>
<p><c:out value="${cost.description}"/> · <c:out value="${cost.vendor_name}"/> · <c:out value="${cost.transaction_reference}"/></p>
<p>Recorded by <c:out value="${cost.full_name}"/></p>
<c:if test="${not empty cost.attachment_path}"><a target="_blank" rel="noopener" href="?tab=expenses${suffix}&amp;image=expense&amp;id=${cost.expense_id}">Receipt image ↗</a></c:if>
<details><summary>Edit expense</summary><%@ include file="expenseForm.jspf" %></details>
</section></c:forEach>
