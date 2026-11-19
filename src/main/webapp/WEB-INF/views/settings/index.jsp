<%@ page contentType="text/html;charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<!DOCTYPE html>
<html lang="en">
<head>
  <%@ include file="/WEB-INF/views/common/head.jspf" %>
  <title>Settings · SUAM</title>
</head>
<body>
<%@ include file="/WEB-INF/views/common/shell-start.jspf" %>
<%@ include file="/WEB-INF/views/common/flash.jspf" %>

  <%-- Profile hero --%>
  <article class="card profile-hero">
    <span class="avatar avatar-xl"><c:out value="${me.initials}"/></span>
    <div class="profile-hero-text">
      <h2><c:out value="${me.fullName}"/></h2>
      <p class="muted"><c:out value="${me.email}"/></p>
      <div class="badges">
        <span class="role-badge role-${me.role}"><ui:icon name="${me.role == 'ADMIN' ? 'shield' : 'user'}"/><c:out value="${me.role.label}"/></span>
        <span class="status-badge status-${me.status}"><c:out value="${me.status == 'ACTIVE' ? 'Active' : me.status}"/></span>
      </div>
    </div>
    <dl class="profile-facts">
      <div><dt>Member since</dt><dd><c:choose><c:when test="${not empty me.createdDate}"><fmt:formatDate value="${me.createdDate}" pattern="MMM d, yyyy" timeZone="${zoneId}"/></c:when><c:otherwise>—</c:otherwise></c:choose></dd></div>
      <div><dt>Last sign-in</dt><dd><c:choose><c:when test="${not empty me.lastLoginDate}"><fmt:formatDate value="${me.lastLoginDate}" pattern="MMM d, yyyy · h:mm a" timeZone="${zoneId}"/></c:when><c:otherwise>—</c:otherwise></c:choose></dd></div>
      <div><dt>Permissions</dt><dd><c:out value="${me.role == 'ADMIN' ? 'Full access' : 'Sales, customers & stock view'}"/></dd></div>
    </dl>
  </article>

  <div class="settings-grid">
    <%-- Profile --%>
    <article class="card" id="profile">
      <header class="card-head"><h3><ui:icon name="user"/>Profile</h3></header>
      <c:if test="${errorSection == 'profile'}"><div class="flash flash-error" role="alert"><c:out value="${error}"/></div></c:if>
      <form method="post" action="${ctx}/settings/profile" class="form tight">
        <input type="hidden" name="_csrf" value="${csrfToken}">
        <label class="field"><span>Full name</span>
          <input type="text" name="fullName" required maxlength="120" value="${fn:escapeXml(me.fullName)}" autocomplete="name"></label>
        <label class="field"><span>Email</span>
          <input type="email" name="email" required maxlength="254" value="${fn:escapeXml(me.email)}" autocomplete="email"></label>
        <label class="field"><span>Role</span>
          <input type="text" value="${me.role.label}" disabled>
          <small class="muted">Only an Admin can change roles.</small></label>
        <div class="form-actions"><button type="submit" class="btn btn-primary">Save profile</button></div>
      </form>
    </article>

    <%-- Security --%>
    <article class="card" id="security">
      <header class="card-head"><h3><ui:icon name="lock"/>Password &amp; security</h3></header>
      <c:if test="${errorSection == 'password'}"><div class="flash flash-error" role="alert"><c:out value="${error}"/></div></c:if>
      <form method="post" action="${ctx}/settings/password" class="form tight" autocomplete="off">
        <input type="hidden" name="_csrf" value="${csrfToken}">
        <label class="field"><span>Current password</span>
          <input type="password" name="currentPassword" required maxlength="128" autocomplete="current-password"></label>
        <label class="field"><span>New password</span>
          <input type="password" name="password" required minlength="12" maxlength="72" autocomplete="new-password" class="js-strength">
          <span class="strength" aria-hidden="true"><i></i><i></i><i></i><i></i></span></label>
        <label class="field"><span>Confirm new password</span>
          <input type="password" name="confirmPassword" required minlength="12" maxlength="72" autocomplete="new-password"></label>
        <div class="form-actions"><button type="submit" class="btn btn-primary">Change password</button></div>
      </form>
      <ul class="security-notes">
        <li><ui:icon name="shield"/>Passwords are hashed with BCrypt — nobody, including admins, can read yours.</li>
        <li><ui:icon name="logout"/>Changing it signs you out on every other device.</li>
        <li><ui:icon name="clock"/>You’re signed out automatically after 20 minutes of inactivity.</li>
      </ul>
    </article>

    <%-- Business --%>
    <article class="card" id="business">
      <header class="card-head"><h3><ui:icon name="building"/>Business details</h3>
        <c:if test="${not currentUser.admin}"><span class="tag tag-muted">View only</span></c:if></header>
      <c:if test="${errorSection == 'business'}"><div class="flash flash-error" role="alert"><c:out value="${error}"/></div></c:if>
      <form method="post" action="${ctx}/settings/business" class="form tight">
        <input type="hidden" name="_csrf" value="${csrfToken}">
        <fieldset ${currentUser.admin ? '' : 'disabled'} class="plain">
          <label class="field"><span>Business name</span>
            <input type="text" name="business_name" required maxlength="120" value="${fn:escapeXml(business.business_name)}"></label>
          <label class="field"><span>Address</span>
            <input type="text" name="business_address" maxlength="255" value="${fn:escapeXml(business.business_address)}"></label>
          <div class="field-pair">
            <label class="field"><span>Phone</span>
              <input type="tel" name="business_phone" maxlength="30" value="${fn:escapeXml(business.business_phone)}"></label>
            <label class="field"><span>Email</span>
              <input type="email" name="business_email" maxlength="254" value="${fn:escapeXml(business.business_email)}"></label>
          </div>
          <label class="field"><span>Receipt footer</span>
            <textarea name="receipt_footer" maxlength="500" rows="2"><c:out value="${business.receipt_footer}"/></textarea>
            <small class="muted">Printed at the bottom of every receipt.</small></label>
          <c:if test="${currentUser.admin}"><div class="form-actions"><button type="submit" class="btn btn-primary">Save business details</button></div></c:if>
        </fieldset>
      </form>
    </article>

    <%-- System --%>
    <article class="card">
      <header class="card-head"><h3><ui:icon name="settings"/>System</h3></header>
      <dl class="kv">
        <div><dt>Currency</dt><dd><c:out value="${currency}"/></dd></div>
        <div><dt>Business time zone</dt><dd><c:out value="${zone}"/></dd></div>
        <div><dt>Email delivery</dt><dd><c:out value="${mailMode}"/></dd></div>
        <div><dt>Session timeout</dt><dd>20 minutes</dd></div>
        <div><dt>Version</dt><dd>SUAM 0.3</dd></div>
      </dl>
      <p class="muted small">Currency, time zone and email are set with environment variables on the server (see README).</p>
    </article>
  </div>

<%@ include file="/WEB-INF/views/common/shell-end.jspf" %>
</body>
</html>
