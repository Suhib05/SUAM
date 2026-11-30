<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="r" value="${result}"/>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <title>Customers · SUAM</title>
</head>
<body>
<%@ include file="/WEB-INF/views/common/shell-start.jspf" %>
<%@ include file="/WEB-INF/views/common/flash.jspf" %>

  <section class="page-actions">
    <p class="muted"><strong><c:out value="${r.total}"/></strong> customer<c:if test="${r.total != 1}">s</c:if></p>
    <div class="page-buttons"><a class="btn btn-primary" href="${ctx}/customers/new"><ui:icon name="user-plus"/>Add customer</a></div>
  </section>

  <article class="card">
    <form class="filters" method="get" action="${ctx}/customers">
      <label class="filter-search"><ui:icon name="search"/>
        <input type="search" name="q" value="${fn:escapeXml(query.q)}" placeholder="Search by name, email or phone" maxlength="100" aria-label="Search customers"></label>
      <select name="sort" class="js-autosubmit" aria-label="Sort">
        <option value="name" ${query.status == 'name' ? 'selected' : ''}>Name A–Z</option>
        <option value="spent" ${query.status == 'spent' ? 'selected' : ''}>Top spenders</option>
        <option value="recent" ${query.status == 'recent' ? 'selected' : ''}>Most recent purchase</option>
        <option value="newest" ${query.status == 'newest' ? 'selected' : ''}>Newest customers</option>
      </select>
      <button class="btn" type="submit">Search</button>
    </form>
    <c:choose>
      <c:when test="${empty r.items}">
        <div class="empty-state"><span class="pending-icon"><ui:icon name="users"/></span><h3>No customers found</h3>
          <a class="btn btn-primary" href="${ctx}/customers/new"><ui:icon name="user-plus"/>Add customer</a></div>
      </c:when>
      <c:otherwise>
        <div class="table-wrap">
          <table class="table">
            <thead><tr><th>Customer</th><th>Phone</th><th class="num">Orders</th><th class="num">Total spent</th><th>Last purchase</th></tr></thead>
            <tbody>
              <c:forEach var="c" items="${r.items}">
                <tr class="js-row-link" data-href="${ctx}/customers/${c.id}">
                  <td><a class="user-cell" href="${ctx}/customers/${c.id}"><span class="avatar avatar-sm"><c:out value="${c.initials}"/></span>
                    <span><strong><c:out value="${c.fullName}"/></strong><br><span class="muted small"><c:out value="${empty c.email ? '—' : c.email}"/></span></span></a></td>
                  <td class="small"><c:out value="${empty c.phone ? '—' : c.phone}"/></td>
                  <td class="num"><c:out value="${c.orders}"/></td>
                  <td class="num"><strong><fmt:formatNumber value="${c.totalSpent}" type="currency" currencyCode="${currency}"/></strong></td>
                  <td class="small muted"><c:out value="${c.lastPurchaseLabel}"/></td>
                </tr>
              </c:forEach>
            </tbody>
          </table>
        </div>
        <c:set var="pagerBase" value="${ctx}/customers?${query.queryWithoutPage}"/>
        <%@ include file="/WEB-INF/views/common/pager.jspf" %>
      </c:otherwise>
    </c:choose>
  </article>

<%@ include file="/WEB-INF/views/common/shell-end.jspf" %>
</body>
</html>
