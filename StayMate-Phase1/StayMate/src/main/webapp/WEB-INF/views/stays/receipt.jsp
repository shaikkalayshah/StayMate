<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:url var="back" value="${home}">
  <c:param name="tab" value="payments"/>
  <c:if test="${pid gt 0}"><c:param name="propertyId" value="${pid}"/></c:if>
</c:url>
<!doctype html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>StayMate - Receipt <c:out value="${receipt.receipt_number}"/></title>
  <link rel="stylesheet" href="<c:url value='/assets/css/receipt.css'/>">
  <script defer src="<c:url value='/assets/js/receipt.js'/>"></script>
</head>
<body>
  <nav aria-label="Receipt actions">
    <a href="<c:out value='${back}'/>">← Payments &amp; receipts</a>
    <button id="print-receipt" type="button" hidden>Print / Save as PDF</button>
    <p>Press <kbd>Ctrl + P</kbd> (Mac <kbd>⌘ + P</kbd>) and choose <b>Save as PDF</b> as the destination.</p>
  </nav>
  <main>
    <header><div class="brand">Stay<span>Mate</span></div><strong>Verified</strong></header>
    <h1>Payment receipt</h1>
    <p class="number"><c:out value="${receipt.receipt_number}"/></p>
    <section aria-label="Payment">
      <div><span>Amount received</span><b>₹<c:out value="${receipt.amount}"/></b></div>
      <div><span>Payment date</span><time><c:out value="${receipt.payment_date}"/></time></div>
    </section>
    <h2><c:out value="${receipt.property_name}"/></h2>
    <p><c:out value="${receipt.address_line}"/>, <c:out value="${receipt.city}"/></p>
    <dl>
      <div><dt>Resident</dt><dd><c:out value="${receipt.full_name}"/></dd></div>
      <div><dt>Accommodation</dt><dd>Room <c:out value="${receipt.room_number}"/> · Bed <c:out value="${receipt.bed_number}"/></dd></div>
      <div><dt>Billing month</dt><dd><c:out value="${receipt.period_name}"/></dd></div>
      <div><dt>Invoice</dt><dd><c:out value="${receipt.invoice_number}"/></dd></div>
      <div><dt>Payment method</dt><dd><c:out value="${receipt.payment_method}"/></dd></div>
      <div><dt>Reference</dt><dd><c:out value="${receipt.transaction_reference}" default="—"/></dd></div>
      <div><dt>Verified by</dt><dd><c:out value="${receipt.verifier}" default="—"/></dd></div>
      <div><dt>Verified at</dt><dd><c:out value="${receipt.verified}"/> IST</dd></div>
    </dl>
  </main>
</body>
</html>
