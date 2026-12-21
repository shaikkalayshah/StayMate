<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:if test="${pageNo gt 1 or more}"><div class="line"><c:if test="${pageNo gt 1}"><button data-page="${pageNo-1}">Previous</button></c:if>
Page ${pageNo}<c:if test="${more}"><button data-page="${pageNo+1}">Next</button></c:if></div></c:if>
