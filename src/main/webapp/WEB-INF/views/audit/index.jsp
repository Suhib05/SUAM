<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="r" value="${result}"/>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <title>Audit log · SUAM</title>
</head>
<body>
<%@ include file="/WEB-INF/views/common/shell-start.jspf" %>

  <article class="card">
    <form class="filters" method="get" action="${ctx}/audit">
      <label class="filter-search"><ui:icon name="search"/>
        <input type="search" name="q" value="${fn:escapeXml(query.q)}" placeholder="Search action, person, details or IP (e.g. login failed)" maxlength="100" aria-label="Search audit log"></label>
      <label class="date-field">From <input type="date" name="from" value="${query.from}"></label>
      <label class="date-field">To <input type="date" name="to" value="${query.to}"></label>
      <button class="btn" type="submit">Apply</button>
      <c:if test="${query.filtered}"><a class="link small" href="${ctx}/audit">Clear</a></c:if>
    </form>
    <p class="filter-note"><ui:icon name="shield"/>Entries are append-only: the database rejects any attempt to edit or delete them.</p>
    <c:choose>
      <c:when test="${empty r.items}"><p class="empty">No entries match.</p></c:when>
      <c:otherwise>
        <div class="table-wrap"><table class="table">
          <thead><tr><th>When</th><th>Who</th><th>Action</th><th>Details</th><th>IP</th></tr></thead>
          <tbody>
            <c:forEach var="a" items="${r.items}">
              <tr>
                <td class="nowrap small muted"><c:out value="${a.when}"/></td>
                <td class="small"><c:choose><c:when test="${not empty a.userId}"><a class="link-plain" href="${ctx}/users/${a.userId}"><c:out value="${a.userName}"/></a></c:when><c:otherwise><span class="muted">Anonymous</span></c:otherwise></c:choose></td>
                <td><span class="audit-action tone-bg-${a.tone}"><c:out value="${a.actionLabel}"/></span></td>
                <td class="small"><c:if test="${not empty a.entityType}"><span class="muted"><c:out value="${a.entityType}"/><c:if test="${not empty a.entityId}"> #<c:out value="${a.entityId}"/></c:if></span></c:if>
                  <c:if test="${not empty a.details}"> <c:out value="${a.details}"/></c:if></td>
                <td class="small muted mono"><c:out value="${a.ip}"/></td>
              </tr>
            </c:forEach>
          </tbody>
        </table></div>
        <c:set var="pagerBase" value="${ctx}/audit?${query.queryWithoutPage}"/>
        <%@ include file="/WEB-INF/views/common/pager.jspf" %>
      </c:otherwise>
    </c:choose>
  </article>

<%@ include file="/WEB-INF/views/common/shell-end.jspf" %>
</body>
</html>
