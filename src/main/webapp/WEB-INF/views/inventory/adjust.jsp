<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="mode" value="${empty param.mode ? 'ADD' : param.mode}"/>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <title>Adjust stock · SUAM</title>
</head>
<body>
<%@ include file="/WEB-INF/views/common/shell-start.jspf" %>

  <a class="back-link" href="${not empty product ? ctx += '/products/' += product.id : ctx += '/inventory'}"><ui:icon name="arrow-left"/>Back</a>
  <article class="card form-card narrow">
    <header class="card-head"><h3><ui:icon name="sliders"/>Adjust stock</h3></header>
    <p class="muted">Use this for counts, damage, loss or found items. Deliveries from suppliers go through
      <a class="link" href="${ctx}/purchase-orders">Purchase Orders</a>, and sales deduct stock automatically.</p>
    <c:if test="${not empty error}"><div class="flash flash-error" role="alert"><c:out value="${error}"/></div></c:if>

    <form method="post" action="${ctx}/inventory/adjust" class="form tight">
      <input type="hidden" name="_csrf" value="${csrfToken}">
      <label class="field"><span>Product</span>
        <select name="product" required>
          <option value="">Choose a product…</option>
          <c:forEach var="o" items="${products}">
            <option value="${o.id}" ${(not empty product and product.id == o.id) or param.product == o.id ? 'selected' : ''}>
              <c:out value="${o.name}"/> · <c:out value="${o.sku}"/> — <c:out value="${o.stockQuantity}"/> on hand</option>
          </c:forEach>
        </select></label>
      <c:if test="${not empty product}">
        <div class="stock-now"><span class="thumb thumb-sm"><ui:garment category="${product.categoryName}" colour="${product.colour}"/></span>
          <span>Currently <strong><c:out value="${product.stockQuantity}"/></strong> on hand · reorder at <c:out value="${product.reorderLevel}"/></span></div>
      </c:if>

      <fieldset class="plain">
        <legend class="field-label">What happened?</legend>
        <div class="segmented">
          <label><input type="radio" name="mode" value="ADD" ${mode == 'ADD' ? 'checked' : ''}><span>+ Add units</span></label>
          <label><input type="radio" name="mode" value="REMOVE" ${mode == 'REMOVE' ? 'checked' : ''}><span>− Remove units</span></label>
          <label><input type="radio" name="mode" value="SET" ${mode == 'SET' ? 'checked' : ''}><span>= Set to counted</span></label>
        </div>
      </fieldset>
      <label class="field"><span>Quantity</span>
        <input type="number" name="quantity" min="0" max="100000" step="1" required value="${fn:escapeXml(param.quantity)}" inputmode="numeric"></label>
      <label class="field"><span>Reason</span>
        <select name="reason" required>
          <option value="">Choose a reason…</option>
          <c:forEach var="e" items="${reasons}"><option value="${e.key}" ${param.reason == e.key ? 'selected' : ''}><c:out value="${e.value}"/></option></c:forEach>
        </select></label>
      <label class="field"><span>Note <em class="muted">(optional, required for “Other”)</em></span>
        <input type="text" name="note" maxlength="200" value="${fn:escapeXml(param.note)}" placeholder="e.g. Torn seam found during count"></label>
      <div class="form-actions">
        <a class="btn" href="${ctx}/inventory">Cancel</a>
        <button type="submit" class="btn btn-primary">Save adjustment</button>
      </div>
    </form>
    <p class="muted small">Stock can never go below zero. Every adjustment is recorded in the movement history and the audit log.</p>
  </article>

<%@ include file="/WEB-INF/views/common/shell-end.jspf" %>
</body>
</html>
