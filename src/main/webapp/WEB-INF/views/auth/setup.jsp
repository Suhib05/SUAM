<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <title>Set up SUAM</title>
</head>
<body class="auth-page">
  <main class="auth">
    <section class="auth-brand" aria-hidden="true">
      <div class="auth-brand-inner">
        <span class="auth-logo"><ui:logo cls="brand-mark"/><span>SUAM</span></span>
        <h2>Let’s set up your workspace.</h2>
        <p>Create the first administrator account. You can add Staff accounts afterwards from User Management.</p>
      </div>
      <span class="wood"></span>
    </section>

    <section class="auth-panel">
      <div class="auth-card">
        <span class="step">First-time setup</span>
        <h1>Create administrator</h1>
        <p class="muted">This page disappears once an administrator exists.</p>

        <c:if test="${not empty error}"><div class="flash flash-error" role="alert"><c:out value="${error}"/></div></c:if>

        <form method="post" action="${ctx}/setup" class="form" autocomplete="off">
          <input type="hidden" name="_csrf" value="${csrfToken}">
          <label class="field">
            <span>Full name</span>
            <input type="text" name="fullName" required maxlength="120" autocomplete="name" autofocus
                   value="<c:out value='${fullName}'/>">
          </label>
          <label class="field">
            <span>Email</span>
            <input type="email" name="email" required maxlength="254" autocomplete="username"
                   value="<c:out value='${email}'/>">
          </label>
          <label class="field">
            <span>Password</span>
            <input type="password" name="password" required minlength="12" maxlength="72" autocomplete="new-password">
            <small class="muted">At least 12 characters, including a letter and a number.</small>
          </label>
          <label class="field">
            <span>Confirm password</span>
            <input type="password" name="confirmPassword" required minlength="12" maxlength="72" autocomplete="new-password">
          </label>
          <button type="submit" class="btn btn-primary btn-block">Create administrator</button>
        </form>
      </div>
    </section>
  </main>
</body>
</html>
