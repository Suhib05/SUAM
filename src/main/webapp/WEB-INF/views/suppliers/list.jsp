<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <title>Suppliers · SUAM</title>
</head>
<body>
<%@ include file="/WEB-INF/views/common/shell-start.jspf" %>
<%@ include file="/WEB-INF/views/common/flash.jspf" %>

  <section class="page-actions">
    <nav class="chips">
      <a class="chip ${status == 'active' ? 'is-active' : ''}" href="${ctx}/suppliers?status=active">Active <span class="chip-count"><c:out value="${counts[0]}"/></span></a>
      <a class="chip ${status == 'inactive' ? 'is-active' : ''}" href="${ctx}/suppliers?status=inactive">Inactive <span class="chip-count"><c:out value="${counts[1]}"/></span></a>
    </nav>
    <div class="page-buttons"><a class="btn btn-primary" href="${ctx}/suppliers/new"><ui:icon name="plus-circle"/>Add supplier</a></div>
  </section>

  <article class="card">
    <form class="filters" method="get" action="${ctx}/suppliers">
      <input type="hidden" name="status" value="${fn:escapeXml(status)}">
      <label class="filter-search"><ui:icon name="search"/>
        <input type="search" name="q" value="${fn:escapeXml(q)}" placeholder="Search company, contact or email" maxlength="100" aria-label="Search suppliers"></label>
      <button class="btn" type="submit">Search</button>
    </form>
    <c:choose>
      <c:when test="${empty suppliers}">
        <div class="empty-state"><span class="pending-icon"><ui:icon name="truck"/></span><h3>No suppliers here</h3></div>
      </c:when>
      <c:otherwise>
        <ul class="supplier-grid">
          <c:forEach var="s" items="${suppliers}">
            <li><a class="supplier-card ${s.active ? '' : 'is-inactive'}" href="${ctx}/suppliers/${s.id}">
              <span class="avatar avatar-md wood-avatar"><c:out value="${s.initials}"/></span>
              <strong><c:out value="${s.companyName}"/></strong>
              <span class="muted small"><c:out value="${empty s.contactName ? '—' : s.contactName}"/></span>
              <span class="muted small"><c:out value="${empty s.email ? (empty s.phone ? '' : s.phone) : s.email}"/></span>
              <span class="supplier-stats">
                <span><b><c:out value="${s.orders}"/></b> orders</span>
                <span><b><c:out value="${s.openOrders}"/></b> open</span>
                <span><b><fmt:formatNumber value="${s.totalOrdered}" type="currency" currencyCode="${currency}" maxFractionDigits="0"/></b> ordered</span>
              </span>
            </a></li>
          </c:forEach>
        </ul>
      </c:otherwise>
    </c:choose>
  </article>

<%@ include file="/WEB-INF/views/common/shell-end.jspf" %>
</body>
</html>
