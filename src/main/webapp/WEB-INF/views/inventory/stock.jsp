<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="f" value="${filter}"/>
<c:set var="r" value="${result}"/>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <title>Inventory · SUAM</title>
</head>
<body>
<%@ include file="/WEB-INF/views/common/shell-start.jspf" %>
<%@ include file="/WEB-INF/views/common/flash.jspf" %>

  <section class="mini-kpis">
    <a class="mini-kpi" href="${ctx}/inventory?filter=in"><span class="dot dot-in"></span><b><c:out value="${counts['in']}"/></b>In stock</a>
    <a class="mini-kpi warn" href="${ctx}/inventory?filter=low"><span class="dot dot-low"></span><b><c:out value="${counts['low']}"/></b>Low stock</a>
    <a class="mini-kpi danger" href="${ctx}/inventory?filter=out"><span class="dot dot-out-red"></span><b><c:out value="${counts['out']}"/></b>Out of stock</a>
    <div class="page-buttons push-right">
      <a class="btn" href="${ctx}/inventory/movements"><ui:icon name="activity"/>Movement history</a>
      <c:if test="${currentUser.admin}">
        <a class="btn" href="${ctx}/purchase-orders/new"><ui:icon name="file"/>Reorder</a>
        <a class="btn btn-primary" href="${ctx}/inventory/adjust"><ui:icon name="sliders"/>Adjust stock</a>
      </c:if>
    </div>
  </section>

  <article class="card">
    <nav class="chips chips-tight" aria-label="Stock status">
      <c:forEach var="s" items="${['all','attention','in','low','out']}">
        <c:set var="label" value="${s == 'all' ? 'All' : s == 'attention' ? 'Needs attention' : s == 'in' ? 'In stock' : s == 'low' ? 'Low stock' : 'Out of stock'}"/>
        <a class="chip ${f.status == s ? 'is-active' : ''} chip-${s}" href="${ctx}/inventory?filter=${s}"><c:out value="${label}"/>
          <span class="chip-count"><c:out value="${counts[s]}"/></span></a>
      </c:forEach>
    </nav>
    <form class="filters" method="get" action="${ctx}/inventory">
      <input type="hidden" name="filter" value="${fn:escapeXml(f.status)}">
      <label class="filter-search"><ui:icon name="search"/>
        <input type="search" name="q" value="${fn:escapeXml(f.q)}" placeholder="Search by name or SKU" maxlength="100" aria-label="Search stock"></label>
      <select name="category" class="js-autosubmit" aria-label="Category">
        <option value="">All categories</option>
        <c:forEach var="cat" items="${categories}"><option value="${cat.id}" ${f.categoryId == cat.id ? 'selected' : ''}><c:out value="${cat.name}"/></option></c:forEach>
      </select>
      <select name="sort" class="js-autosubmit" aria-label="Sort">
        <option value="stock" ${f.sort == 'stock' ? 'selected' : ''}>Lowest stock first</option>
        <option value="name" ${f.sort == 'name' ? 'selected' : ''}>Name A–Z</option>
        <option value="sku" ${f.sort == 'sku' ? 'selected' : ''}>SKU</option>
      </select>
      <button class="btn" type="submit">Search</button>
    </form>

    <c:choose>
      <c:when test="${empty r.items}">
        <div class="empty-state"><span class="pending-icon"><ui:icon name="boxes"/></span><h3>Nothing here</h3>
          <p class="muted">No products match this view.</p></div>
      </c:when>
      <c:otherwise>
        <div class="table-wrap">
          <table class="table">
            <thead><tr><th>Product</th><th>Category</th><th>Stock level</th><th class="num">On hand</th><th class="num">Reorder at</th><th>Status</th><th class="actions-col"></th></tr></thead>
            <tbody>
              <c:forEach var="p" items="${r.items}">
                <c:set var="cap" value="${p.reorderLevel * 3 > 0 ? p.reorderLevel * 3 : 10}"/>
                <tr class="js-row-link" data-href="${ctx}/products/${p.id}">
                  <td><a class="product-cell" href="${ctx}/products/${p.id}">
                    <span class="thumb thumb-sm"><ui:garment category="${p.categoryName}" colour="${p.colour}"/></span>
                    <span><strong><c:out value="${p.name}"/></strong><span class="muted small">SKU: <c:out value="${p.sku}"/></span></span></a></td>
                  <td><c:out value="${p.categoryName}"/></td>
                  <td class="meter-cell">
                    <svg class="meter" width="100%" height="8" viewBox="0 0 100 8" preserveAspectRatio="none" aria-hidden="true">
                      <rect width="100" height="8" rx="4" class="meter-track"/>
                      <rect width="${p.stockQuantity >= cap ? 100 : p.stockQuantity * 100 / cap}" height="8" rx="4" class="meter-fill meter-${fn:toLowerCase(p.stockStatus)}"/>
                      <line x1="${p.reorderLevel * 100 / cap}" x2="${p.reorderLevel * 100 / cap}" y1="0" y2="8" class="meter-mark"/>
                    </svg>
                  </td>
                  <td class="num"><strong><c:out value="${p.stockQuantity}"/></strong></td>
                  <td class="num muted"><c:out value="${p.reorderLevel}"/></td>
                  <td><span class="status status-${fn:toLowerCase(p.stockStatus)}"><c:out value="${p.stockLabel}"/></span></td>
                  <td class="actions-col"><c:if test="${currentUser.admin}">
                    <a class="icon-link" href="${ctx}/inventory/adjust?product=${p.id}" title="Adjust stock"><ui:icon name="sliders"/></a></c:if></td>
                </tr>
              </c:forEach>
            </tbody>
          </table>
        </div>
        <c:set var="pagerBase" value="${ctx}/inventory?sort=${f.sort}&${f.queryWithoutPage}"/>
        <%@ include file="/WEB-INF/views/common/pager.jspf" %>
      </c:otherwise>
    </c:choose>
  </article>

<%@ include file="/WEB-INF/views/common/shell-end.jspf" %>
</body>
</html>
