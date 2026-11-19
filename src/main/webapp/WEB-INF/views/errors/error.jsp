<%@ page contentType="text/html;charset=UTF-8" isErrorPage="true" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<%-- Deliberately generic: never reveals exception text, SQL or stack traces. --%>
<c:set var="code" value="${requestScope['jakarta.servlet.error.status_code']}"/>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <title>Something went wrong · SUAM</title>
</head>
<body class="auth-page">
  <main class="error-page">
    <div class="auth-card">
      <span class="auth-logo dark"><ui:logo cls="brand-mark"/><span>SUAM</span></span>
      <c:choose>
        <c:when test="${code == 403}"><h1>Access denied</h1><p class="muted">Your account doesn’t have permission to open this page.</p></c:when>
        <c:when test="${code == 404}"><h1>Page not found</h1><p class="muted">The page you’re looking for doesn’t exist or has moved.</p></c:when>
        <c:when test="${code == 405}"><h1>Not allowed</h1><p class="muted">That action isn’t available this way.</p></c:when>
        <c:otherwise><h1>Something went wrong</h1><p class="muted">We couldn’t complete your request. Please try again in a moment.</p></c:otherwise>
      </c:choose>
      <a class="btn btn-primary" href="${ctx}/dashboard">Go to dashboard</a>
    </div>
  </main>
</body>
</html>
