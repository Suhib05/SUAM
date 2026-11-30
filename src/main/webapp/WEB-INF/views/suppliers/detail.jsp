<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="s" value="${supplier}"/>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <title><c:out value="${s.companyName}"/> · SUAM</title>
</head>
<body>
<%@ include file="/WEB-INF/views/common/shell-start.jspf" %>
<%@ include file="/WEB-INF/views/common/flash.jspf" %>

  <a class="back-link" href="${ctx}/suppliers"><ui:icon name="arrow-left"/>Back to suppliers</a>
  <article class="card profile-hero">
    <span class="avatar avatar-xl wood-avatar ${s.active ? '' : 'muted-avatar'}"><c:out value="${s.initials}"/></span>
    <div class="profile-hero-text">
      <h2><c:out value="${s.companyName}"/></h2>
      <p class="muted"><c:out value="${empty s.contactName ? 'No contact person' : s.contactName}"/>
        <c:if test="${not empty s.email}"> · <a class="link" href="mailto:${fn:escapeXml(s.email)}"><c:out value="${s.email}"/></a></c:if>
        <c:if test="${not empty s.phone}"> · <c:out value="${s.phone}"/></c:if></p>
      <div class="badges"><span class="status-badge status-${s.active ? 'ACTIVE' : 'INACTIVE'}"><c:out value="${s.active ? 'Active' : 'Inactive'}"/></span>
        <c:if test="${not empty s.address}"><span class="tag tag-muted"><c:out value="${s.address}"/></span></c:if></div>
    </div>
    <dl class="profile-facts">
      <div><dt>Orders</dt><dd><c:out value="${s.orders}"/></dd></div>
      <div><dt>Open</dt><dd><c:out value="${s.openOrders}"/></dd></div>
      <div><dt>Total ordered</dt><dd><fmt:formatNumber value="${s.totalOrdered}" type="currency" currencyCode="${currency}"/></dd></div>
    </dl>
    <div class="hero-actions">
      <a class="btn" href="${ctx}/suppliers/${s.id}/edit"><ui:icon name="edit"/>Edit</a>
      <c:if test="${s.active}"><a class="btn btn-primary" href="${ctx}/purchase-orders/new?supplier=${s.id}"><ui:icon name="file"/>New order</a></c:if>
      <form method="post" action="${ctx}/suppliers/${s.id}/${s.active ? 'deactivate' : 'activate'}" ${s.active ? 'data-confirm="Deactivate this supplier? Their order history is kept."' : ''}>
        <input type="hidden" name="_csrf" value="${csrfToken}">
        <button type="submit" class="btn ${s.active ? 'btn-danger-ghost' : ''}"><c:out value="${s.active ? 'Deactivate' : 'Reactivate'}"/></button>
      </form>
    </div>
  </article>

  <article class="card">
    <header class="card-head"><h3><ui:icon name="clipboard"/>Purchase orders</h3></header>
    <c:set var="orders" value="${orders}"/>
    <%@ include file="/WEB-INF/views/purchase-orders/table.jspf" %>
  </article>

<%@ include file="/WEB-INF/views/common/shell-end.jspf" %>
</body>
</html>
