<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="c" value="${customer}"/>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <title><c:out value="${c.fullName}"/> · SUAM</title>
</head>
<body>
<%@ include file="/WEB-INF/views/common/shell-start.jspf" %>
<%@ include file="/WEB-INF/views/common/flash.jspf" %>

  <a class="back-link" href="${ctx}/customers"><ui:icon name="arrow-left"/>Back to customers</a>
  <article class="card profile-hero">
    <span class="avatar avatar-xl"><c:out value="${c.initials}"/></span>
    <div class="profile-hero-text">
      <h2><c:out value="${c.fullName}"/></h2>
      <p class="muted"><c:out value="${empty c.email ? 'No email' : c.email}"/> · <c:out value="${empty c.phone ? 'No phone' : c.phone}"/></p>
      <div class="badges"><span class="tag">Customer since <c:out value="${c.since}"/></span></div>
    </div>
    <dl class="profile-facts">
      <div><dt>Orders</dt><dd><c:out value="${c.orders}"/></dd></div>
      <div><dt>Total spent</dt><dd><fmt:formatNumber value="${c.totalSpent}" type="currency" currencyCode="${currency}"/></dd></div>
      <div><dt>Average order</dt><dd><fmt:formatNumber value="${c.averageOrder}" type="currency" currencyCode="${currency}"/></dd></div>
      <div><dt>Last purchase</dt><dd><c:out value="${c.lastPurchaseLabel}"/></dd></div>
    </dl>
    <a class="btn" href="${ctx}/customers/${c.id}/edit"><ui:icon name="edit"/>Edit</a>
  </article>

  <article class="card">
    <header class="card-head"><h3><ui:icon name="cart"/>Purchase history</h3>
      <a class="link" href="${ctx}/sales?customer=${c.id}">Open in Sales <ui:icon name="arrow-right"/></a></header>
    <c:choose>
      <c:when test="${empty purchases}"><p class="empty">No purchases yet.</p></c:when>
      <c:otherwise>
        <div class="table-wrap"><table class="table">
          <thead><tr><th>Sale #</th><th>Date</th><th class="num">Items</th><th>Payment</th><th class="num">Total</th></tr></thead>
          <tbody>
            <c:forEach var="s" items="${purchases}">
              <tr class="js-row-link ${s.cancelled ? 'is-cancelled' : ''}" data-href="${ctx}/sales/${s.id}">
                <td><a class="pill" href="${ctx}/sales/${s.id}"><c:out value="${s.number}"/></a><c:if test="${s.cancelled}"><span class="tag tag-muted">Cancelled</span></c:if></td>
                <td class="small"><c:out value="${s.when}"/></td>
                <td class="num"><c:out value="${s.itemCount}"/></td>
                <td><c:out value="${s.paymentLabel}"/></td>
                <td class="num"><strong><fmt:formatNumber value="${s.total}" type="currency" currencyCode="${currency}"/></strong></td>
              </tr>
            </c:forEach>
          </tbody>
        </table></div>
      </c:otherwise>
    </c:choose>
  </article>

<%@ include file="/WEB-INF/views/common/shell-end.jspf" %>
</body>
</html>
