<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <title>Categories · SUAM</title>
</head>
<body>
<%@ include file="/WEB-INF/views/common/shell-start.jspf" %>
<%@ include file="/WEB-INF/views/common/flash.jspf" %>

  <a class="back-link" href="${ctx}/products"><ui:icon name="arrow-left"/>Back to products</a>
  <c:if test="${not empty error}"><div class="flash flash-error flash-page" role="alert"><c:out value="${error}"/></div></c:if>

  <section class="row cat-layout">
    <article class="card">
      <header class="card-head"><h3><ui:icon name="layers"/>Categories</h3><span class="muted small"><c:out value="${fn:length(categoryList)}"/> total</span></header>
      <div class="table-wrap">
        <table class="table">
          <thead><tr><th>Name</th><th>Description</th><th class="num">Active products</th><th>Status</th><c:if test="${currentUser.admin}"><th class="actions-col"></th></c:if></tr></thead>
          <tbody>
            <c:forEach var="cat" items="${categoryList}">
              <c:set var="isEditing" value="${editingCategoryId == cat.id.toString()}"/>
              <tr class="${cat.active ? '' : 'is-inactive'}">
                <c:choose>
                  <c:when test="${currentUser.admin}">
                    <td colspan="2">
                      <form method="post" action="${ctx}/products/categories/${cat.id}" class="inline-edit">
                        <input type="hidden" name="_csrf" value="${csrfToken}">
                        <input type="text" name="name" maxlength="80" required aria-label="Category name"
                               value="${fn:escapeXml(isEditing ? typedName : cat.name)}" class="${isEditing ? 'has-error' : ''}">
                        <input type="text" name="description" maxlength="255" aria-label="Description" placeholder="Description"
                               value="${fn:escapeXml(isEditing ? typedDescription : cat.description)}">
                        <button type="submit" class="btn btn-small">Save</button>
                      </form>
                    </td>
                  </c:when>
                  <c:otherwise>
                    <td><strong><c:out value="${cat.name}"/></strong></td>
                    <td class="muted"><c:out value="${cat.description}"/></td>
                  </c:otherwise>
                </c:choose>
                <td class="num"><a class="link" href="${ctx}/products?category=${cat.id}"><c:out value="${cat.productCount}"/></a></td>
                <td><span class="status ${cat.active ? 'status-in' : 'status-muted'}"><c:out value="${cat.active ? 'Active' : 'Inactive'}"/></span></td>
                <c:if test="${currentUser.admin}">
                  <td class="actions-col">
                    <form method="post" action="${ctx}/products/categories/${cat.id}/${cat.active ? 'deactivate' : 'activate'}">
                      <input type="hidden" name="_csrf" value="${csrfToken}">
                      <button type="submit" class="btn btn-small ${cat.active ? 'btn-danger-ghost' : ''}"><c:out value="${cat.active ? 'Deactivate' : 'Reactivate'}"/></button>
                    </form>
                  </td>
                </c:if>
              </tr>
            </c:forEach>
          </tbody>
        </table>
      </div>
    </article>

    <c:if test="${currentUser.admin}">
      <article class="card">
        <header class="card-head"><h3><ui:icon name="plus-circle"/>Add category</h3></header>
        <form method="post" action="${ctx}/products/categories" class="form form-tight">
          <input type="hidden" name="_csrf" value="${csrfToken}">
          <label class="field ${editingCategoryId == 'new' ? 'has-error' : ''}">
            <span>Name</span>
            <input type="text" name="name" maxlength="80" required placeholder="e.g. Knitwear" value="${editingCategoryId == 'new' ? fn:escapeXml(typedName) : ''}">
          </label>
          <label class="field">
            <span>Description <em class="muted">(optional)</em></span>
            <input type="text" name="description" maxlength="255" value="${editingCategoryId == 'new' ? fn:escapeXml(typedDescription) : ''}">
          </label>
          <button type="submit" class="btn btn-primary btn-block">Add category</button>
          <p class="muted small">Names are unique (not case-sensitive). A category can be deactivated only when it has no active products.</p>
        </form>
      </article>
    </c:if>
  </section>

<%@ include file="/WEB-INF/views/common/shell-end.jspf" %>
</body>
</html>
