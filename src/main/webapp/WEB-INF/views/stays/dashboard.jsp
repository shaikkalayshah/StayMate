<%@ include file="desk/base.jspf" %>
<%@ page pageEncoding="UTF-8" %>
<section class="heroBand">
  <div><p>Welcome back, <c:out value="${displayName}"/></p>
  <h2><c:out value="${prop.property_name}"/></h2>
  <div class="heroMeta"><c:out value="${prop.city}"/> · ${stats.rooms} rooms · ${stats.beds} beds · ${prop.publication_status eq 'PUBLISHED'?'Published':'Draft'}</div>
  <div class="fast"><a href="?tab=rooms${suffix}">${owner?'Manage rooms':'Manage beds'}</a>
  <a href="?tab=requests${suffix}">Requests (${stats.pending})</a>
  <c:if test="${owner}"><a href="?tab=reports${suffix}">View reports →</a></c:if>
  <c:if test="${not owner}"><a href="?tab=complaints${suffix}">Complaints →</a></c:if></div></div>
</section>
<c:choose><c:when test="${owner}">
<div class="subheading"><h2>Financial overview</h2>
<details class="datePicker"><summary>${customRange?'Selected dates':'Month to date'} · ${from} – ${to}</summary>
<form method="get" class="filters"><input type="hidden" name="tab" value="overview"><input type="hidden" name="propertyId" value="${pid}">
<label>From<input type="date" name="from" required value="${from}"></label><label>Through<input type="date" name="to" required value="${to}"></label>
<button>Apply dates</button><a href="?tab=overview${suffix}">Reset</a></form></details></div>
<div class="figures">
<a href="?tab=reports&amp;report=cash${suffix}&amp;from=${from}&amp;to=${to}" data-icon="income">Verified income<strong data-inr="${cash.income}">₹${cash.income}</strong></a>
<a href="?tab=reports&amp;report=expenses${suffix}&amp;from=${from}&amp;to=${to}" data-icon="expense">Expenses<strong data-inr="${cash.spending}">₹${cash.spending}</strong></a>
<a href="?tab=reports&amp;report=cash${suffix}&amp;from=${from}&amp;to=${to}" data-icon="trend">Net cash flow<strong data-inr="${cash.net}">₹${cash.net}</strong></a>
<a href="?tab=rent${suffix}" data-icon="rent">Rent due · all months<strong data-inr="${money.balance}">₹${money.balance}</strong></a>
</div>
</c:when><c:otherwise>
<div class="subheading"><h2>Front desk today</h2><a href="?tab=notices${suffix}">Post announcement →</a></div>
<div class="figures">
<a href="?tab=residents${suffix}" data-icon="residents">Active residents<strong>${queue.activeCount}</strong></a>
<a href="?tab=requests&amp;state=APPROVED${suffix}" data-icon="income">Ready for check-in<strong>${queue.arrivals}</strong></a>
<a href="?tab=departures${suffix}" data-icon="expense">Check-out requests<strong>${stats.departures}</strong></a>
<a href="?tab=complaints${suffix}" data-icon="complaints">Open complaints<strong>${openTickets}</strong></a></div>
</c:otherwise></c:choose>
<div class="chartPair">
<%@ include file="occupancy.jspf" %>
<c:choose><c:when test="${owner}">
<section class="board trend">
<div class="boardTop"><h2>Cash flow</h2><small>${customRange?'Selected dates':'Last 6 months'}</small></div>
<c:set var="chartType" value="cash"/><%@ include file="trend.jspf" %></section>
</c:when><c:otherwise>
<section class="board"><h2>Shift checklist</h2>
<a class="taskRow" href="?tab=visits${suffix}">Visitors awaiting approval<b>${queue.visitors}</b></a>
<a class="taskRow" href="?tab=visits${suffix}">Visitors on site<b>${queue.inside}</b></a>
<a class="taskRow" href="?tab=absences${suffix}">Leave requests to review<b>${queue.leavesWaiting}</b></a>
<a class="taskRow" href="?tab=complaints${suffix}&amp;priority=URGENT">Urgent open complaints<b>${queue.urgent}</b></a>
</section>
</c:otherwise></c:choose>
</div>
<div class="panels">
<section class="board"><h2>Front desk</h2>
<a class="taskRow" href="?tab=requests${suffix}&amp;state=PENDING">Pending requests<b>${stats.pending}</b></a>
<a class="taskRow" href="?tab=requests${suffix}&amp;state=APPROVED">Ready for check-in<b>${queue.arrivals}</b></a>
<a class="taskRow" href="?tab=residents${suffix}">Active residents<b>${queue.activeCount}</b></a>
<a class="taskRow" href="?tab=departures${suffix}">Check-out requests<b>${stats.departures}</b></a>
<a class="taskRow" href="?tab=payments${suffix}">Payments to verify<b>${waiting}</b></a>
</section>
<%@ include file="issues.jspf" %>
<c:if test="${owner}"><section class="board trend">
<div class="boardTop"><h2>Rent collected</h2><small>${customRange?'Selected dates':'Last 6 months'}</small></div>
<c:set var="chartType" value="rent"/><%@ include file="trend.jspf" %></section></c:if>
</div>
<section class="board shortcuts"><h2>Quick actions</h2>
<div class="fast"><c:if test="${owner}"><a href="?tab=new">Add property</a><a href="?tab=rooms${suffix}#add-room">Add room</a></c:if>
<a href="?tab=requests${suffix}&amp;state=PENDING">Allocate bed</a>
<a href="?tab=requests${suffix}&amp;state=APPROVED">Check in resident</a>
<a href="?tab=rent${suffix}">Record payment</a>
<c:if test="${owner}"><a href="?tab=rent${suffix}#generate-rent">Generate invoices</a></c:if>
<a href="?tab=notices${suffix}#new-notice">Publish announcement</a></div></section>
<div class="subheading"><h2>Recent activity</h2></div>
<div class="panels">
<c:if test="${owner}"><section class="board"><div class="boardTop"><h3>Payments</h3><a href="?tab=payments${suffix}">View all →</a></div>
<c:forEach items="${recentPayments}" var="item"><a class="activity" href="?tab=payments${suffix}&amp;receipt=${item.payment_id}"><span><c:out value="${item.label}"/><small>${item.stamp}</small></span><b data-inr="${item.amount}">₹${item.amount}</b></a></c:forEach>
<c:if test="${empty recentPayments}">No verified payments in this period.</c:if></section></c:if>
<c:forTokens items="requests,complaints" delims="," var="kind">
<section class="board"><div class="boardTop"><h3>${kind eq 'requests'?'Requests':'Complaints'}</h3><a href="?tab=${kind}${suffix}">View all →</a></div>
<c:set var="items" value="${kind eq 'requests'?recentRequests:recentIssues}"/>
<c:forEach items="${items}" var="item"><div class="activity"><span><c:out value="${item.label}"/><small>${kind eq 'requests'?'Arrival · ':''}<c:out value="${item.stamp}"/></small></span><b class="pill ${item.detail}"><c:out value="${item.detail}"/></b></div></c:forEach>
<c:if test="${empty items}">No ${kind} yet.</c:if></section>
</c:forTokens>
</div>
<%@ include file="portfolio.jspf" %>
