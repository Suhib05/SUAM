<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="s" value="${sale}"/>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <title><c:out value="${s.number}"/> · SUAM</title>
</head>
<body>
<%@ include file="/WEB-INF/views/common/shell-start.jspf" %>
<%@ include file="/WEB-INF/views/common/flash.jspf" %>

  <c:choose>
    <c:when test="${justCompleted}">
      <article class="card done-banner">
        <span class="auth-icon ok"><ui:icon name="check"/></span>
        <div class="grow"><h2>Sale completed</h2>
          <p class="muted"><c:out value="${s.number}"/> · <fmt:formatNumber value="${s.total}" type="currency" currencyCode="${currency}"/> · stock updated</p></div>
        <a class="btn" href="${ctx}/sales/${s.id}/receipt" target="_blank" rel="noopener"><ui:icon name="printer"/>Print receipt</a>
        <a class="btn btn-primary" href="${ctx}/sales/new" autofocus><ui:icon name="cart"/>Next sale</a>
      </article>
    </c:when>
    <c:otherwise><a class="back-link" href="${ctx}/sales"><ui:icon name="arrow-left"/>Back to sales</a></c:otherwise>
  </c:choose>

  <div class="detail-grid">
    <article class="card">
      <header class="card-head">
        <h3><ui:icon name="cart"/><c:out value="${s.number}"/>
          <span class="status ${s.cancelled ? 'status-out' : 'status-in'}"><c:out value="${s.cancelled ? 'Cancelled' : 'Completed'}"/></span></h3>
        <a class="btn btn-small" href="${ctx}/sales/${s.id}/receipt" target="_blank" rel="noopener"><ui:icon name="printer"/>Receipt</a>
      </header>
      <div class="table-wrap">
        <table class="table">
          <thead><tr><th>Product</th><th class="num">Qty</th><th class="num">Price</th><th class="num">Total</th></tr></thead>
          <tbody>
            <c:forEach var="l" items="${s.lines}">
              <tr><td><a class="product-cell" href="${ctx}/products/${l.productId}">
                  <span class="thumb thumb-sm"><ui:garment category="${l.category}" colour="${l.colour}"/></span>
                  <span><strong><c:out value="${l.name}"/></strong><span class="muted small mono"><c:out value="${l.sku}"/></span></span></a></td>
                <td class="num"><c:out value="${l.quantity}"/></td>
                <td class="num"><fmt:formatNumber value="${l.unitPrice}" type="currency" currencyCode="${s.currency}"/></td>
                <td class="num"><strong><fmt:formatNumber value="${l.lineTotal}" type="currency" currencyCode="${s.currency}"/></strong></td></tr>
            </c:forEach>
          </tbody>
          <tfoot><tr><td colspan="3" class="num">Total</td>
            <td class="num big-total ${s.cancelled ? 'struck' : ''}"><fmt:formatNumber value="${s.total}" type="currency" currencyCode="${s.currency}"/></td></tr></tfoot>
        </table>
      </div>
    </article>

    <div class="side-stack">
      <article class="card">
        <dl class="kv">
          <div><dt>Date</dt><dd><c:out value="${s.when}"/></dd></div>
          <div><dt>Payment</dt><dd><c:out value="${s.paymentLabel}"/></dd></div>
          <div><dt>Items</dt><dd><c:out value="${s.itemCount}"/></dd></div>
          <div><dt>Processed by</dt><dd><c:out value="${s.processedBy}"/></dd></div>
          <div><dt>Customer</dt><dd><c:choose>
            <c:when test="${s.walkIn}">Walk-in</c:when>
            <c:otherwise><a class="link" href="${ctx}/customers/${s.customerId}"><c:out value="${s.customerName}"/></a></c:otherwise></c:choose></dd></div>
          <c:if test="${not empty s.notes}"><div><dt>Notes</dt><dd><c:out value="${s.notes}"/></dd></div></c:if>
          <c:if test="${s.cancelled}"><div><dt>Cancelled</dt><dd><c:out value="${s.cancelledWhen}"/> by <c:out value="${s.cancelledBy}"/></dd></div></c:if>
        </dl>
      </article>

      <c:if test="${currentUser.admin and not s.cancelled}">
        <article class="card danger-zone">
          <header class="card-head slim"><h3><ui:icon name="alert"/>Cancel this sale</h3></header>
          <p class="muted small">Returns every item to stock and records a reversal. The sale stays in history, marked cancelled.</p>
          <form method="post" action="${ctx}/sales/${s.id}/cancel" class="form tight" data-confirm="Cancel ${s.number} and return its items to stock?">
            <input type="hidden" name="_csrf" value="${csrfToken}">
            <input type="text" name="reason" required maxlength="150" placeholder="Reason (e.g. customer changed their mind)" aria-label="Reason">
            <button type="submit" class="btn btn-danger-ghost">Cancel sale</button>
          </form>
        </article>
      </c:if>
    </div>
  </div>

<%@ include file="/WEB-INF/views/common/shell-end.jspf" %>
</body>
</html>
