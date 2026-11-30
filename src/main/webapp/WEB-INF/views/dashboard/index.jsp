<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="v" value="${requestScope.view}"/>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <title>Dashboard · SUAM</title>
</head>
<body>
<%@ include file="/WEB-INF/views/common/shell-start.jspf" %>
<div id="live-root" class="live-root" data-live="${v.today}" data-version="${fn:escapeXml(v.version)}">

  <%-- Greeting row --%>
  <section class="greeting">
    <div>
      <h2><c:out value="${v.greeting}"/>, <c:out value="${currentUser.firstName}"/> <span class="wave" aria-hidden="true">&#128075;</span></h2>
      <p>
        <c:choose>
          <c:when test="${v.today}">Here’s what’s happening with your business today.</c:when>
          <c:otherwise>Here’s how your business did on this day.</c:otherwise>
        </c:choose>
      </p>
    </div>
    <div class="greeting-tools">
    <c:if test="${v.today}"><span class="live-pill" data-state="on" title="Updates automatically every few seconds"><i></i>Live</span></c:if>
    <form class="date-picker" method="get" action="${ctx}/dashboard">
      <ui:icon name="calendar"/>
      <span class="date-label">
        <c:if test="${v.today}">Today, </c:if>
        <fmt:parseDate value="${v.date}" pattern="yyyy-MM-dd" var="selDate" type="date"/>
        <fmt:formatDate value="${selDate}" pattern="MMM d, yyyy"/>
      </span>
      <input type="date" name="date" value="${v.date}" max="${v.maxDate}" aria-label="Choose dashboard date" class="js-autosubmit">
      <noscript><button type="submit" class="btn btn-small">Go</button></noscript>
    </form>
    </div>
  </section>

  <%-- KPI row --%>
  <section class="kpis">
    <a class="kpi" href="${ctx}/sales?date=${v.date}">
      <span class="kpi-icon"><ui:icon name="cart"/></span>
      <span class="kpi-body">
        <span class="kpi-label">Sales <c:out value="${v.today ? 'Today' : 'This Day'}"/></span>
        <span class="kpi-value"><fmt:formatNumber value="${v.salesTotal}" type="currency" currencyCode="${currency}"/></span>
        <c:set var="chg" value="${v.salesChangePct}"/>
        <%@ include file="/WEB-INF/views/dashboard/change.jspf" %>
      </span>
      <svg class="spark" viewBox="0 0 100 32" preserveAspectRatio="none" aria-hidden="true">
        <defs><linearGradient id="spark-sales" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stop-color="#6E9A45" stop-opacity=".38"/><stop offset="1" stop-color="#6E9A45" stop-opacity="0"/>
        </linearGradient></defs>
        <path d="${v.salesSparkline} L100,32 L0,32 Z" fill="url(#spark-sales)"/>
        <path d="${v.salesSparkline}" class="spark-line"/>
      </svg>
    </a>

    <a class="kpi" href="${ctx}/sales?date=${v.date}&amp;status=completed">
      <span class="kpi-icon"><ui:icon name="box"/></span>
      <span class="kpi-body">
        <span class="kpi-label">Items Sold</span>
        <span class="kpi-value"><fmt:formatNumber value="${v.itemsSold}"/></span>
        <c:set var="chg" value="${v.itemsChangePct}"/>
        <%@ include file="/WEB-INF/views/dashboard/change.jspf" %>
      </span>
      <svg class="spark" viewBox="0 0 100 32" preserveAspectRatio="none" aria-hidden="true">
        <defs><linearGradient id="spark-items" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stop-color="#6E9A45" stop-opacity=".38"/><stop offset="1" stop-color="#6E9A45" stop-opacity="0"/>
        </linearGradient></defs>
        <path d="${v.itemsSparkline} L100,32 L0,32 Z" fill="url(#spark-items)"/>
        <path d="${v.itemsSparkline}" class="spark-line"/>
      </svg>
    </a>

    <a class="kpi" href="${ctx}/products">
      <span class="kpi-icon"><ui:icon name="box"/></span>
      <span class="kpi-body">
        <span class="kpi-label">Total Products</span>
        <span class="kpi-value"><fmt:formatNumber value="${v.totalProducts}"/></span>
        <span class="kpi-sub">Active in catalog</span>
      </span>
    </a>

    <a class="kpi kpi-alert" href="${ctx}/products?status=low">
      <span class="kpi-icon"><ui:icon name="layers"/></span>
      <span class="kpi-body">
        <span class="kpi-label">Low Stock Items</span>
        <span class="kpi-value"><fmt:formatNumber value="${v.lowStockCount}"/></span>
        <span class="kpi-sub">
          <c:choose>
            <c:when test="${v.outOfStockCount > 0}">+ <c:out value="${v.outOfStockCount}"/> out of stock</c:when>
            <c:otherwise>At or below reorder level</c:otherwise>
          </c:choose>
        </span>
      </span>
    </a>
  </section>

  <%-- Middle row --%>
  <section class="row row-middle">
    <article class="card">
      <header class="card-head">
        <h3><ui:icon name="cart"/>Recent Sales</h3>
        <a class="link" href="${ctx}/sales">View All <ui:icon name="arrow-right"/></a>
      </header>
      <c:choose>
        <c:when test="${empty v.recentSales}">
          <p class="empty">No sales recorded yet. <a href="${ctx}/sales/new">Start a new sale</a>.</p>
        </c:when>
        <c:otherwise>
          <div class="table-wrap">
            <table class="table">
              <thead>
                <tr><th>Sale #</th><th>Customer</th><th class="num">Items</th><th class="num">Total</th><th class="num">Time</th></tr>
              </thead>
              <tbody>
                <c:forEach var="s" items="${v.recentSales}">
                  <tr class="js-row-link ${s.cancelled ? 'is-cancelled' : ''}" data-href="${ctx}/sales/${s.id}"
                      data-sale-id="${s.id}" data-sale-number="${s.saleNumber}"
                      data-sale-summary="<fmt:formatNumber value='${s.total}' type='currency' currencyCode='${currency}'/> · ${s.itemCount} item${s.itemCount == 1 ? '' : 's'} · ${s.walkIn ? 'Walk-in' : fn:escapeXml(s.customerName)}">
                    <td><a class="pill" href="${ctx}/sales/${s.id}"><c:out value="${s.saleNumber}"/></a>
                      <c:if test="${s.cancelled}"><span class="tag tag-muted">Cancelled</span></c:if></td>
                    <td><span class="person"><ui:icon name="user"/>
                      <c:choose>
                        <c:when test="${s.walkIn}"><span class="muted">Walk-in customer</span></c:when>
                        <c:otherwise><c:out value="${s.customerName}"/></c:otherwise>
                      </c:choose></span></td>
                    <td class="num"><c:out value="${s.itemCount}"/></td>
                    <td class="num"><fmt:formatNumber value="${s.total}" type="currency" currencyCode="${currency}"/></td>
                    <td class="num nowrap">
                      <c:choose>
                        <c:when test="${s.createdAt.toLocalDate() == v.date}"><c:out value="${s.timeLabel}"/></c:when>
                        <c:otherwise><c:out value="${s.dayTimeLabel}"/></c:otherwise>
                      </c:choose>
                    </td>
                  </tr>
                </c:forEach>
              </tbody>
            </table>
          </div>
        </c:otherwise>
      </c:choose>
    </article>

    <article class="card">
      <header class="card-head">
        <h3 class="danger-title"><ui:icon name="alert"/>Low Stock Alerts</h3>
        <a class="link" href="${ctx}/products?status=attention">View All <ui:icon name="arrow-right"/></a>
      </header>
      <c:choose>
        <c:when test="${empty v.lowStockAlerts}">
          <p class="empty">Every product is above its reorder level.</p>
        </c:when>
        <c:otherwise>
          <ul class="alerts">
            <c:forEach var="p" items="${v.lowStockAlerts}">
              <li data-low-id="${p.productId}-${p.quantity}" data-low-summary="${fn:escapeXml(p.name)} — ${p.outOfStock ? 'out of stock' : p.quantity += ' left'}">
                <a href="${ctx}/products/${p.productId}">
                  <span class="thumb"><ui:garment category="${p.category}" colour="${p.colour}"/></span>
                  <span class="alert-text">
                    <strong><c:out value="${p.name}"/></strong>
                    <span>SKU: <c:out value="${p.sku}"/> · Reorder at <c:out value="${p.reorderLevel}"/></span>
                  </span>
                  <span class="stock-tag">
                    <c:choose>
                      <c:when test="${p.outOfStock}">Out of stock</c:when>
                      <c:otherwise><c:out value="${p.quantity}"/> left</c:otherwise>
                    </c:choose>
                  </span>
                </a>
              </li>
            </c:forEach>
          </ul>
          <c:if test="${v.outOfStockCount > 0}">
            <a class="alerts-foot" href="${ctx}/products?status=out">
              <c:out value="${v.outOfStockCount}"/> product<c:if test="${v.outOfStockCount != 1}">s</c:if> out of stock <ui:icon name="arrow-right"/>
            </a>
          </c:if>
        </c:otherwise>
      </c:choose>
    </article>
  </section>

  <%-- Bottom row --%>
  <section class="row row-bottom">
    <article class="card">
      <header class="card-head">
        <h3><ui:icon name="chart" cls="wood"/>Sales This Week</h3>
      </header>
      <div class="week-total">
        <span class="big"><fmt:formatNumber value="${v.weekTotal}" type="currency" currencyCode="${currency}"/></span>
        <c:set var="chg" value="${v.weekChangePct}"/>
        <c:if test="${chg != null}">
          <span class="change ${chg >= 0 ? 'up' : 'down'}"><ui:icon name="${chg >= 0 ? 'arrow-up' : 'arrow-down'}"/><c:out value="${chg >= 0 ? '+' : ''}"/><fmt:formatNumber value="${chg}" maxFractionDigits="1" minFractionDigits="1"/>%</span>
          <span class="muted small">vs last week</span>
        </c:if>
      </div>
      <div class="bars">
        <ul class="axis" aria-hidden="true">
          <c:forEach var="t" items="${v.axisTicks}"><li><fmt:formatNumber value="${t}"/></li></c:forEach>
        </ul>
        <div class="plot">
          <svg class="plot-svg" viewBox="0 0 700 100" preserveAspectRatio="none" role="img" aria-label="Daily sales this week">
            <c:forEach var="g" begin="0" end="4"><line x1="0" x2="700" y1="${g * 25}" y2="${g * 25}" class="grid"/></c:forEach>
            <c:forEach var="b" items="${v.week}" varStatus="st">
              <rect x="${st.index * 100 + 22}" width="56" y="${100 - b.heightPct}" height="${b.heightPct}" rx="3"
                    class="bar ${b.selected ? 'is-selected' : ''} ${b.future ? 'is-future' : ''}">
                <title><c:out value="${b.label}"/>: <fmt:formatNumber value="${b.total}" type="currency" currencyCode="${currency}"/></title>
              </rect>
            </c:forEach>
          </svg>
          <ol class="x-labels">
            <c:forEach var="b" items="${v.week}">
              <li class="${b.selected ? 'is-selected' : ''}"><a href="${ctx}/dashboard?date=${b.date}" class="${b.future ? 'disabled' : ''}"><c:out value="${b.label}"/></a></li>
            </c:forEach>
          </ol>
        </div>
      </div>
    </article>

    <article class="card">
      <header class="card-head">
        <h3><ui:icon name="layers" cls="wood"/>Inventory Summary</h3>
      </header>
      <div class="donut-wrap">
        <%-- Donut: circumference of r=15.915 is 100, so dash lengths are percentages --%>
        <svg class="donut" viewBox="0 0 42 42" role="img" aria-label="Inventory status">
          <circle cx="21" cy="21" r="15.915" class="ring"/>
          <circle cx="21" cy="21" r="15.915" class="seg seg-in"
                  stroke-dasharray="${v.inStockPct} ${100 - v.inStockPct}" stroke-dashoffset="25"/>
          <circle cx="21" cy="21" r="15.915" class="seg seg-low"
                  stroke-dasharray="${v.lowStockPct} ${100 - v.lowStockPct}" stroke-dashoffset="${25 - v.inStockPct}"/>
          <circle cx="21" cy="21" r="15.915" class="seg seg-out"
                  stroke-dasharray="${v.outOfStockPct} ${100 - v.outOfStockPct}" stroke-dashoffset="${25 - v.inStockPct - v.lowStockPct}"/>
          <text x="21" y="21" class="donut-num"><c:out value="${v.totalProducts}"/></text>
          <text x="21" y="26.5" class="donut-cap">Products</text>
        </svg>
        <ul class="legend">
          <li><a href="${ctx}/products?status=in"><span class="dot dot-in"></span>In Stock<b><c:out value="${v.inStockCount}"/></b><em>(<fmt:formatNumber value="${v.inStockPct}" maxFractionDigits="1" minFractionDigits="1"/>%)</em></a></li>
          <li><a href="${ctx}/products?status=low"><span class="dot dot-low"></span>Low Stock<b><c:out value="${v.lowStockCount}"/></b><em>(<fmt:formatNumber value="${v.lowStockPct}" maxFractionDigits="1" minFractionDigits="1"/>%)</em></a></li>
          <li><a href="${ctx}/products?status=out"><span class="dot dot-out"></span>Out of Stock<b><c:out value="${v.outOfStockCount}"/></b><em>(<fmt:formatNumber value="${v.outOfStockPct}" maxFractionDigits="1" minFractionDigits="1"/>%)</em></a></li>
        </ul>
      </div>
    </article>

    <article class="card">
      <header class="card-head">
        <h3><ui:icon name="zap" cls="wood"/>Quick Actions</h3>
      </header>
      <div class="actions">
        <a class="action primary" href="${ctx}/sales/new"><ui:icon name="cart"/>New Sale</a>
        <c:if test="${currentUser.admin}">
          <a class="action" href="${ctx}/products/new"><ui:icon name="plus-circle"/>Add Product</a>
          <a class="action" href="${ctx}/purchase-orders/new"><ui:icon name="file"/>Create PO</a>
          <a class="action" href="${ctx}/inventory/adjust"><ui:icon name="sliders"/>Adjust Stock</a>
        </c:if>
        <c:if test="${not currentUser.admin}">
          <a class="action" href="${ctx}/customers/new"><ui:icon name="users"/>Add Customer</a>
          <a class="action" href="${ctx}/inventory"><ui:icon name="boxes"/>Check Stock</a>
          <a class="action" href="${ctx}/sales"><ui:icon name="clipboard"/>Sales History</a>
        </c:if>
      </div>
    </article>
  </section>

</div>
<%@ include file="/WEB-INF/views/common/shell-end.jspf" %>
</body>
</html>
