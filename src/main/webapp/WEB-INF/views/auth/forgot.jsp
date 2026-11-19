<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="brandTitle" value="Locked out? It happens."/>
<c:set var="brandText" value="We’ll email you a secure link to choose a new password."/>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <title>Forgot password · SUAM</title>
</head>
<body class="auth-page">
  <main class="auth">
    <%@ include file="/WEB-INF/views/auth/brand-panel.jspf" %>
    <section class="auth-panel">
      <div class="auth-card">
        <c:choose>
          <c:when test="${submitted}">
            <span class="auth-icon ok"><ui:icon name="mail"/></span>
            <h1>Check your email</h1>
            <p class="muted">If an active account uses <strong><c:out value="${email}"/></strong>, we’ve sent a link to
              reset the password. It works once and expires in 30 minutes.</p>
            <a class="btn btn-primary btn-block" href="${ctx}/login">Back to sign in</a>
          </c:when>
          <c:otherwise>
            <span class="auth-icon"><ui:icon name="key"/></span>
            <h1>Forgot your password?</h1>
            <p class="muted">Enter the email you sign in with and we’ll send you a reset link.</p>
            <c:if test="${not empty error}"><div class="flash flash-error" role="alert"><c:out value="${error}"/></div></c:if>
            <form method="post" action="${ctx}/forgot-password" class="form">
              <input type="hidden" name="_csrf" value="${csrfToken}">
              <label class="field">
                <span>Email</span>
                <input type="email" name="email" required maxlength="254" autocomplete="username" autofocus value="<c:out value='${email}'/>">
              </label>
              <button type="submit" class="btn btn-primary btn-block">Send reset link</button>
            </form>
            <p class="auth-foot muted small"><a class="link" href="${ctx}/login">Back to sign in</a></p>
          </c:otherwise>
        </c:choose>
      </div>
    </section>
  </main>
</body>
</html>
