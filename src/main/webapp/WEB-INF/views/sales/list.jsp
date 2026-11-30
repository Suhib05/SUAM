<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="r" value="${result}"/>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <title>Sales · SUAM</title>
</head>
<body>
<%@ include file="/WEB-INF/views/common/shell-start.jspf" %>
<%@ include file="/WEB-INF/views/common/flash.jspf" %>

  <section class="page-actions">
    <nav class="chips" aria-label="Status">
      <c:forEach var="st" items="${['all','completed','cancelled']}">
        <a class="chip ${query.status == st ? 'is-active' : ''}" href="${ctx}/sales?${fn:replace(query.queryWithoutPage, 'status=' += query.status, 'status=' += st)}"><c:out value="${st == 'all' ? 'All' : st == 'completed' ? 'Completed' : 'Cancelled'}"/></a>
      </c:forEach>
    </nav>
    <div class="page-buttons"><a class="btn btn-primary" href="${ctx}/sales/new"><ui:icon name="cart"/>New sale</a></div>
  </section>

  <section class="mini-kpis">
    <div class="mini-kpi"><b><fmt:formatNumber value="${summary[0]}" type="currency" currencyCode="${currency}"/></b>Revenue (completed)</div>
    <div class="mini-kpi"><b><c:out value="${summary[1]}"/></b>Completed sales</div>
    <div class="mini-kpi"><b><c:out value="${r.total}"/></b>Sales in this view</div>
  </section>

  <article class="card">
    <form class="filters" method="get" action="${ctx}/sales">
      <input type="hidden" name="status" value="${query.status}">
      <c:if test="${not empty query.refId}"><input type="hidden" name="customer" value="${query.refId}"></c:if>
      <label class="filter-search"><ui:icon name="search"/>
        <input type="search" name="q" value="${fn:escapeXml(query.q)}" placeholder="Sale # (S-10042) or customer name" maxlength="100" aria-label="Search sales"></label>
      <label class="date-field">From <input type="date" name="from" value="${query.from}"></label>
      <label class="date-field">To <input type="date" name="to" value="${query.to}"></label>
      <button class="btn" type="submit">Apply</button>
      <c:if test="${query.filtered}"><a class="link small" href="${ctx}/sales">Clear</a></c:if>
    </form>
    <c:if test="${not empty customer}"><p class="filter-note">Sales for <a class="link" href="${ctx}/customers/${customer.id}"><c:out value="${customer.fullName}"/></a></p></c:if>

    <c:choose>
      <c:when test="${empty r.items}">
        <div class="empty-state"><span class="pending-icon"><ui:icon name="cart"/></span><h3>No sales found</h3>
          <p class="muted">Try another date range or search.</p></div>
      </c:when>
      <c:otherwise>
        <div class="table-wrap">
          <table class="table">
            <thead><tr><th>Sale #</th><th>Date</th><th>Customer</th><th class="num">Items</th><th>Payment</th><th>By</th><th class="num">Total</th></tr></thead>
            <tbody>
              <c:forEach var="s" items="${r.items}">
                <tr class="js-row-link ${s.cancelled ? 'is-cancelled' : ''}" data-href="${ctx}/sales/${s.id}">
                  <td><a class="pill" href="${ctx}/sales/${s.id}"><c:out value="${s.number}"/></a>
                    <c:if test="${s.cancelled}"><span class="tag tag-muted">Cancelled</span></c:if></td>
                  <td class="nowrap small"><c:out value="${s.when}"/></td>
                  <td><c:out value="${s.walkIn ? 'Walk-in' : s.customerName}"/></td>
                  <td class="num"><c:out value="${s.itemCount}"/></td>
                  <td><c:out value="${s.paymentLabel}"/></td>
                  <td class="small muted"><c:out value="${s.processedBy}"/></td>
                  <td class="num"><strong><fmt:formatNumber value="${s.total}" type="currency" currencyCode="${currency}"/></strong></td>
                </tr>
              </c:forEach>
            </tbody>
          </table>
        </div>
        <c:set var="pagerBase" value="${ctx}/sales?${query.queryWithoutPage}"/>
        <%@ include file="/WEB-INF/views/common/pager.jspf" %>
      </c:otherwise>
    </c:choose>
  </article>

<%@ include file="/WEB-INF/views/common/shell-end.jspf" %>
</body>
</html>
