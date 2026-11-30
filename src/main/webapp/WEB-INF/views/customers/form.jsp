<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="c" value="${customer}"/>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <title><c:out value="${pageTitle}"/> · SUAM</title>
</head>
<body>
<%@ include file="/WEB-INF/views/common/shell-start.jspf" %>

  <a class="back-link" href="${editing ? ctx += '/customers/' += c.id : ctx += '/customers'}"><ui:icon name="arrow-left"/>Back</a>
  <article class="card form-card narrow">
    <header class="card-head"><h3><ui:icon name="${editing ? 'edit' : 'user-plus'}"/><c:out value="${editing ? 'Edit customer' : 'New customer'}"/></h3></header>
    <c:if test="${not empty error}"><div class="flash flash-error" role="alert"><c:out value="${error}"/></div></c:if>
    <form method="post" action="${editing ? ctx += '/customers/' += c.id += '/edit' : ctx += '/customers/new'}" class="form tight">
      <input type="hidden" name="_csrf" value="${csrfToken}">
      <label class="field"><span>Full name</span>
        <input type="text" name="fullName" required maxlength="120" autofocus value="${fn:escapeXml(c.fullName)}"></label>
      <label class="field"><span>Email <em class="muted">(optional)</em></span>
        <input type="email" name="email" maxlength="254" value="${fn:escapeXml(c.email)}"></label>
      <label class="field"><span>Phone <em class="muted">(optional)</em></span>
        <input type="tel" name="phone" maxlength="30" value="${fn:escapeXml(c.phone)}" placeholder="416-555-0123"></label>
      <div class="form-actions"><a class="btn" href="${ctx}/customers">Cancel</a>
        <button type="submit" class="btn btn-primary"><c:out value="${editing ? 'Save changes' : 'Add customer'}"/></button></div>
    </form>
  </article>

<%@ include file="/WEB-INF/views/common/shell-end.jspf" %>
</body>
</html>
