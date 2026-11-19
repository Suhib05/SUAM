<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="brandTitle" value="Run your store with calm, clear control."/>
<c:set var="brandText" value="Products, inventory, sales, customers and suppliers — one place, always in sync."/>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <title>Sign in · SUAM</title>
</head>
<body class="auth-page">
  <main class="auth">
    <%@ include file="/WEB-INF/views/auth/brand-panel.jspf" %>
    <section class="auth-panel">
      <div class="auth-card">
        <h1>Welcome back</h1>
        <p class="muted">Sign in to your SUAM workspace.</p>

        <c:if test="${not empty info}"><div class="flash flash-info" role="status"><c:out value="${info}"/></div></c:if>
        <c:if test="${not empty error}"><div class="flash flash-error" role="alert"><c:out value="${error}"/></div></c:if>

        <form method="post" action="${ctx}/login" class="form" autocomplete="on">
          <input type="hidden" name="_csrf" value="${csrfToken}">
          <label class="field">
            <span>Email</span>
            <input type="email" name="email" required maxlength="254" autocomplete="username" autofocus
                   value="<c:out value='${email}'/>">
          </label>
          <label class="field">
            <span class="field-row">Password <a class="link small" href="${ctx}/forgot-password">Forgot password?</a></span>
            <input type="password" name="password" required maxlength="128" autocomplete="current-password">
          </label>
          <button type="submit" class="btn btn-primary btn-block">Sign in</button>
        </form>
        <div class="auth-divider"><span>New to this store?</span></div>
        <a class="btn btn-block" href="${ctx}/register"><ui:icon name="user-plus"/>Create an account</a>
        <p class="auth-foot muted small">New accounts are activated by an administrator.</p>
      </div>
    </section>
  </main>
</body>
</html>
