<%@ page pageEncoding="UTF-8" %>
<%@ include file="base.jspf" %>
<h2>Profile &amp; settings</h2>
<div class="columns"><div><section class="tile"><h3>Contact details</h3>
<s:task op="contact" label="Update contact"><s:field name="name" label="Full name" value="${displayName}"/><s:field name="phone" label="Mobile number" value="${phone}"/></s:task></section>
<details class="tile" open><summary>My resident profile</summary>
<c:if test="${hasAvatar}"><img width="128" alt="My profile" src="${pageContext.request.contextPath}/photo?self=1">
<s:action op="removeAvatar" label="Remove photo" kind="quiet"/></c:if>
<s:action op="avatar" label="Save photo"><label>Private profile photo (up to 5 MB)
<input type="file" name="image" accept="image/jpeg,image/png,image/webp" required></label></s:action>
<s:action op="profile" label="Save profile">
<s:field name="dob" label="Date of birth (optional)" type="date" optional="yes" value="${profile.date_of_birth}"/>
<s:choices name="occupation" items="STUDENT,EMPLOYEE,JOB_SEEKER,INTERN,OTHER" label="Occupation" value="${profile.occupation}"/>
<s:field name="organization" label="College or company (optional)" optional="yes" value="${profile.organization_name}"/>
<s:field name="address" label="Permanent address" value="${profile.permanent_address}"/>
<s:field name="contact" label="Emergency contact" value="${profile.emergency_contact_name}"/>
<s:field name="phone" label="Emergency phone" type="tel" value="${profile.emergency_contact_phone}"/>
</s:action></details>
</div><div>
<section class="tile"><h3>In-app notifications</h3><s:task op="preferences" label="Save preferences">
<label><input type="checkbox" name="meal" value="1" ${empty prefs or prefs.meal_alerts?'checked':''}> Weekly menus</label>
<label><input type="checkbox" name="bulletin" value="1" ${empty prefs or prefs.bulletin_alerts?'checked':''}> Property news</label>
<p>Payment and stay updates are always on.</p></s:task></section>
<section class="tile"><h3>Change password</h3><p>Sign in again after changing your password.</p>
<s:task op="changePassword" label="Change password"><s:field type="password" name="currentPassword" label="Current password"/>
<s:field type="password" name="password" label="New password (8–128 characters)"/><s:field type="password" name="confirm" label="Confirm password"/></s:task></section>
</div></div>