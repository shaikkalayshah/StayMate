<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="../common/header.jspf" %>
<main class="account"><div class="panel"><h1>Request stopped</h1>
<p role="alert"><c:out value="${problem}"/></p><a href="<c:url value='/'/>">Return to StayMate</a></div></main>
<%@ include file="../common/footer.jspf" %>
