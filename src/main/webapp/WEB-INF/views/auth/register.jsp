<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="brandTitle" value="Join your team on SUAM."/>
<c:set var="brandText" value="Ask for access and an administrator will choose your role — Admin or Staff."/>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <title>Create an account · SUAM</title>
</head>
<body class="auth-page">
  <main class="auth">
    <%@ include file="/WEB-INF/views/auth/brand-panel.jspf" %>
    <section class="auth-panel">
      <div class="auth-card">
        <c:choose>
          <c:when test="${submitted}">
            <span class="auth-icon ok"><ui:icon name="check"/></span>
            <h1>Request sent</h1>
            <p class="muted">An administrator will review it. Once approved, you can sign in with the email and
              password you just chose — you’ll get an email when it’s ready.</p>
            <a class="btn btn-primary btn-block" href="${ctx}/login">Back to sign in</a>
          </c:when>
          <c:otherwise>
            <span class="step">Request access</span>
            <h1>Create an account</h1>
            <p class="muted">Your account becomes active after an administrator approves it.</p>
            <c:if test="${not empty error}"><div class="flash flash-error" role="alert"><c:out value="${error}"/></div></c:if>
            <form method="post" action="${ctx}/register" class="form" autocomplete="on">
              <input type="hidden" name="_csrf" value="${csrfToken}">
              <label class="field">
                <span>Full name</span>
                <input type="text" name="fullName" required maxlength="120" autocomplete="name" autofocus value="<c:out value='${fullName}'/>">
              </label>
              <label class="field">
                <span>Work email</span>
                <input type="email" name="email" required maxlength="254" autocomplete="email" value="<c:out value='${email}'/>">
              </label>
              <label class="field">
                <span>Password</span>
                <input type="password" name="password" required minlength="12" maxlength="72" autocomplete="new-password" class="js-strength">
                <span class="strength" aria-hidden="true"><i></i><i></i><i></i><i></i></span>
                <small class="muted">At least 12 characters, including a letter and a number.</small>
              </label>
              <label class="field">
                <span>Confirm password</span>
                <input type="password" name="confirmPassword" required minlength="12" maxlength="72" autocomplete="new-password">
              </label>
              <button type="submit" class="btn btn-primary btn-block">Request access</button>
            </form>
            <p class="auth-foot muted small">Already have an account? <a class="link" href="${ctx}/login">Sign in</a></p>
          </c:otherwise>
        </c:choose>
      </div>
    </section>
  </main>
  <script src="${ctx}/assets/js/suam.js?v=${assetVersion}"></script>
</body>
</html>
