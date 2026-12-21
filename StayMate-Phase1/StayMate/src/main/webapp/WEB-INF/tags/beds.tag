<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<label>Available bed<select name="bed" required><option value="">Choose a bed</option>
<c:forEach var="b" items="${requestScope.available}"><option value="${b.bed_id}" data-rent="${b.monthly_rent}" ${param.bed eq b.bed_id ? 'selected' : ''}><c:out value="${b.bed_number}"/> · ${b.capacity} sharing · ₹${b.monthly_rent}</option></c:forEach>
</select></label>
