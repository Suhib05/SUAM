<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="sm" value="${summary}"/>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <title>Reports · SUAM</title>
</head>
<body>
<%@ include file="/WEB-INF/views/common/shell-start.jspf" %>

  <section class="page-actions">
    <nav class="chips">
      <a class="chip ${tab == 'sales' ? 'is-active' : ''}" href="${ctx}/reports?${range.query}"><ui:icon name="chart"/>Sales</a>
      <a class="chip ${tab == 'inventory' ? 'is-active' : ''}" href="${ctx}/reports?tab=inventory"><ui:icon name="boxes"/>Inventory</a>
    </nav>
    <div class="page-buttons">
      <c:choose>
        <c:when test="${tab == 'sales'}">
          <a class="btn" href="${ctx}/reports/sales.csv?${range.query}"><ui:icon name="file"/>Sales CSV</a>
          <a class="btn" href="${ctx}/reports/best-sellers.csv?${range.query}"><ui:icon name="file"/>Best sellers CSV</a>
        </c:when>
        <c:otherwise><a class="btn" href="${ctx}/reports/inventory.csv"><ui:icon name="file"/>Inventory CSV</a></c:otherwise>
      </c:choose>
    </div>
  </section>

  <c:choose>
  <c:when test="${tab == 'sales'}">
    <article class="card range-bar">
      <nav class="chips chips-tight">
        <c:forEach var="pr" items="${['today','7d','30d','month','lastmonth','year']}">
          <c:set var="label" value="${pr == 'today' ? 'Today' : pr == '7d' ? 'Last 7 days' : pr == '30d' ? 'Last 30 days' : pr == 'month' ? 'This month' : pr == 'lastmonth' ? 'Last month' : 'This year'}"/>
          <a class="chip ${range.preset == pr ? 'is-active' : ''}" href="${ctx}/reports?range=${pr}"><c:out value="${label}"/></a>
        </c:forEach>
      </nav>
      <form method="get" action="${ctx}/reports" class="filters no-margin">
        <input type="hidden" name="range" value="custom">
        <label class="date-field">From <input type="date" name="from" value="${range.from}" max="${range.to}"></label>
        <label class="date-field">To <input type="date" name="to" value="${range.to}"></label>
        <button class="btn" type="submit">Apply</button>
      </form>
    </article>

    <section class="kpis">
      <div class="kpi"><span class="kpi-icon"><ui:icon name="cart"/></span><span class="kpi-body"><span class="kpi-label">Revenue</span>
        <span class="kpi-value"><fmt:formatNumber value="${sm.revenue}" type="currency" currencyCode="${currency}"/></span><span class="kpi-sub"><c:out value="${range.days}"/> day<c:if test="${range.days != 1}">s</c:if></span></span></div>
      <div class="kpi"><span class="kpi-icon"><ui:icon name="file"/></span><span class="kpi-body"><span class="kpi-label">Sales</span>
        <span class="kpi-value"><c:out value="${sm.sales}"/></span><span class="kpi-sub">Avg <fmt:formatNumber value="${sm.average}" type="currency" currencyCode="${currency}"/> per sale</span></span></div>
      <div class="kpi"><span class="kpi-icon"><ui:icon name="box"/></span><span class="kpi-body"><span class="kpi-label">Units sold</span>
        <span class="kpi-value"><c:out value="${sm.units}"/></span><span class="kpi-sub"><fmt:formatNumber value="${sm.sales == 0 ? 0 : sm.units / sm.sales}" maxFractionDigits="1"/> per sale</span></span></div>
      <div class="kpi ${sm.cancelled > 0 ? 'kpi-alert' : ''}"><span class="kpi-icon"><ui:icon name="x"/></span><span class="kpi-body"><span class="kpi-label">Cancelled</span>
        <span class="kpi-value"><c:out value="${sm.cancelled}"/></span><span class="kpi-sub"><fmt:formatNumber value="${sm.cancelledValue}" type="currency" currencyCode="${currency}"/> reversed</span></span></div>
    </section>

    <article class="card">
      <header class="card-head"><h3><ui:icon name="chart" cls="wood"/>Revenue — <c:out value="${range.label}"/></h3></header>
      <div class="report-chart">
        <svg viewBox="0 0 1000 200" preserveAspectRatio="none" class="plot-svg" role="img" aria-label="Revenue per day">
          <c:forEach var="g" begin="0" end="4"><line x1="0" x2="1000" y1="${g * 50}" y2="${g * 50}" class="grid"/></c:forEach>
          <c:set var="w" value="${1000 / fn:length(bars)}"/>
          <c:forEach var="b" items="${bars}" varStatus="st">
            <rect x="${st.index * w + w * 0.15}" width="${w * 0.7}" y="${200 - b.heightPct * 2}" height="${b.heightPct * 2}" rx="2" class="bar">
              <title><c:out value="${b.tip}"/>: <fmt:formatNumber value="${b.amount}" type="currency" currencyCode="${currency}"/></title></rect>
          </c:forEach>
        </svg>
        <ol class="x-labels">
          <c:forEach var="b" items="${bars}"><li><c:out value="${b.label}"/></li></c:forEach>
        </ol>
      </div>
    </article>

    <div class="report-grid">
      <article class="card">
        <header class="card-head"><h3><ui:icon name="zap" cls="wood"/>Best sellers</h3></header>
        <c:choose>
          <c:when test="${empty best}"><p class="empty">No completed sales in this period.</p></c:when>
          <c:otherwise>
            <div class="table-wrap"><table class="table">
              <thead><tr><th>#</th><th>Product</th><th class="num">Units</th><th class="num">Revenue</th></tr></thead>
              <tbody><c:forEach var="row" items="${best}" varStatus="st">
                <tr><td class="muted"><c:out value="${st.index + 1}"/></td>
                  <td><strong><c:out value="${row.label}"/></strong> <span class="muted small mono"><c:out value="${row.sub}"/></span></td>
                  <td class="num"><c:out value="${row.units}"/></td>
                  <td class="num"><fmt:formatNumber value="${row.amount}" type="currency" currencyCode="${currency}"/></td></tr>
              </c:forEach></tbody>
            </table></div>
          </c:otherwise>
        </c:choose>
      </article>
      <article class="card">
        <header class="card-head"><h3><ui:icon name="layers" cls="wood"/>By category</h3></header>
        <c:set var="rows" value="${byCategory}"/><c:set var="unitsCol" value="${true}"/>
        <%@ include file="/WEB-INF/views/reports/breakdown.jspf" %>
      </article>
      <article class="card">
        <header class="card-head"><h3><ui:icon name="cart" cls="wood"/>By payment</h3></header>
        <c:set var="rows" value="${byPayment}"/><c:set var="unitsCol" value="${false}"/>
        <%@ include file="/WEB-INF/views/reports/breakdown.jspf" %>
      </article>
      <article class="card">
        <header class="card-head"><h3><ui:icon name="users" cls="wood"/>By team member</h3></header>
        <c:set var="rows" value="${byStaff}"/><c:set var="unitsCol" value="${false}"/>
        <%@ include file="/WEB-INF/views/reports/breakdown.jspf" %>
      </article>
    </div>
  </c:when>

  <c:otherwise>
    <section class="mini-kpis">
      <a class="mini-kpi" href="${ctx}/inventory?filter=in"><span class="dot dot-in"></span><b><c:out value="${counts['in']}"/></b>In stock</a>
      <a class="mini-kpi warn" href="${ctx}/inventory?filter=low"><span class="dot dot-low"></span><b><c:out value="${counts['low']}"/></b>Low stock</a>
      <a class="mini-kpi danger" href="${ctx}/inventory?filter=out"><span class="dot dot-out-red"></span><b><c:out value="${counts['out']}"/></b>Out of stock</a>
    </section>
    <article class="card">
      <header class="card-head"><h3><ui:icon name="boxes" cls="wood"/>Stock by category</h3><span class="muted small">Current position · retail value at selling price</span></header>
      <div class="table-wrap"><table class="table">
        <thead><tr><th>Category</th><th class="num">Products</th><th class="num">Units on hand</th><th class="num">Retail value</th><th class="num">Low</th><th class="num">Out</th></tr></thead>
        <tbody>
          <c:set var="totUnits" value="${0}"/><c:set var="totValue" value="${0}"/><c:set var="totProducts" value="${0}"/>
          <c:forEach var="row" items="${inventory}">
            <tr><td><strong><c:out value="${row[0]}"/></strong></td><td class="num"><c:out value="${row[1]}"/></td>
              <td class="num"><c:out value="${row[2]}"/></td>
              <td class="num"><fmt:formatNumber value="${row[3]}" type="currency" currencyCode="${currency}"/></td>
              <td class="num"><c:if test="${row[4] > 0}"><span class="status status-low"><c:out value="${row[4]}"/></span></c:if></td>
              <td class="num"><c:if test="${row[5] > 0}"><span class="status status-out"><c:out value="${row[5]}"/></span></c:if></td></tr>
            <c:set var="totUnits" value="${totUnits + row[2]}"/><c:set var="totValue" value="${totValue + row[3]}"/><c:set var="totProducts" value="${totProducts + row[1]}"/>
          </c:forEach>
        </tbody>
        <tfoot><tr><td>Total</td><td class="num"><c:out value="${totProducts}"/></td><td class="num"><c:out value="${totUnits}"/></td>
          <td class="num big-total"><fmt:formatNumber value="${totValue}" type="currency" currencyCode="${currency}"/></td><td></td><td></td></tr></tfoot>
      </table></div>
    </article>
  </c:otherwise>
  </c:choose>

<%@ include file="/WEB-INF/views/common/shell-end.jspf" %>
</body>
</html>
