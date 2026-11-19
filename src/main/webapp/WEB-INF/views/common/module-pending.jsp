<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <title><c:out value="${pageTitle}"/> · SUAM</title>
</head>
<body>
<%@ include file="/WEB-INF/views/common/shell-start.jspf" %>

  <article class="card pending">
    <span class="pending-icon"><ui:icon name="tools"/></span>
    <span class="tag"><c:out value="${moduleWeek}"/> of the MVP plan</span>
    <h2><c:out value="${pageTitle}"/> is coming next</h2>
    <p class="muted">The secure foundation is in place — this route is already protected and role-checked.
      This module will include:</p>
    <ul class="checklist">
      <c:forEach var="item" items="${moduleScope}"><li><c:out value="${item}"/></li></c:forEach>
    </ul>
    <a class="btn btn-primary" href="${ctx}/dashboard"><ui:icon name="home"/>Back to dashboard</a>
  </article>

<%@ include file="/WEB-INF/views/common/shell-end.jspf" %>
</body>
</html>
