<%@ page pageEncoding="UTF-8" %>
<%@ include file="desk/base.jspf" %>
<section class="reports" aria-label="Owner reports">
<c:set var="range" value="&amp;from=${from}&amp;to=${to}"/>
<c:set var="reportUrl" value="?tab=reports&amp;propertyId=${pid}&amp;report=${report}${range}"/>
<nav class="reportTabs" aria-label="Report type">
<c:forTokens items="occupancy,rent,expenses,cash,residents,complaints" delims="," var="choice">
<a aria-current="${choice eq report?'page':'false'}" href="?tab=reports&amp;propertyId=${pid}&amp;report=${choice}${range}">${choice eq 'rent'?'Rent collection':choice eq 'cash'?'Cash flow':choice}</a></c:forTokens></nav>
<form class="filters" method="get">
<input type="hidden" name="tab" value="reports"><input type="hidden" name="report" value="${report}">
<label>Property<select name="propertyId"><c:forEach items="${portfolio}" var="building"><option value="${building.property_id}" ${building.property_id eq pid?'selected':''}><c:out value="${building.property_name}"/></option></c:forEach></select></label>
<c:if test="${report ne 'occupancy'}"><label>From<input type="date" name="from" required value="${from}"></label>
<label>Through<input type="date" name="to" required value="${to}"></label></c:if>
<button>Apply</button>
<c:if test="${report ne 'occupancy'}"><a href="?tab=reports&amp;report=${report}${suffix}">This month</a></c:if>
</form>
<div class="boardTop reportHeader"><div><p class="eyebrow"><c:out value="${prop.property_name}"/> · ${report eq 'occupancy'?'Live on ':from}${report eq 'occupancy'?today:' to '}<c:if test="${report ne 'occupancy'}">${to}</c:if></p>
<h2>${caption}</h2></div>
<div class="reportActions"><a class="go" href="${reportUrl}&amp;export=1">Export CSV</a><button class="secondary" type="button" id="reportPrint" hidden>Print / PDF</button></div></div>
<p class="explain">${explainReport}</p>
<div class="summaryTiles"><c:forEach items="${totals}" var="metric"><div>${metric.key}<strong><c:out value="${metric.value}"/></strong></div></c:forEach></div>
<c:if test="${report eq 'occupancy'}"><div class="chartPair"><%@ include file="occupancy.jspf" %><%@ include file="portfolio.jspf" %></div></c:if>
<c:if test="${not empty series or report eq 'complaints'}"><div class="panels">
<c:if test="${not empty series}"><section class="board trend"><h3>Monthly ${report eq 'cash'?'income and expenses':report eq 'rent'?'payments received':'expenses'}</h3>
<c:set var="chartType" value="${report}"/><%@ include file="trend.jspf" %></section></c:if>
<c:if test="${report eq 'cash'}"><section class="board"><h3>Refundable deposits</h3><p>Activity during this period, separate from income.</p>
<div class="taskRow">Received<b data-inr="${deposits.received}">₹${deposits.received}</b></div>
<div class="taskRow">Refunded<b data-inr="${deposits.refunded}">₹${deposits.refunded}</b></div>
<div class="taskRow">Deductions<b data-inr="${deposits.deducted}">₹${deposits.deducted}</b></div>
<a href="?tab=deposits${suffix}">Deposit ledger →</a></section></c:if>
<c:if test="${report eq 'complaints'}"><%@ include file="issues.jspf" %></c:if>
<c:if test="${report eq 'complaints' or report eq 'expenses'}"><section class="board"><h3>By category</h3>
<c:forEach items="${groups}" var="g"><div class="taskRow"><c:out value="${g.label}"/><b>${report eq 'expenses'?'₹':''}${g.total}</b></div></c:forEach>
<c:if test="${empty groups}">No entries in this period.</c:if></section></c:if>
<c:if test="${report eq 'expenses'}"><section class="board"><h3>All my properties</h3>
<c:forEach items="${portfolioCosts}" var="g"><div class="taskRow"><c:out value="${g.label}"/><b data-inr="${g.total}">₹${g.total}</b></div></c:forEach></section></c:if>
</div></c:if>
<section class="board detailsBoard"><div class="boardTop"><h3>Details · Page ${reportPage}</h3><small>CSV includes all matching detail rows</small></div>
<c:choose><c:when test="${empty reportRows}"><p>No matching entries on this page.</p></c:when><c:otherwise>
<div class="tableWrap" tabindex="0" role="region" aria-label="Report details, scroll for more columns">
<table><thead><tr><c:forEach items="${reportColumns}" var="column"><th scope="col">${column}</th></c:forEach></tr></thead>
<tbody><c:forEach items="${reportRows}" var="record"><tr><c:forEach items="${record}" var="cell"><td><c:out value="${cell.value}" default="—"/></td></c:forEach></tr></c:forEach></tbody></table>
</div></c:otherwise></c:choose>
<div class="paging"><c:if test="${reportPage gt 1}"><a href="${reportUrl}&amp;page=${reportPage-1}">← Previous page</a></c:if>
<c:if test="${moreRows}"><a href="${reportUrl}&amp;page=${reportPage+1}">Next page →</a></c:if></div></section>
</section>
