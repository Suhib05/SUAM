<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="r" value="${result}"/>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <title>Stock movements · SUAM</title>
</head>
<body>
<%@ include file="/WEB-INF/views/common/shell-start.jspf" %>

  <a class="back-link" href="${ctx}/inventory"><ui:icon name="arrow-left"/>Back to inventory</a>
  <article class="card">
    <form class="filters" method="get" action="${ctx}/inventory/movements">
      <c:if test="${not empty query.refId}"><input type="hidden" name="product" value="${query.refId}"></c:if>
      <select name="type" class="js-autosubmit" aria-label="Movement type">
        <option value="all">All movements</option>
        <option value="SALE" ${query.status == 'SALE' ? 'selected' : ''}>Sales</option>
        <option value="STOCK_IN" ${query.status == 'STOCK_IN' ? 'selected' : ''}>Stock in (deliveries)</option>
        <option value="ADJUSTMENT" ${query.status == 'ADJUSTMENT' ? 'selected' : ''}>Adjustments</option>
        <option value="SALE_REVERSAL" ${query.status == 'SALE_REVERSAL' ? 'selected' : ''}>Sale reversals</option>
      </select>
      <label class="date-field">From <input type="date" name="from" value="${query.from}"></label>
      <label class="date-field">To <input type="date" name="to" value="${query.to}"></label>
      <button class="btn" type="submit">Apply</button>
      <c:if test="${query.filtered or query.status != 'all'}"><a class="link small" href="${ctx}/inventory/movements">Clear</a></c:if>
    </form>
    <c:if test="${not empty product}">
      <p class="filter-note">Showing movements for <strong><c:out value="${product.name}"/></strong> ·
        <a class="link" href="${ctx}/inventory/movements?type=${query.status}">show all products</a></p>
    </c:if>

    <c:choose>
      <c:when test="${empty r.items}">
        <div class="empty-state"><span class="pending-icon"><ui:icon name="activity"/></span><h3>No movements</h3>
          <p class="muted">Nothing matches these filters.</p></div>
      </c:when>
      <c:otherwise>
        <div class="table-wrap">
          <table class="table">
            <thead><tr><th>When</th><th>Product</th><th>Type</th><th class="num">Change</th><th class="num">Stock</th><th>Reference</th><th>By</th></tr></thead>
            <tbody>
              <c:forEach var="m" items="${r.items}">
                <tr>
                  <td class="nowrap muted small"><c:out value="${m.when}"/></td>
                  <td><a class="link-plain" href="${ctx}/products/${m.productId}"><strong><c:out value="${m.productName}"/></strong></a>
                    <span class="muted small">· <c:out value="${m.sku}"/></span>
                    <c:if test="${not empty m.notes}"><br><span class="muted small"><c:out value="${m.notes}"/></span></c:if></td>
                  <td><span class="move-type move-${m.type}"><c:out value="${m.typeLabel}"/></span></td>
                  <td class="num"><strong class="${m.increase ? 'plus' : 'minus'}"><c:out value="${m.increase ? '+' : ''}${m.change}"/></strong></td>
                  <td class="num muted nowrap"><c:out value="${m.previousQuantity}"/> → <strong><c:out value="${m.newQuantity}"/></strong></td>
                  <td><c:choose>
                    <c:when test="${not empty m.saleId}"><a class="pill" href="${ctx}/sales/${m.saleId}"><c:out value="${m.reference}"/></a></c:when>
                    <c:otherwise><span class="muted small"><c:out value="${m.reference}"/></span></c:otherwise></c:choose></td>
                  <td class="small"><c:out value="${m.userName}"/></td>
                </tr>
              </c:forEach>
            </tbody>
          </table>
        </div>
        <c:set var="pagerBase" value="${ctx}/inventory/movements?${query.queryWithoutPage}"/>
        <%@ include file="/WEB-INF/views/common/pager.jspf" %>
      </c:otherwise>
    </c:choose>
  </article>

<%@ include file="/WEB-INF/views/common/shell-end.jspf" %>
</body>
</html>
