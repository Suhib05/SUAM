<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="f" value="${filter}"/>
<c:set var="r" value="${result}"/>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <title>Products · SUAM</title>
</head>
<body>
<%@ include file="/WEB-INF/views/common/shell-start.jspf" %>
<%@ include file="/WEB-INF/views/common/flash.jspf" %>

  <section class="page-actions">
    <nav class="chips" aria-label="Stock status">
      <c:forEach var="s" items="${['all','in','low','out','inactive']}">
        <c:set var="label" value="${s == 'all' ? 'All' : s == 'in' ? 'In stock' : s == 'low' ? 'Low stock' : s == 'out' ? 'Out of stock' : 'Inactive'}"/>
        <a class="chip ${f.status == s ? 'is-active' : ''} chip-${s}"
           href="${ctx}/products?${f.queryWithoutStatus}status=${s}">
          <c:out value="${label}"/> <span class="chip-count"><c:out value="${counts[s]}"/></span>
        </a>
      </c:forEach>
    </nav>
    <div class="page-buttons">
      <a class="btn" href="${ctx}/products/categories"><ui:icon name="layers"/>Categories</a>
      <c:if test="${currentUser.admin}">
        <a class="btn btn-primary" href="${ctx}/products/new"><ui:icon name="plus-circle"/>Add Product</a>
      </c:if>
    </div>
  </section>

  <article class="card">
    <form class="filters" method="get" action="${ctx}/products">
      <c:if test="${f.status != 'all'}"><input type="hidden" name="status" value="${f.status}"></c:if>
      <label class="filter-search">
        <ui:icon name="search"/>
        <input type="search" name="q" value="${fn:escapeXml(f.q)}" placeholder="Search by name or SKU" maxlength="100" aria-label="Search products">
      </label>
      <select name="category" aria-label="Category" class="js-autosubmit">
        <option value="">All categories</option>
        <c:forEach var="cat" items="${categories}">
          <option value="${cat.id}" ${f.categoryId == cat.id ? 'selected' : ''}><c:out value="${cat.name}"/><c:if test="${not cat.active}"> (inactive)</c:if></option>
        </c:forEach>
      </select>
      <select name="sort" aria-label="Sort by" class="js-autosubmit">
        <option value="name" ${f.sort == 'name' ? 'selected' : ''}>Sort: Name A–Z</option>
        <option value="sku" ${f.sort == 'sku' ? 'selected' : ''}>Sort: SKU</option>
        <option value="stock" ${f.sort == 'stock' ? 'selected' : ''}>Sort: Lowest stock</option>
        <option value="price" ${f.sort == 'price' ? 'selected' : ''}>Sort: Highest price</option>
        <option value="newest" ${f.sort == 'newest' ? 'selected' : ''}>Sort: Newest</option>
      </select>
      <button type="submit" class="btn">Search</button>
      <c:if test="${f.filtered}"><a class="link small" href="${ctx}/products">Clear filters</a></c:if>
    </form>

    <c:choose>
      <c:when test="${empty r.items}">
        <div class="empty-state">
          <span class="pending-icon"><ui:icon name="box"/></span>
          <h3>No products found</h3>
          <p class="muted">
            <c:choose>
              <c:when test="${f.filtered}">Try a different search or <a class="link" href="${ctx}/products">clear the filters</a>.</c:when>
              <c:otherwise>Your catalog is empty.</c:otherwise>
            </c:choose>
          </p>
          <c:if test="${currentUser.admin and not f.filtered}"><a class="btn btn-primary" href="${ctx}/products/new"><ui:icon name="plus-circle"/>Add your first product</a></c:if>
        </div>
      </c:when>
      <c:otherwise>
        <div class="table-wrap">
          <table class="table products-table">
            <thead>
              <tr>
                <th>Product</th><th>Category</th><th class="num">Price</th>
                <th class="num">Stock</th><th class="num">Reorder at</th><th>Status</th>
                <th class="actions-col"><span class="sr-only">Actions</span></th>
              </tr>
            </thead>
            <tbody>
              <c:forEach var="p" items="${r.items}">
                <tr class="js-row-link ${p.active ? '' : 'is-inactive'}" data-href="${ctx}/products/${p.id}">
                  <td>
                    <a class="product-cell" href="${ctx}/products/${p.id}">
                      <span class="thumb thumb-sm"><ui:garment category="${p.categoryName}" colour="${p.colour}"/></span>
                      <span><strong><c:out value="${p.name}"/></strong><span class="muted small">SKU: <c:out value="${p.sku}"/></span></span>
                    </a>
                  </td>
                  <td><c:out value="${p.categoryName}"/></td>
                  <td class="num"><fmt:formatNumber value="${p.price}" type="currency" currencyCode="${currency}"/></td>
                  <td class="num"><strong><c:out value="${p.stockQuantity}"/></strong></td>
                  <td class="num muted"><c:out value="${p.reorderLevel}"/></td>
                  <td>
                    <c:choose>
                      <c:when test="${not p.active}"><span class="status status-muted">Inactive</span></c:when>
                      <c:otherwise><span class="status status-${fn:toLowerCase(p.stockStatus)}"><c:out value="${p.stockLabel}"/></span></c:otherwise>
                    </c:choose>
                  </td>
                  <td class="actions-col">
                    <c:if test="${currentUser.admin}">
                      <a class="icon-link" href="${ctx}/products/${p.id}/edit" title="Edit ${fn:escapeXml(p.name)}"><ui:icon name="edit"/></a>
                    </c:if>
                  </td>
                </tr>
              </c:forEach>
            </tbody>
          </table>
        </div>

        <footer class="pager">
          <span class="muted small">Showing <c:out value="${r.firstItem}"/>–<c:out value="${r.lastItem}"/> of <c:out value="${r.total}"/></span>
          <span class="pager-buttons">
            <c:choose>
              <c:when test="${r.hasPrevious}"><a class="btn btn-small" href="${ctx}/products?${f.queryWithoutPage}page=${r.page - 1}">← Previous</a></c:when>
              <c:otherwise><span class="btn btn-small is-disabled">← Previous</span></c:otherwise>
            </c:choose>
            <span class="small">Page <c:out value="${r.page}"/> of <c:out value="${r.pageCount}"/></span>
            <c:choose>
              <c:when test="${r.hasNext}"><a class="btn btn-small" href="${ctx}/products?${f.queryWithoutPage}page=${r.page + 1}">Next →</a></c:when>
              <c:otherwise><span class="btn btn-small is-disabled">Next →</span></c:otherwise>
            </c:choose>
          </span>
        </footer>
      </c:otherwise>
    </c:choose>
  </article>

<%@ include file="/WEB-INF/views/common/shell-end.jspf" %>
</body>
</html>
