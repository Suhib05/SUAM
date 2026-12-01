<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="brandTitle" value="Choose a new password."/>
<c:set var="brandText" value="For your security, every other signed-in session will be logged out."/>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <meta name="referrer" content="no-referrer">
  <title>Reset password · SUAM</title>
</head>
<body class="auth-page">
  <main class="auth">
    <%@ include file="/WEB-INF/views/auth/brand-panel.jspf" %>
    <section class="auth-panel">
      <div class="auth-card">
        <c:choose>
          <c:when test="${not valid}">
            <span class="auth-icon bad"><ui:icon name="x"/></span>
            <h1>Link expired</h1>
            <p class="muted">This reset link is invalid, was already used, or is older than 30 minutes.</p>
            <a class="btn btn-primary btn-block" href="${ctx}/forgot-password">Send a new link</a>
          </c:when>
          <c:otherwise>
            <span class="auth-icon"><ui:icon name="lock"/></span>
            <h1>Set a new password</h1>
            <p class="muted">At least 12 characters, including a letter and a number.</p>
            <c:if test="${not empty error}"><div class="flash flash-error" role="alert"><c:out value="${error}"/></div></c:if>
            <form method="post" action="${ctx}/reset-password" class="form" autocomplete="off">
              <input type="hidden" name="_csrf" value="${csrfToken}">
              <input type="hidden" name="token" value="${fn:escapeXml(token)}">
              <label class="field">
                <span>New password</span>
                <input type="password" name="password" required minlength="12" maxlength="72" autocomplete="new-password" autofocus class="js-strength">
                <span class="strength" aria-hidden="true"><i></i><i></i><i></i><i></i></span>
              </label>
              <label class="field">
                <span>Confirm new password</span>
                <input type="password" name="confirmPassword" required minlength="12" maxlength="72" autocomplete="new-password">
              </label>
              <button type="submit" class="btn btn-primary btn-block">Save new password</button>
            </form>
          </c:otherwise>
        </c:choose>
      </div>
    </section>
  </main>
  <script src="${ctx}/assets/js/suam.js?v=${assetVersion}"></script>
</body>
</html>
