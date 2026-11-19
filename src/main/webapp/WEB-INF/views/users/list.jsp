<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <title>User Management · SUAM</title>
</head>
<body>
<%@ include file="/WEB-INF/views/common/shell-start.jspf" %>
<%@ include file="/WEB-INF/views/common/flash.jspf" %>

  <section class="page-actions">
    <nav class="chips" aria-label="Account status">
      <a class="chip ${status == 'pending' ? 'is-active' : ''} chip-pending" href="${ctx}/users?status=pending">
        Requests <span class="chip-count"><c:out value="${counts.pending}"/></span></a>
      <a class="chip ${status == 'active' ? 'is-active' : ''}" href="${ctx}/users?status=active">
        Active <span class="chip-count"><c:out value="${counts.active}"/></span></a>
      <a class="chip ${status == 'inactive' ? 'is-active' : ''}" href="${ctx}/users?status=inactive">
        Inactive <span class="chip-count"><c:out value="${counts.inactive}"/></span></a>
    </nav>
    <div class="page-buttons">
      <a class="btn btn-primary" href="${ctx}/users/new"><ui:icon name="user-plus"/>Invite user</a>
    </div>
  </section>

  <article class="card">
    <form class="filters" method="get" action="${ctx}/users">
      <input type="hidden" name="status" value="${fn:escapeXml(status)}">
      <label class="filter-search"><ui:icon name="search"/>
        <input type="search" name="q" value="${fn:escapeXml(q)}" placeholder="Search by name or email" maxlength="100" aria-label="Search users"></label>
      <button type="submit" class="btn">Search</button>
    </form>

    <c:choose>
      <c:when test="${empty users}">
        <div class="empty-state">
          <span class="pending-icon"><ui:icon name="${status == 'pending' ? 'check' : 'users'}"/></span>
          <h3><c:out value="${status == 'pending' ? 'No requests waiting' : 'No users here'}"/></h3>
          <p class="muted"><c:out value="${status == 'pending' ? 'New sign-ups appear here for you to approve.' : 'Try another tab or search.'}"/></p>
        </div>
      </c:when>
      <c:when test="${status == 'pending'}">
        <ul class="request-list">
          <c:forEach var="u" items="${users}">
            <li class="request">
              <span class="avatar avatar-md muted-avatar"><c:out value="${u.initials}"/></span>
              <span class="request-who">
                <strong><c:out value="${u.fullName}"/></strong>
                <span class="muted"><c:out value="${u.email}"/></span>
                <span class="muted small">Requested <fmt:formatDate value="${u.requestedDate}" pattern="MMM d, h:mm a" timeZone="${zoneId}"/></span>
              </span>
              <form method="post" action="${ctx}/users/${u.id}/approve" class="request-approve">
                <input type="hidden" name="_csrf" value="${csrfToken}">
                <select name="role" aria-label="Role for ${fn:escapeXml(u.fullName)}">
                  <option value="STAFF">Staff</option>
                  <option value="ADMIN">Admin</option>
                </select>
                <button type="submit" class="btn btn-primary"><ui:icon name="check"/>Approve</button>
              </form>
              <form method="post" action="${ctx}/users/${u.id}/reject" data-confirm="Reject this request?">
                <input type="hidden" name="_csrf" value="${csrfToken}">
                <button type="submit" class="btn btn-danger-ghost"><ui:icon name="x"/>Reject</button>
              </form>
            </li>
          </c:forEach>
        </ul>
      </c:when>
      <c:otherwise>
        <div class="table-wrap">
          <table class="table">
            <thead><tr><th>User</th><th>Role</th><th>Status</th><th>Last sign-in</th></tr></thead>
            <tbody>
              <c:forEach var="u" items="${users}">
                <tr class="js-row-link" data-href="${ctx}/users/${u.id}">
                  <td><a class="user-cell" href="${ctx}/users/${u.id}">
                    <span class="avatar avatar-sm"><c:out value="${u.initials}"/></span>
                    <span><strong><c:out value="${u.fullName}"/></strong>
                      <c:if test="${u.id == currentUser.id}"><span class="tag">You</span></c:if>
                      <br><span class="muted small"><c:out value="${u.email}"/></span></span></a></td>
                  <td><span class="role-badge role-${u.role}"><c:out value="${u.role.label}"/></span></td>
                  <td><span class="status-badge status-${u.status}"><c:out value="${u.status == 'ACTIVE' ? 'Active' : 'Inactive'}"/></span></td>
                  <td class="nowrap muted"><c:choose>
                    <c:when test="${not empty u.lastLoginDate}"><fmt:formatDate value="${u.lastLoginDate}" pattern="MMM d, yyyy h:mm a" timeZone="${zoneId}"/></c:when>
                    <c:otherwise>Never</c:otherwise></c:choose></td>
                </tr>
              </c:forEach>
            </tbody>
          </table>
        </div>
      </c:otherwise>
    </c:choose>
  </article>

<%@ include file="/WEB-INF/views/common/shell-end.jspf" %>
</body>
</html>
