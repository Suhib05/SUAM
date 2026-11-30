<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <title>Purchase Orders · SUAM</title>
</head>
<body>
<%@ include file="/WEB-INF/views/common/shell-start.jspf" %>
<%@ include file="/WEB-INF/views/common/flash.jspf" %>

  <section class="page-actions">
    <nav class="chips">
      <c:forEach var="st" items="${['open','DRAFT','ORDERED','PARTIALLY_RECEIVED','RECEIVED','CANCELLED','all']}">
        <c:set var="label" value="${st == 'open' ? 'Open' : st == 'DRAFT' ? 'Drafts' : st == 'ORDERED' ? 'Ordered' : st == 'PARTIALLY_RECEIVED' ? 'Partly received' : st == 'RECEIVED' ? 'Received' : st == 'CANCELLED' ? 'Cancelled' : 'All'}"/>
        <a class="chip ${status == st ? 'is-active' : ''}" href="${ctx}/purchase-orders?status=${st}"><c:out value="${label}"/> <span class="chip-count"><c:out value="${counts[st]}"/></span></a>
      </c:forEach>
    </nav>
    <div class="page-buttons"><a class="btn btn-primary" href="${ctx}/purchase-orders/new"><ui:icon name="file"/>New order</a></div>
  </section>
  <article class="card">
    <form class="filters" method="get" action="${ctx}/purchase-orders">
      <input type="hidden" name="status" value="${fn:escapeXml(status)}">
      <label class="filter-search"><ui:icon name="search"/>
        <input type="search" name="q" value="${fn:escapeXml(q)}" placeholder="PO number (PO-5001) or supplier" maxlength="100" aria-label="Search orders"></label>
      <button class="btn" type="submit">Search</button>
    </form>
    <%@ include file="/WEB-INF/views/purchase-orders/table.jspf" %>
  </article>

<%@ include file="/WEB-INF/views/common/shell-end.jspf" %>
</body>
</html>
