<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="s" value="${supplier}"/>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <title><c:out value="${pageTitle}"/> · SUAM</title>
</head>
<body>
<%@ include file="/WEB-INF/views/common/shell-start.jspf" %>

  <a class="back-link" href="${editing ? ctx += '/suppliers/' += s.id : ctx += '/suppliers'}"><ui:icon name="arrow-left"/>Back</a>
  <article class="card form-card">
    <header class="card-head"><h3><ui:icon name="${editing ? 'edit' : 'truck'}"/><c:out value="${editing ? 'Edit supplier' : 'New supplier'}"/></h3></header>
    <c:if test="${not empty error}"><div class="flash flash-error" role="alert"><c:out value="${error}"/></div></c:if>
    <form method="post" action="${editing ? ctx += '/suppliers/' += s.id += '/edit' : ctx += '/suppliers/new'}" class="grid-form">
      <input type="hidden" name="_csrf" value="${csrfToken}">
      <label class="field span-2"><span>Company name</span>
        <input type="text" name="companyName" required maxlength="150" autofocus value="${fn:escapeXml(s.companyName)}"></label>
      <label class="field"><span>Contact person</span>
        <input type="text" name="contactName" maxlength="120" value="${fn:escapeXml(s.contactName)}"></label>
      <label class="field"><span>Email</span>
        <input type="email" name="email" maxlength="254" value="${fn:escapeXml(s.email)}"></label>
      <label class="field"><span>Phone</span>
        <input type="tel" name="phone" maxlength="30" value="${fn:escapeXml(s.phone)}"></label>
      <label class="field"><span>Address</span>
        <input type="text" name="address" maxlength="255" value="${fn:escapeXml(s.address)}"></label>
      <div class="form-actions span-2"><a class="btn" href="${ctx}/suppliers">Cancel</a>
        <button type="submit" class="btn btn-primary"><c:out value="${editing ? 'Save changes' : 'Add supplier'}"/></button></div>
    </form>
  </article>

<%@ include file="/WEB-INF/views/common/shell-end.jspf" %>
</body>
</html>
