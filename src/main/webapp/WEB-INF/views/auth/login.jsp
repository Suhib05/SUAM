<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <title>Sign in · SUAM</title>
</head>
<body class="auth-page">
  <main class="auth">
    <section class="auth-brand" aria-hidden="true">
      <div class="auth-brand-inner">
        <span class="auth-logo"><ui:logo cls="brand-mark"/><span>SUAM</span></span>
        <h2>Run your store with calm, clear control.</h2>
        <p>Products, inventory, sales, customers and suppliers — one place, always in sync.</p>
      </div>
      <span class="wood"></span>
    </section>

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
            <span>Password</span>
            <input type="password" name="password" required maxlength="128" autocomplete="current-password">
          </label>
          <button type="submit" class="btn btn-primary btn-block">Sign in</button>
        </form>
        <p class="auth-foot muted small">Forgot your password? Ask an administrator to reset it.</p>
      </div>
    </section>
  </main>
</body>
</html>
