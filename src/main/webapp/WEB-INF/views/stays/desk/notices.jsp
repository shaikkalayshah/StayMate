<%@ page pageEncoding="UTF-8" %>
<%@ include file="base.jspf" %>
<h2>Announcements</h2><c:if test="${not tenant}"><details id="new-notice" class="tile"><summary>New announcement</summary>
<s:task op="announce" label="Publish announcement" confirm="Share with current residents?">
<s:field name="title" label="Title"/><label>Message<textarea name="message" required maxlength="5000"></textarea></label>
<div class="fields"><s:choices name="category" label="Topic" items="${topics}"/>
<s:choices name="priority" label="Priority" items="LOW,MEDIUM,HIGH,URGENT" value="MEDIUM"/>
<s:field type="date" label="Last visible day" name="expires"/></div></s:task>
</details></c:if>
<c:forEach items="${rows}" var="a"><section class="tile"><div class="line"><span class="eyebrow">${a.category} · ${a.priority}</span><small>${a.published} IST</small></div>
<h2><c:out value="${a.title}"/></h2><p class="copy"><c:out value="${a.message}"/></p>
<c:if test="${not tenant}">${a.publication_status} · Expires ${a.expiry} IST
<c:if test="${a.publication_status eq 'PUBLISHED'}"><s:task op="archiveNotice" label="Archive" record="${a.announcement_id}" kind="quiet"/></c:if></c:if>
</section></c:forEach>
