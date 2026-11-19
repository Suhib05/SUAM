<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <title>Invite user · SUAM</title>
</head>
<body>
<%@ include file="/WEB-INF/views/common/shell-start.jspf" %>

  <a class="back-link" href="${ctx}/users"><ui:icon name="arrow-left"/>Back to users</a>
  <article class="card form-card narrow">
    <header class="card-head"><h3><ui:icon name="user-plus"/>Invite a user</h3></header>
    <p class="muted">They’ll get an email with a link to set their own password — you never see or choose it.</p>
    <c:if test="${not empty error}"><div class="flash flash-error" role="alert"><c:out value="${error}"/></div></c:if>
    <form method="post" action="${ctx}/users/new" class="form tight">
      <input type="hidden" name="_csrf" value="${csrfToken}">
      <label class="field"><span>Full name</span>
        <input type="text" name="fullName" required maxlength="120" autofocus value="${fn:escapeXml(fullName)}"></label>
      <label class="field"><span>Email</span>
        <input type="email" name="email" required maxlength="254" value="${fn:escapeXml(email)}"></label>
      <fieldset class="plain">
        <legend class="field-label">Role</legend>
        <div class="role-pick">
          <label class="role-option"><input type="radio" name="role" value="STAFF" ${role != 'ADMIN' ? 'checked' : ''}>
            <span><ui:icon name="user"/><strong>Staff</strong><small>Sales, customers, viewing stock and products</small></span></label>
          <label class="role-option"><input type="radio" name="role" value="ADMIN" ${role == 'ADMIN' ? 'checked' : ''}>
            <span><ui:icon name="shield"/><strong>Admin</strong><small>Everything, including users, stock adjustments and settings</small></span></label>
        </div>
      </fieldset>
      <div class="form-actions"><a class="btn" href="${ctx}/users">Cancel</a>
        <button type="submit" class="btn btn-primary"><ui:icon name="mail"/>Send invitation</button></div>
    </form>
  </article>

<%@ include file="/WEB-INF/views/common/shell-end.jspf" %>
</body>
</html>
