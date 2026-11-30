<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <title><c:out value="${po.number}"/> · SUAM</title>
</head>
<body>
<%@ include file="/WEB-INF/views/common/shell-start.jspf" %>
<%@ include file="/WEB-INF/views/common/flash.jspf" %>

  <a class="back-link" href="${ctx}/purchase-orders"><ui:icon name="arrow-left"/>Back to purchase orders</a>

  <article class="card po-head">
    <div class="grow">
      <h2><c:out value="${po.number}"/> <span class="po-status po-${po.status}"><c:out value="${po.statusLabel}"/></span>
        <c:if test="${po.overdue}"><span class="tag tag-warn">Overdue</span></c:if></h2>
      <p class="muted"><a class="link" href="${ctx}/suppliers/${po.supplierId}"><c:out value="${po.supplierName}"/></a>
        · created <c:out value="${po.createdLabel}"/> by <c:out value="${po.createdBy}"/>
        <c:if test="${not empty po.notes}"> · <c:out value="${po.notes}"/></c:if></p>
      <ol class="steps">
        <li class="${po.draft ? 'is-current' : 'is-done'}">Draft</li>
        <li class="${po.status == 'ORDERED' ? 'is-current' : (po.status == 'PARTIALLY_RECEIVED' or po.status == 'RECEIVED') ? 'is-done' : ''}">Ordered</li>
        <li class="${po.status == 'PARTIALLY_RECEIVED' ? 'is-current' : po.status == 'RECEIVED' ? 'is-done' : ''}">Receiving</li>
        <li class="${po.status == 'RECEIVED' ? 'is-done' : ''}">Received</li>
      </ol>
    </div>
    <dl class="profile-facts">
      <div><dt>Ordered on</dt><dd><c:out value="${po.orderDateLabel}"/></dd></div>
      <div><dt>Expected</dt><dd><c:out value="${po.expectedDateLabel}"/></dd></div>
      <div><dt>Received</dt><dd><c:out value="${po.unitsReceived}"/> / <c:out value="${po.unitsOrdered}"/> units</dd></div>
      <div><dt>Total</dt><dd><fmt:formatNumber value="${po.total}" type="currency" currencyCode="${currency}"/></dd></div>
    </dl>
    <div class="hero-actions">
      <c:if test="${po.draft}">
        <form method="post" action="${ctx}/purchase-orders/${po.id}/order" data-confirm="Place ${po.number} with ${fn:escapeXml(po.supplierName)}?">
          <input type="hidden" name="_csrf" value="${csrfToken}">
          <button type="submit" class="btn btn-primary" ${empty po.lines ? 'disabled' : ''}><ui:icon name="check"/>Place order</button>
        </form>
      </c:if>
      <c:if test="${po.cancellable}">
        <form method="post" action="${ctx}/purchase-orders/${po.id}/cancel" data-confirm="Cancel ${po.number}?">
          <input type="hidden" name="_csrf" value="${csrfToken}">
          <button type="submit" class="btn btn-danger-ghost">Cancel order</button>
        </form>
      </c:if>
    </div>
  </article>

  <%-- Lines (and the receiving form when the order is out) --%>
  <article class="card">
    <header class="card-head"><h3><ui:icon name="boxes"/><c:out value="${po.receivable ? 'Record a delivery' : 'Products'}"/></h3></header>
    <c:if test="${po.receivable}"><p class="muted small">Enter how many of each product arrived in this delivery. Leave 0 for anything that didn't come — the order stays open until everything is received.</p></c:if>
    <c:choose>
      <c:when test="${empty po.lines}"><p class="empty">No products yet. Add the first one below.</p></c:when>
      <c:otherwise>
        <c:if test="${po.receivable}"><form method="post" action="${ctx}/purchase-orders/${po.id}/receive" id="receive-form"><input type="hidden" name="_csrf" value="${csrfToken}"></form></c:if>
        <div class="table-wrap"><table class="table">
          <thead><tr><th>Product</th><th class="num">Ordered</th><th class="num">Received</th><th class="num">Unit cost</th><th class="num">Line total</th>
            <c:if test="${po.receivable}"><th class="num">Arrived now</th></c:if><c:if test="${po.draft}"><th class="actions-col"></th></c:if></tr></thead>
          <tbody>
            <c:forEach var="l" items="${po.lines}">
              <tr>
                <td><a class="product-cell" href="${ctx}/products/${l.productId}"><span><strong><c:out value="${l.name}"/></strong>
                  <span class="muted small mono"><c:out value="${l.sku}"/> · <c:out value="${l.stock}"/> in stock</span></span></a></td>
                <td class="num"><c:out value="${l.ordered}"/></td>
                <td class="num"><c:out value="${l.received}"/><c:if test="${l.outstanding == 0}"> <span class="plus">✓</span></c:if></td>
                <td class="num"><fmt:formatNumber value="${l.unitCost}" type="currency" currencyCode="${currency}"/></td>
                <td class="num"><fmt:formatNumber value="${l.lineTotal}" type="currency" currencyCode="${currency}"/></td>
                <c:if test="${po.receivable}"><td class="num">
                  <c:choose>
                    <c:when test="${l.outstanding > 0}"><input type="number" class="qty" name="recv_${l.id}" form="receive-form" min="0" max="${l.outstanding}" value="0" aria-label="Units of ${fn:escapeXml(l.name)} received">
                      <span class="muted small">of <c:out value="${l.outstanding}"/></span></c:when>
                    <c:otherwise><span class="muted small">Complete</span></c:otherwise>
                  </c:choose></td></c:if>
                <c:if test="${po.draft}"><td class="actions-col">
                  <form method="post" action="${ctx}/purchase-orders/${po.id}/lines/${l.id}/remove">
                    <input type="hidden" name="_csrf" value="${csrfToken}">
                    <button type="submit" class="icon-link" title="Remove"><ui:icon name="x"/></button></form></td></c:if>
              </tr>
            </c:forEach>
          </tbody>
        </table></div>
        <c:if test="${po.receivable}">
          <div class="receive-bar">
            <input type="text" name="notes" form="receive-form" maxlength="255" placeholder="Delivery note (optional), e.g. packing slip #4471" aria-label="Delivery note">
            <button type="submit" form="receive-form" class="btn btn-primary"><ui:icon name="boxes"/>Receive into stock</button>
          </div>
        </c:if>
      </c:otherwise>
    </c:choose>

    <c:if test="${po.draft}">
      <form method="post" action="${ctx}/purchase-orders/${po.id}/lines" class="add-line">
        <input type="hidden" name="_csrf" value="${csrfToken}">
        <select name="product" required aria-label="Product">
          <option value="">Add a product…</option>
          <c:forEach var="p" items="${products}"><option value="${p.id}"><c:out value="${p.name}"/> · <c:out value="${p.sku}"/> (<c:out value="${p.stockQuantity}"/> in stock)</option></c:forEach>
        </select>
        <input type="number" name="quantity" min="1" max="100000" value="10" required aria-label="Quantity" class="qty">
        <span class="input-prefix small-prefix"><b>$</b><input type="text" name="cost" inputmode="decimal" required placeholder="Unit cost" aria-label="Unit cost" maxlength="12"></span>
        <button type="submit" class="btn"><ui:icon name="plus-circle"/>Add</button>
      </form>
    </c:if>
  </article>

  <c:if test="${not empty po.receipts}">
    <article class="card">
      <header class="card-head"><h3><ui:icon name="activity"/>Deliveries</h3></header>
      <ul class="timeline">
        <c:forEach var="rc" items="${po.receipts}">
          <li><span class="dot-tone tone-ok"></span>
            <span class="timeline-what"><strong><c:out value="${rc.units}"/> units</strong> — <c:out value="${rc.summary}"/>
              <c:if test="${not empty rc.notes}"><span class="muted"> · <c:out value="${rc.notes}"/></span></c:if></span>
            <span class="muted small nowrap"><c:out value="${rc.when}"/> · <c:out value="${rc.receivedBy}"/></span></li>
        </c:forEach>
      </ul>
    </article>
  </c:if>

<%@ include file="/WEB-INF/views/common/shell-end.jspf" %>
</body>
</html>
