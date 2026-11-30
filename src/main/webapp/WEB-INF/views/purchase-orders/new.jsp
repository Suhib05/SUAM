<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <title>New purchase order · SUAM</title>
</head>
<body>
<%@ include file="/WEB-INF/views/common/shell-start.jspf" %>
<%@ include file="/WEB-INF/views/common/flash.jspf" %>

  <a class="back-link" href="${ctx}/purchase-orders"><ui:icon name="arrow-left"/>Back to purchase orders</a>
  <article class="card form-card narrow">
    <header class="card-head"><h3><ui:icon name="file"/>New purchase order</h3></header>
    <ol class="steps"><li class="is-current">Supplier</li><li>Products</li><li>Place order</li><li>Receive</li></ol>
    <c:choose>
      <c:when test="${empty suppliers}">
        <p class="muted">You need an active supplier first.</p>
        <a class="btn btn-primary" href="${ctx}/suppliers/new">Add a supplier</a>
      </c:when>
      <c:otherwise>
        <form method="post" action="${ctx}/purchase-orders/new" class="form tight">
          <input type="hidden" name="_csrf" value="${csrfToken}">
          <label class="field"><span>Supplier</span>
            <select name="supplier" required>
              <option value="">Choose a supplier…</option>
              <c:forEach var="s" items="${suppliers}"><option value="${s.id}" ${selectedSupplier == s.id ? 'selected' : ''}><c:out value="${s.companyName}"/></option></c:forEach>
            </select></label>
          <label class="field"><span>Expected delivery <em class="muted">(optional)</em></span><input type="date" name="expected"></label>
          <label class="field"><span>Notes <em class="muted">(optional)</em></span><input type="text" name="notes" maxlength="255" placeholder="e.g. Spring restock"></label>
          <div class="form-actions"><button type="submit" class="btn btn-primary">Create draft &amp; add products</button></div>
        </form>
      </c:otherwise>
    </c:choose>
  </article>

<%@ include file="/WEB-INF/views/common/shell-end.jspf" %>
</body>
</html>
