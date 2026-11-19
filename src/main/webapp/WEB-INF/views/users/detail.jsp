<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="u" value="${user}"/>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <title><c:out value="${u.fullName}"/> · SUAM</title>
</head>
<body>
<%@ include file="/WEB-INF/views/common/shell-start.jspf" %>
<%@ include file="/WEB-INF/views/common/flash.jspf" %>

  <a class="back-link" href="${ctx}/users?status=${u.pending ? 'pending' : u.active ? 'active' : 'inactive'}"><ui:icon name="arrow-left"/>Back to users</a>

  <article class="card profile-hero">
    <span class="avatar avatar-xl ${u.active ? '' : 'muted-avatar'}"><c:out value="${u.initials}"/></span>
    <div class="profile-hero-text">
      <h2><c:out value="${u.fullName}"/> <c:if test="${isSelf}"><span class="tag">You</span></c:if></h2>
      <p class="muted"><c:out value="${u.email}"/></p>
      <div class="badges">
        <span class="role-badge role-${u.role}"><ui:icon name="${u.role == 'ADMIN' ? 'shield' : 'user'}"/><c:out value="${u.role.label}"/></span>
        <span class="status-badge status-${u.status}"><c:out value="${u.status == 'ACTIVE' ? 'Active' : u.status == 'PENDING' ? 'Waiting for approval' : 'Inactive'}"/></span>
      </div>
    </div>
    <dl class="profile-facts">
      <div><dt>Created</dt><dd><fmt:formatDate value="${u.createdDate}" pattern="MMM d, yyyy" timeZone="${zoneId}"/></dd></div>
      <div><dt>Last sign-in</dt><dd><c:choose><c:when test="${not empty u.lastLoginDate}"><fmt:formatDate value="${u.lastLoginDate}" pattern="MMM d, yyyy · h:mm a" timeZone="${zoneId}"/></c:when><c:otherwise>Never</c:otherwise></c:choose></dd></div>
    </dl>
  </article>

  <div class="settings-grid">
    <article class="card">
      <header class="card-head"><h3><ui:icon name="edit"/>Details &amp; role</h3></header>
      <c:choose>
        <c:when test="${u.pending}">
          <p class="muted">This person asked for access. Choose their role to approve them.</p>
          <form method="post" action="${ctx}/users/${u.id}/approve" class="request-approve">
            <input type="hidden" name="_csrf" value="${csrfToken}">
            <select name="role" aria-label="Role"><option value="STAFF">Staff</option><option value="ADMIN">Admin</option></select>
            <button type="submit" class="btn btn-primary"><ui:icon name="check"/>Approve</button>
          </form>
        </c:when>
        <c:otherwise>
          <form method="post" action="${ctx}/users/${u.id}" class="form tight">
            <input type="hidden" name="_csrf" value="${csrfToken}">
            <label class="field"><span>Full name</span>
              <input type="text" name="fullName" required maxlength="120" value="${fn:escapeXml(u.fullName)}"></label>
            <label class="field"><span>Email</span>
              <input type="email" name="email" required maxlength="254" value="${fn:escapeXml(u.email)}"></label>
            <label class="field"><span>Role</span>
              <select name="role">
                <option value="STAFF" ${u.role == 'STAFF' ? 'selected' : ''}>Staff</option>
                <option value="ADMIN" ${u.role == 'ADMIN' ? 'selected' : ''}>Admin</option>
              </select></label>
            <div class="form-actions"><button type="submit" class="btn btn-primary">Save changes</button></div>
          </form>
        </c:otherwise>
      </c:choose>
    </article>

    <article class="card">
      <header class="card-head"><h3><ui:icon name="key"/>Access</h3></header>
      <div class="access-actions">
        <c:if test="${u.active}">
          <form method="post" action="${ctx}/users/${u.id}/reset">
            <input type="hidden" name="_csrf" value="${csrfToken}">
            <button type="submit" class="btn btn-block"><ui:icon name="mail"/>Email a password reset link</button>
          </form>
        </c:if>
        <c:choose>
          <c:when test="${u.pending}">
            <form method="post" action="${ctx}/users/${u.id}/reject" data-confirm="Reject this request?">
              <input type="hidden" name="_csrf" value="${csrfToken}">
              <button type="submit" class="btn btn-block btn-danger-ghost"><ui:icon name="x"/>Reject request</button>
            </form>
          </c:when>
          <c:when test="${u.active and not isSelf}">
            <form method="post" action="${ctx}/users/${u.id}/deactivate" data-confirm="Deactivate ${fn:escapeXml(u.fullName)}? They will be signed out immediately.">
              <input type="hidden" name="_csrf" value="${csrfToken}">
              <button type="submit" class="btn btn-block btn-danger-ghost"><ui:icon name="logout"/>Deactivate account</button>
            </form>
          </c:when>
          <c:when test="${not u.active}">
            <form method="post" action="${ctx}/users/${u.id}/activate">
              <input type="hidden" name="_csrf" value="${csrfToken}">
              <button type="submit" class="btn btn-block btn-primary"><ui:icon name="check"/>Reactivate account</button>
            </form>
          </c:when>
        </c:choose>
        <p class="muted small">Deactivated users keep their history (sales, stock changes) but can’t sign in.</p>
      </div>
    </article>

    <article class="card span-all">
      <header class="card-head"><h3><ui:icon name="activity"/>Recent activity</h3></header>
      <c:choose>
        <c:when test="${empty activity}"><p class="empty">No recorded activity yet.</p></c:when>
        <c:otherwise>
          <ul class="timeline">
            <c:forEach var="a" items="${activity}">
              <li><span class="dot-tone tone-${a.tone}"></span>
                <span class="timeline-what"><strong><c:out value="${a.actionLabel}"/></strong>
                  <c:if test="${not empty a.details}"><span class="muted"> · <c:out value="${a.details}"/></span></c:if></span>
                <span class="muted small nowrap"><c:out value="${a.when}"/></span></li>
            </c:forEach>
          </ul>
        </c:otherwise>
      </c:choose>
    </article>
  </div>

<%@ include file="/WEB-INF/views/common/shell-end.jspf" %>
</body>
</html>
