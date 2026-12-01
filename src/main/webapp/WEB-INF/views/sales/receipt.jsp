<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="s" value="${sale}"/>
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <link rel="icon" type="image/svg+xml" href="${ctx}/assets/images/favicon.svg">
  <link rel="stylesheet" href="${ctx}/assets/css/receipt.css?v=${assetVersion}">
  <title>Receipt <c:out value="${s.number}"/></title>
</head>
<body>
  <div class="toolbar">
    <button type="button" class="js-print">Print receipt</button>
    <a href="${ctx}/sales/${s.id}">Back to sale</a>
  </div>
  <main class="receipt">
    <header>
      <svg class="mark" viewBox="0 0 48 48" aria-hidden="true"><path d="M33.5 13.5H21a6.25 6.25 0 0 0 0 12.5h6a6.25 6.25 0 0 1 0 12.5H14.5" fill="none" stroke="currentColor" stroke-width="5.2" stroke-linecap="round" stroke-linejoin="round"/><circle cx="35.5" cy="38.5" r="3" fill="#9A704C"/></svg>
      <h1><c:out value="${business.business_name}"/></h1>
      <p><c:out value="${business.business_address}"/></p>
      <p><c:out value="${business.business_phone}"/><c:if test="${not empty business.business_email}"> · <c:out value="${business.business_email}"/></c:if></p>
    </header>
    <c:if test="${s.cancelled}"><div class="void">CANCELLED</div></c:if>
    <dl class="meta">
      <div><dt>Receipt</dt><dd><c:out value="${s.number}"/></dd></div>
      <div><dt>Date</dt><dd><c:out value="${s.when}"/></dd></div>
      <div><dt>Served by</dt><dd><c:out value="${s.processedBy}"/></dd></div>
      <div><dt>Customer</dt><dd><c:out value="${s.walkIn ? 'Walk-in' : s.customerName}"/></dd></div>
    </dl>
    <table>
      <thead><tr><th>Item</th><th>Qty</th><th>Total</th></tr></thead>
      <tbody>
        <c:forEach var="l" items="${s.lines}">
          <tr><td><c:out value="${l.name}"/><small><c:out value="${l.sku}"/> · <fmt:formatNumber value="${l.unitPrice}" type="currency" currencyCode="${s.currency}"/></small></td>
            <td><c:out value="${l.quantity}"/></td>
            <td><fmt:formatNumber value="${l.lineTotal}" type="currency" currencyCode="${s.currency}"/></td></tr>
        </c:forEach>
      </tbody>
    </table>
    <div class="total"><span>Total (<c:out value="${s.currency}"/>)</span><strong><fmt:formatNumber value="${s.total}" type="currency" currencyCode="${s.currency}"/></strong></div>
    <p class="paid">Paid by <c:out value="${s.paymentLabel}"/> · <c:out value="${s.itemCount}"/> item<c:if test="${s.itemCount != 1}">s</c:if></p>
    <footer><c:out value="${business.receipt_footer}"/></footer>
  </main>
  <script src="${ctx}/assets/js/suam.js?v=${assetVersion}"></script>
</body>
</html>
