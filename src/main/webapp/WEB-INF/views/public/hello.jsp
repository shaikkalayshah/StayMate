<%@ page session="false" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="../common/header.jspf" %>
<main class="container my-auto py-5">
  <div class="row gy-5 align-items-center justify-content-between">
    <section class="col-lg-6">
      <p class="eyebrow">PHASE 02 &nbsp; / &nbsp; ENVIRONMENT CHECK</p>
      <h1>Better Living.<br><span>Smarter Management.</span></h1>
      <p class="lead my-4"><strong><c:out value="${greeting}"/></strong> StayMate is running. Run the check to test access to your MySQL beds table.</p>
      <a class="btn btn-primary btn-lg" href="<c:url value='/hello'/>">Run check again &nbsp; ↻</a>
    </section>
    <section class="col-lg-5">
      <div class="panel">
        <h2>Application checks</h2>
        <dl class="mb-0">
          <div><dt>GET /hello</dt><dd>Served</dd></div>
          <div><dt>JSP &amp; JSTL</dt><dd><c:if test="${not empty greeting}">Rendered</c:if></dd></div>
          <div><dt>Bootstrap 5</dt><dd id="bootstrap" class="pending">Unchecked</dd></div>
          <div><dt>MySQL</dt><dd class="${dbStatus eq 'Connected' ? '' : 'failed'}"><c:out value="${dbStatus}"/></dd></div>
        </dl>
      </div>
    </section>
  </div>
</main>
<%@ include file="../common/footer.jspf" %>
