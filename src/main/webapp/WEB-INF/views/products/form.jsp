<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="action" value="${editing ? ctx += '/products/' += product.id += '/edit' : ctx += '/products/new'}"/>
<c:set var="backUrl" value="${editing ? ctx += '/products/' += product.id : ctx += '/products'}"/>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <title><c:out value="${pageTitle}"/> · SUAM</title>
</head>
<body>
<%@ include file="/WEB-INF/views/common/shell-start.jspf" %>

  <a class="back-link" href="${backUrl}"><ui:icon name="arrow-left"/>
    <c:out value="${editing ? 'Back to product' : 'Back to products'}"/></a>

  <article class="card form-card">
    <header class="card-head">
      <h3><ui:icon name="${editing ? 'edit' : 'plus-circle'}"/><c:out value="${editing ? 'Edit product' : 'New product'}"/></h3>
    </header>

    <c:if test="${not empty error}"><div class="flash flash-error" role="alert"><c:out value="${error}"/></div></c:if>

    <form method="post" action="${action}" class="grid-form" novalidate>
      <input type="hidden" name="_csrf" value="${csrfToken}">

      <label class="field ${not empty errors.name ? 'has-error' : ''} span-2">
        <span>Product name</span>
        <input type="text" name="name" maxlength="150" required placeholder="e.g. Hoodie (Olive)" value="${fn:escapeXml(form.name)}" autofocus>
        <c:if test="${not empty errors.name}"><small class="err"><c:out value="${errors.name}"/></small></c:if>
      </label>

      <label class="field ${not empty errors.sku ? 'has-error' : ''}">
        <span>SKU</span>
        <input type="text" name="sku" maxlength="40" required placeholder="e.g. HOD-006" value="${fn:escapeXml(form.sku)}" class="mono" autocapitalize="characters">
        <c:choose>
          <c:when test="${not empty errors.sku}"><small class="err"><c:out value="${errors.sku}"/></small></c:when>
          <c:otherwise><small class="muted">Unique code. Letters, numbers and dashes.</small></c:otherwise>
        </c:choose>
      </label>

      <label class="field ${not empty errors.categoryId ? 'has-error' : ''}">
        <span>Category</span>
        <select name="categoryId" required>
          <option value="">Choose a category…</option>
          <c:forEach var="cat" items="${categories}">
            <option value="${cat.id}" ${form.categoryId == cat.id.toString() ? 'selected' : ''}><c:out value="${cat.name}"/></option>
          </c:forEach>
        </select>
        <c:choose>
          <c:when test="${not empty errors.categoryId}"><small class="err"><c:out value="${errors.categoryId}"/></small></c:when>
          <c:otherwise><small class="muted"><a class="link" href="${ctx}/products/categories">Manage categories</a></small></c:otherwise>
        </c:choose>
      </label>

      <label class="field ${not empty errors.price ? 'has-error' : ''}">
        <span>Price (<c:out value="${currency}"/>)</span>
        <span class="input-prefix"><b>$</b><input type="text" name="price" inputmode="decimal" required placeholder="0.00" value="${fn:escapeXml(form.price)}"></span>
        <c:if test="${not empty errors.price}"><small class="err"><c:out value="${errors.price}"/></small></c:if>
      </label>

      <label class="field ${not empty errors.reorderLevel ? 'has-error' : ''}">
        <span>Reorder level</span>
        <input type="text" name="reorderLevel" inputmode="numeric" required value="${fn:escapeXml(form.reorderLevel)}">
        <c:choose>
          <c:when test="${not empty errors.reorderLevel}"><small class="err"><c:out value="${errors.reorderLevel}"/></small></c:when>
          <c:otherwise><small class="muted">Shows as “low stock” at or below this number.</small></c:otherwise>
        </c:choose>
      </label>

      <c:choose>
        <c:when test="${editing}">
          <div class="field">
            <span>Current stock</span>
            <div class="readonly-value"><strong><c:out value="${product.stockQuantity}"/></strong> units</div>
            <small class="muted">Stock changes only through sales, deliveries and Inventory → Adjust stock, so every change is recorded.</small>
          </div>
        </c:when>
        <c:otherwise>
          <label class="field ${not empty errors.initialStock ? 'has-error' : ''}">
            <span>Opening stock</span>
            <input type="text" name="initialStock" inputmode="numeric" required value="${fn:escapeXml(form.initialStock)}">
            <c:choose>
              <c:when test="${not empty errors.initialStock}"><small class="err"><c:out value="${errors.initialStock}"/></small></c:when>
              <c:otherwise><small class="muted">Units you have right now. Recorded as an opening stock movement.</small></c:otherwise>
            </c:choose>
          </label>
        </c:otherwise>
      </c:choose>

      <label class="field span-2 ${not empty errors.description ? 'has-error' : ''}">
        <span>Description <em class="muted">(optional)</em></span>
        <textarea name="description" rows="3" maxlength="1000"><c:out value="${form.description}"/></textarea>
        <c:if test="${not empty errors.description}"><small class="err"><c:out value="${errors.description}"/></small></c:if>
      </label>

      <div class="form-actions span-2">
        <a class="btn" href="${backUrl}">Cancel</a>
        <button type="submit" class="btn btn-primary"><c:out value="${editing ? 'Save changes' : 'Create product'}"/></button>
      </div>
    </form>
  </article>

<%@ include file="/WEB-INF/views/common/shell-end.jspf" %>
</body>
</html>
