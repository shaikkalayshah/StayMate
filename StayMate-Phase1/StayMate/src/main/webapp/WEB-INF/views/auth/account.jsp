<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="../common/header.jspf" %>
<c:set var="signup" value="${page eq 'register'}"/>
<c:set var="login" value="${page eq 'login'}"/>
<c:set var="reset" value="${page eq 'reset-password'}"/>
<main class="account ${signup or page eq 'dashboard' ? 'wide' : ''}">
<div class="panel">
<c:choose>
<c:when test="${page eq 'dashboard'}">
  <section class="summary">
    <p class="eyebrow"><c:out value="${role}"/> dashboard</p>
    <h1>Welcome, <c:out value="${displayName}"/></h1>
    <p><c:out value="${email}"/> · <c:out value="${phone}"/></p>
  </section>
  <h2>${role eq 'Resident' ? 'My accommodation' : 'My properties'}</h2>
  <c:if test="${empty properties}"><p>
    <c:choose><c:when test="${role eq 'Resident'}">You have no active bed allocation.</c:when>
    <c:when test="${role eq 'Property manager'}">No active property assignments. Contact the owner for access.</c:when>
    <c:otherwise>You have no active properties.</c:otherwise></c:choose>
  </p></c:if>
  <c:forEach var="p" items="${properties}">
    <div class="property"><div><strong><c:out value="${p.name}"/></strong><br><c:out value="${p.city}"/></div>
    <c:choose><c:when test="${selected}"><a href="<c:url value='/'/>">Show all</a></c:when>
    <c:otherwise><a href="?propertyId=${p.id}">Select</a></c:otherwise></c:choose></div>
  </c:forEach>
  <form class="mt-3" method="post" action="<c:url value='/logout'/>">
    <input type="hidden" name="csrf" value="${sessionScope.csrf}"><button class="btn btn-primary">Log out</button>
  </form>
</c:when>
<c:when test="${page eq 'terms' or page eq 'privacy'}">
  <h1>${page eq 'terms' ? 'Terms of use' : 'Privacy policy'}</h1>
  <c:choose><c:when test="${page eq 'terms'}">
    <p>This local StayMate installation is for testing. Use fictional details and a unique test password. Only use accounts and properties you are authorised to access. A registration does not reserve accommodation.</p>
  </c:when><c:otherwise>
    <p>StayMate stores your name, email, mobile number, account type and a password hash in the operator’s MySQL database. These details support login and access checks. A session cookie keeps you signed in for up to 30 minutes of inactivity.</p>
    <p>Reset codes expire after 15 minutes. Local testing writes messages to the operator’s private outbox. In SMTP mode, the configured email provider handles reset messages. StayMate does not sell data or send it to advertisers.</p>
    <p>Accounts remain until the operator removes them. Ask the local operator for correction or closure. Delete test messages after use.</p>
  </c:otherwise></c:choose>
  <a href="<c:url value='/register'/>">Return to registration</a>
</c:when>
<c:otherwise>
  <p class="eyebrow">StayMate &nbsp; / &nbsp; ${login ? 'Sign in' : signup ? 'Registration' : 'Account recovery'}</p>
  <h1>${login ? 'Welcome back' : signup ? 'Create your account' : reset ? 'Set a new password' : 'Forgot your password?'}</h1>
  <p>${login ? 'Log in to view your StayMate dashboard.' : signup ? 'Choose how you will use StayMate.' : reset ? 'Enter the code and the email you used to request it.' : 'Request a single-use code valid for 15 minutes.'}</p>
  <c:if test="${not empty notice}"><div role="status" class="note"><c:out value="${notice}"/></div></c:if>
  <c:if test="${not empty error}"><div role="alert" class="note bad"><c:out value="${error}"/></div></c:if>
  <form method="post" action="<c:url value='/${page}'/>">
    <input type="hidden" name="csrf" value="${sessionScope.csrf}">
    <c:if test="${signup}">
      <fieldset><legend>Account type</legend><div class="role">
        <label><input type="radio" name="role" required value="RESIDENT" ${param.role ne 'OWNER' ? 'checked' : ''}> Resident</label>
        <label><input type="radio" name="role" value="OWNER" ${param.role eq 'OWNER' ? 'checked' : ''}> Property owner</label>
      </div></fieldset>
      <div class="split">
        <div><label for="name">Full name</label><input class="form-control" required id="name" name="name" autocomplete="name" maxlength="120" value="<c:out value='${param.name}'/>"></div>
        <div><label for="phone">Indian mobile number</label><input class="form-control" required id="phone" name="phone" type="tel" placeholder="10 digits" autocomplete="tel" maxlength="20" value="<c:out value='${param.phone}'/>"></div>
      </div>
    </c:if>
    <div><label for="email">Email address</label><input class="form-control" required id="email" name="email" type="email" autocomplete="username" maxlength="254" value="<c:out value='${param.email}'/>"></div>
    <c:if test="${reset}"><div><label for="code">Reset code</label><input class="form-control" id="code" name="code" required autocomplete="one-time-code" maxlength="43"></div></c:if>
    <c:if test="${signup or login or reset}">
      <div class="split"><div><label for="password">${reset ? 'New password' : 'Password'}</label>
        <div class="secret"><input class="form-control" required id="password" name="password" type="password" maxlength="128" autocomplete="${login ? 'current-password' : 'new-password'}">
        <button type="button" hidden data-reveal="password" aria-controls="password" aria-pressed="false">Show</button></div>
      </div>
      <c:if test="${not login}"><div><label for="confirm">Confirm password</label><div class="secret">
        <input class="form-control" required id="confirm" type="password" name="confirm" autocomplete="new-password" maxlength="128">
        <button type="button" hidden data-reveal="confirm" aria-controls="confirm" aria-pressed="false">Show</button></div></div></c:if>
      </div>
      <c:if test="${not login}"><small>Use 8 to 128 characters.</small></c:if>
    </c:if>
    <c:if test="${signup}">
      <label class="accept"><input type="checkbox" name="terms" value="yes" required><span>I accept the <a href="<c:url value='/terms'/>" target="_blank" rel="noopener">terms</a> and <a href="<c:url value='/privacy'/>" target="_blank" rel="noopener">privacy policy</a>.</span></label>
    </c:if>
    <c:if test="${login}"><a href="<c:url value='/forgot-password'/>">Forgot password?</a></c:if>
    <button class="btn btn-primary">${login ? 'Log in' : signup ? 'Create account' : reset ? 'Update password' : 'Request reset code'}</button>
  </form>
  <p class="text-center mt-4 mb-0">
    <c:choose><c:when test="${login}">New to StayMate? <a href="<c:url value='/register'/>">Create an account</a></c:when>
    <c:when test="${reset}"><a href="<c:url value='/forgot-password'/>">Request another code</a></c:when>
    <c:otherwise><a href="<c:url value='/login'/>">Back to login</a></c:otherwise></c:choose>
  </p>
</c:otherwise></c:choose>
</div></main>
<%@ include file="../common/footer.jspf" %>
