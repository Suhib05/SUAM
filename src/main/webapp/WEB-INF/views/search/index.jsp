<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="R" value="${results}"/>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <title>Search · SUAM</title>
</head>
<body>
<%@ include file="/WEB-INF/views/common/shell-start.jspf" %>

  <c:choose>
    <c:when test="${empty R.q}"><article class="card"><p class="empty">Type in the search box above to find products, customers and sales.</p></article></c:when>
    <c:when test="${R.total == 0}">
      <article class="card"><div class="empty-state"><span class="pending-icon"><ui:icon name="search"/></span>
        <h3>Nothing found for “<c:out value="${R.q}"/>”</h3><p class="muted">Try a SKU, a customer’s name, or a sale number like S-10042.</p></div></article>
    </c:when>
    <c:otherwise>
      <p class="muted"><c:out value="${R.total}"/> result<c:if test="${R.total != 1}">s</c:if> for “<strong><c:out value="${R.q}"/></strong>”</p>
      <div class="search-grid">
        <c:if test="${not empty R.products}">
          <article class="card"><header class="card-head slim"><h3><ui:icon name="box"/>Products</h3>
            <a class="link small" href="${ctx}/products?q=${fn:escapeXml(R.q)}">All products <ui:icon name="arrow-right"/></a></header>
            <ul class="result-list">
              <c:forEach var="p" items="${R.products}"><li><a href="${ctx}/products/${p.id}">
                <span class="thumb thumb-sm"><ui:garment category="${p.categoryName}" colour="${p.colour}"/></span>
                <span class="grow"><strong><c:out value="${p.name}"/></strong><br><span class="muted small mono"><c:out value="${p.sku}"/></span></span>
                <span class="status status-${fn:toLowerCase(p.stockStatus)}"><c:out value="${p.stockQuantity}"/> in stock</span></a></li></c:forEach>
            </ul></article>
        </c:if>
        <c:if test="${not empty R.customers}">
          <article class="card"><header class="card-head slim"><h3><ui:icon name="users"/>Customers</h3>
            <a class="link small" href="${ctx}/customers?q=${fn:escapeXml(R.q)}">All customers <ui:icon name="arrow-right"/></a></header>
            <ul class="result-list">
              <c:forEach var="cu" items="${R.customers}"><li><a href="${ctx}/customers/${cu.id}">
                <span class="avatar avatar-sm"><c:out value="${cu.initials}"/></span>
                <span class="grow"><strong><c:out value="${cu.fullName}"/></strong><br><span class="muted small"><c:out value="${cu.email}"/></span></span>
                <span class="muted small"><c:out value="${cu.orders}"/> orders</span></a></li></c:forEach>
            </ul></article>
        </c:if>
        <c:if test="${not empty R.sales}">
          <article class="card"><header class="card-head slim"><h3><ui:icon name="cart"/>Sales</h3>
            <a class="link small" href="${ctx}/sales?q=${fn:escapeXml(R.q)}">All sales <ui:icon name="arrow-right"/></a></header>
            <ul class="result-list">
              <c:forEach var="s" items="${R.sales}"><li><a href="${ctx}/sales/${s.id}">
                <span class="pill"><c:out value="${s.number}"/></span>
                <span class="grow"><strong><c:out value="${s.walkIn ? 'Walk-in' : s.customerName}"/></strong><br><span class="muted small"><c:out value="${s.when}"/></span></span>
                <strong><fmt:formatNumber value="${s.total}" type="currency" currencyCode="${currency}"/></strong></a></li></c:forEach>
            </ul></article>
        </c:if>
        <c:if test="${not empty R.suppliers}">
          <article class="card"><header class="card-head slim"><h3><ui:icon name="truck"/>Suppliers</h3></header>
            <ul class="result-list">
              <c:forEach var="su" items="${R.suppliers}"><li><a href="${ctx}/suppliers/${su.id}">
                <span class="avatar avatar-sm wood-avatar"><c:out value="${su.initials}"/></span>
                <span class="grow"><strong><c:out value="${su.companyName}"/></strong><br><span class="muted small"><c:out value="${su.contactName}"/></span></span></a></li></c:forEach>
            </ul></article>
        </c:if>
      </div>
    </c:otherwise>
  </c:choose>

<%@ include file="/WEB-INF/views/common/shell-end.jspf" %>
</body>
</html>
