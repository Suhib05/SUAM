<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="p" value="${product}"/>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <title><c:out value="${p.name}"/> · SUAM</title>
</head>
<body>
<%@ include file="/WEB-INF/views/common/shell-start.jspf" %>
<%@ include file="/WEB-INF/views/common/flash.jspf" %>

  <a class="back-link" href="${ctx}/products"><ui:icon name="arrow-left"/>Back to products</a>

  <article class="card product-hero">
    <span class="thumb thumb-lg"><ui:garment category="${p.categoryName}" colour="${p.colour}"/></span>
    <div class="hero-text">
      <div class="hero-tags">
        <span class="tag"><c:out value="${p.categoryName}"/></span>
        <c:choose>
          <c:when test="${not p.active}"><span class="status status-muted">Inactive</span></c:when>
          <c:otherwise><span class="status status-${fn:toLowerCase(p.stockStatus)}"><c:out value="${p.stockLabel}"/></span></c:otherwise>
        </c:choose>
      </div>
      <h2><c:out value="${p.name}"/></h2>
      <p class="muted">SKU <span class="mono"><c:out value="${p.sku}"/></span></p>
      <c:if test="${not empty p.description}"><p class="hero-desc"><c:out value="${p.description}"/></p></c:if>
    </div>
    <c:if test="${currentUser.admin}">
      <div class="hero-actions">
        <a class="btn btn-primary" href="${ctx}/products/${p.id}/edit"><ui:icon name="edit"/>Edit</a>
        <a class="btn" href="${ctx}/inventory/adjust?product=${p.id}"><ui:icon name="sliders"/>Adjust stock</a>
        <c:choose>
          <c:when test="${p.active}">
            <form method="post" action="${ctx}/products/${p.id}/deactivate" data-confirm="Deactivate this product? It will be hidden from sales but its history is kept.">
              <input type="hidden" name="_csrf" value="${csrfToken}">
              <button type="submit" class="btn btn-danger-ghost">Deactivate</button>
            </form>
          </c:when>
          <c:otherwise>
            <form method="post" action="${ctx}/products/${p.id}/activate">
              <input type="hidden" name="_csrf" value="${csrfToken}">
              <button type="submit" class="btn">Reactivate</button>
            </form>
          </c:otherwise>
        </c:choose>
      </div>
    </c:if>
  </article>

  <section class="stat-row">
    <div class="stat"><span class="stat-label">Price</span><span class="stat-value"><fmt:formatNumber value="${p.price}" type="currency" currencyCode="${currency}"/></span></div>
    <div class="stat ${p.stockStatus == 'IN' ? '' : 'stat-alert'}"><span class="stat-label">In stock</span><span class="stat-value"><c:out value="${p.stockQuantity}"/></span><span class="stat-sub">units</span></div>
    <div class="stat"><span class="stat-label">Reorder level</span><span class="stat-value"><c:out value="${p.reorderLevel}"/></span><span class="stat-sub">units</span></div>
    <div class="stat"><span class="stat-label">Sold · last 30 days</span><span class="stat-value"><c:out value="${unitsSold30}"/></span><span class="stat-sub">in <c:out value="${salesCount30}"/> sale<c:if test="${salesCount30 != 1}">s</c:if></span></div>
  </section>

  <article class="card">
    <header class="card-head">
      <h3><ui:icon name="clipboard"/>Stock history</h3>
      <a class="link small" href="${ctx}/inventory/movements?product=${p.id}">Full history <ui:icon name="arrow-right"/></a>
    </header>
    <c:choose>
      <c:when test="${empty movements}"><p class="empty">No stock movements yet.</p></c:when>
      <c:otherwise>
        <div class="table-wrap">
          <table class="table">
            <thead><tr><th>When</th><th>Type</th><th class="num">Change</th><th class="num">Before</th><th class="num">After</th><th>Reference</th><th>By</th></tr></thead>
            <tbody>
              <c:forEach var="m" items="${movements}">
                <tr>
                  <td class="nowrap"><c:out value="${m.when}"/></td>
                  <td><span class="mv mv-${fn:toLowerCase(m.type)}"><c:out value="${m.typeLabel}"/></span></td>
                  <td class="num"><strong class="${m.increase ? 'pos' : 'neg'}"><c:out value="${m.increase ? '+' : ''}${m.change}"/></strong></td>
                  <td class="num muted"><c:out value="${m.previousQuantity}"/></td>
                  <td class="num"><c:out value="${m.newQuantity}"/></td>
                  <td>
                    <c:choose>
                      <c:when test="${m.saleId != null}"><a class="pill" href="${ctx}/sales/${m.saleId}"><c:out value="${m.reference}"/></a></c:when>
                      <c:otherwise><c:out value="${m.reference}"/></c:otherwise>
                    </c:choose>
                    <c:if test="${not empty m.notes}"><span class="muted small"> <c:out value="${m.notes}"/></span></c:if>
                  </td>
                  <td class="muted"><c:out value="${m.userName}"/></td>
                </tr>
              </c:forEach>
            </tbody>
          </table>
        </div>
      </c:otherwise>
    </c:choose>
  </article>

<%@ include file="/WEB-INF/views/common/shell-end.jspf" %>
</body>
</html>
