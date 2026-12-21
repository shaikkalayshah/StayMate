<%@ page pageEncoding="UTF-8" %>
<%@ include file="base.jspf" %>
<h2>Fees &amp; visiting hours</h2>
<section class="tile"><h3>Property defaults · INR</h3>
<p>New rooms use the default deposit. Existing agreements stay unchanged. The billing run applies a fixed fee once to overdue invoices without payments or pending submissions.</p>
<s:task op="policy" label="Save policy">
<div class="fields"><s:field type="number" name="defaultDeposit" label="Default deposit (₹)" value="${policy.default_security_deposit}"/>
<s:field type="number" name="grace" label="Grace period (days)" value="${policy.grace_period_days}"/>
<s:field type="number" name="fee" label="Fixed fee (₹)" value="${policy.late_fee_amount}"/></div>
<label><input type="checkbox" value="1" name="enable" ${policy.late_fee_enabled?'checked':''}> Apply late fees on billing runs</label>
<div class="fields"><s:field name="start" label="Visitor entry from" type="time" value="${policy.visitor_start_time}"/>
<s:field name="end" label="Visitor entry until" type="time" value="${policy.visitor_end_time}"/></div></s:task>
<p><a href="?tab=settings${suffix}">Rent due day, notice, rules &amp; manager assignments →</a></p></section>
