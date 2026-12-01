<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <title>New sale · SUAM</title>
</head>
<body>
<%@ include file="/WEB-INF/views/common/shell-start.jspf" %>
<%@ include file="/WEB-INF/views/common/flash.jspf" %>

<div class="pos-layout">
  <%-- ============================ left: find products ============================ --%>
  <section class="pos-left">
    <article class="card">
      <form method="post" action="${ctx}/sales/cart/add" class="scan">
        <input type="hidden" name="_csrf" value="${csrfToken}">
        <ui:icon name="search"/>
        <input type="text" name="sku" placeholder="Scan a barcode / type a SKU, or search by name…" maxlength="100"
               autocomplete="off" autofocus aria-label="Scan or search" value="${fn:escapeXml(q)}">
        <button type="submit" class="btn btn-primary">Add</button>
      </form>
      <p class="muted small scan-hint">An exact SKU (e.g. <span class="mono">TEE-001</span>) goes straight into the cart. Anything else searches.</p>

      <header class="card-head slim">
        <h3><c:choose><c:when test="${not empty q}">Results for “<c:out value="${q}"/>”</c:when><c:otherwise>Products</c:otherwise></c:choose></h3>
        <c:if test="${not empty q}"><a class="link small" href="${ctx}/sales/new">Clear search</a></c:if>
      </header>
      <c:choose>
        <c:when test="${empty productResults}"><p class="empty">No products match. Try part of the name or SKU.</p></c:when>
        <c:otherwise>
          <ul class="pos-grid">
            <c:forEach var="p" items="${productResults}">
              <li class="pos-item ${p.stockQuantity == 0 ? 'is-out' : ''}">
                <span class="thumb"><ui:garment category="${p.categoryName}" colour="${p.colour}"/></span>
                <strong><c:out value="${p.name}"/></strong>
                <span class="muted small mono"><c:out value="${p.sku}"/></span>
                <span class="pos-price"><fmt:formatNumber value="${p.price}" type="currency" currencyCode="${currency}"/></span>
                <span class="status status-${fn:toLowerCase(p.stockStatus)} small">
                  <c:out value="${p.stockQuantity == 0 ? 'Out of stock' : p.stockQuantity += ' in stock'}"/></span>
                <form method="post" action="${ctx}/sales/cart/add">
                  <input type="hidden" name="_csrf" value="${csrfToken}">
                  <input type="hidden" name="product" value="${p.id}">
                  <button type="submit" class="btn btn-small btn-block" ${p.stockQuantity == 0 ? 'disabled' : ''}>
                    <ui:icon name="plus-circle"/>Add</button>
                </form>
              </li>
            </c:forEach>
          </ul>
        </c:otherwise>
      </c:choose>
    </article>
  </section>

  <%-- ============================ right: the cart ============================ --%>
  <aside class="pos-right">
    <article class="card cart">
      <header class="card-head slim">
        <h3><ui:icon name="cart"/>Cart <c:if test="${cart.units > 0}"><span class="tag"><c:out value="${cart.units}"/> item<c:if test="${cart.units != 1}">s</c:if></span></c:if></h3>
        <c:if test="${not empty cart.lines}">
          <form method="post" action="${ctx}/sales/cart/clear" data-confirm="Empty the cart?">
            <input type="hidden" name="_csrf" value="${csrfToken}">
            <button type="submit" class="link small btn-reset">Clear</button>
          </form>
        </c:if>
      </header>

      <%-- Customer --%>
      <div class="cart-customer">
        <c:choose>
          <c:when test="${not empty customer}">
            <span class="avatar avatar-sm"><c:out value="${customer.initials}"/></span>
            <span class="grow"><strong><c:out value="${customer.fullName}"/></strong><br>
              <span class="muted small"><c:out value="${customer.orders}"/> previous order<c:if test="${customer.orders != 1}">s</c:if></span></span>
            <form method="post" action="${ctx}/sales/cart/customer">
              <input type="hidden" name="_csrf" value="${csrfToken}"><input type="hidden" name="customer" value="walkin">
              <button type="submit" class="link small btn-reset">Change</button>
            </form>
          </c:when>
          <c:otherwise>
            <span class="avatar avatar-sm muted-avatar"><ui:icon name="user"/></span>
            <span class="grow"><strong>Walk-in customer</strong><br><span class="muted small">Optional: attach a customer</span></span>
          </c:otherwise>
        </c:choose>
      </div>
      <c:if test="${empty customer}">
        <form method="get" action="${ctx}/sales/new" class="cust-search">
          <c:if test="${not empty q}"><input type="hidden" name="q" value="${fn:escapeXml(q)}"></c:if>
          <input type="search" name="cq" value="${fn:escapeXml(cq)}" placeholder="Find customer by name, email or phone" maxlength="100" aria-label="Find customer">
          <button type="submit" class="btn btn-small">Find</button>
        </form>
        <c:if test="${not empty cq}">
          <ul class="cust-results">
            <c:forEach var="cu" items="${customerResults}">
              <li><form method="post" action="${ctx}/sales/cart/customer">
                <input type="hidden" name="_csrf" value="${csrfToken}"><input type="hidden" name="customer" value="${cu.id}">
                <button type="submit" class="cust-pick"><strong><c:out value="${cu.fullName}"/></strong>
                  <span class="muted small"><c:out value="${empty cu.email ? cu.phone : cu.email}"/></span></button>
              </form></li>
            </c:forEach>
            <c:if test="${empty customerResults}"><li class="muted small">No match.</li></c:if>
          </ul>
          <details class="new-cust">
            <summary class="link small">+ Add a new customer</summary>
            <form method="post" action="${ctx}/sales/cart/new-customer" class="form tight">
              <input type="hidden" name="_csrf" value="${csrfToken}">
              <input type="text" name="fullName" placeholder="Full name" required maxlength="120" aria-label="Full name">
              <input type="email" name="email" placeholder="Email (optional)" maxlength="254" aria-label="Email">
              <input type="tel" name="phone" placeholder="Phone (optional)" maxlength="30" aria-label="Phone">
              <button type="submit" class="btn btn-small">Save &amp; attach</button>
            </form>
          </details>
        </c:if>
      </c:if>

      <%-- Lines --%>
      <c:choose>
        <c:when test="${empty cart.lines}">
          <div class="cart-empty"><ui:icon name="cart"/><p>Scan or add products to start a sale.</p></div>
        </c:when>
        <c:otherwise>
          <form method="post" action="${ctx}/sales/cart/update" class="cart-form">
            <input type="hidden" name="_csrf" value="${csrfToken}">
            <button type="submit" name="go" value="update" class="sr-only" tabindex="-1">Update</button>
            <ul class="cart-lines">
              <c:forEach var="l" items="${lines}">
                <li class="${not empty l.problem ? 'has-problem' : ''}">
                  <span class="thumb thumb-sm"><ui:garment category="${l.category}" colour="${l.colour}"/></span>
                  <span class="grow"><strong><c:out value="${l.name}"/></strong><br>
                    <span class="muted small"><fmt:formatNumber value="${l.unitPrice}" type="currency" currencyCode="${currency}"/> each</span>
                    <c:if test="${not empty l.problem}"><br><span class="err"><c:out value="${l.problem}"/></span></c:if></span>
                  <input type="number" name="qty_${l.productId}" value="${l.quantity}" min="0" max="999" class="qty" aria-label="Quantity of ${fn:escapeXml(l.name)}">
                  <span class="line-total"><fmt:formatNumber value="${l.lineTotal}" type="currency" currencyCode="${currency}"/></span>
                  <button type="submit" name="remove" value="${l.productId}" class="icon-link" title="Remove ${fn:escapeXml(l.name)}"><ui:icon name="x"/></button>
                </li>
              </c:forEach>
            </ul>
            <button type="submit" name="go" value="update" class="link small btn-reset update-link">Update quantities</button>

            <fieldset class="plain pay">
              <legend class="field-label">Payment</legend>
              <div class="segmented">
                <label><input type="radio" name="payment" value="CARD" ${cart.paymentMethod == 'CARD' ? 'checked' : ''}><span>Card</span></label>
                <label><input type="radio" name="payment" value="CASH" ${cart.paymentMethod == 'CASH' ? 'checked' : ''}><span>Cash</span></label>
                <label><input type="radio" name="payment" value="OTHER" ${cart.paymentMethod == 'OTHER' ? 'checked' : ''}><span>Other</span></label>
              </div>
            </fieldset>
            <input type="text" name="notes" value="${fn:escapeXml(cart.notes)}" maxlength="255" placeholder="Note (optional)" class="cart-notes" aria-label="Note">

            <div class="cart-total"><span>Total</span><strong><fmt:formatNumber value="${cartTotal}" type="currency" currencyCode="${currency}"/></strong></div>
            <button type="submit" name="go" value="checkout" class="btn btn-primary btn-block btn-big" ${cartHasProblems ? 'disabled' : ''}>
              <ui:icon name="check"/>Complete sale</button>
            <c:if test="${cartHasProblems}"><p class="err small center">Fix the highlighted lines first.</p></c:if>
          </form>
        </c:otherwise>
      </c:choose>
    </article>
  </aside>
</div>

<%@ include file="/WEB-INF/views/common/shell-end.jspf" %>
</body>
</html>
