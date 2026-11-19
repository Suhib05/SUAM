<%@ tag description="Flat garment illustration by category (placeholder until product photos exist)" pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="category" required="true" %>
<%@ attribute name="colour" required="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<svg class="garment" viewBox="0 0 48 48" aria-hidden="true" focusable="false">
<g fill="${colour}" stroke="rgba(0,0,0,.28)" stroke-width=".8" stroke-linejoin="round">
<c:choose>
<c:when test="${category == 'Blazers'}">
  <path d="M17 6 9 9 5 40l6 1 3-19v21h20V22l3 19 6-1-4-31-8-3-7 9z"/>
  <path d="M17 6l7 9-3 6-6-11zM31 6l-7 9 3 6 6-11z" fill="rgba(255,255,255,.18)"/>
  <path d="M24 15v28" fill="none"/><circle cx="25.6" cy="27" r=".9" fill="rgba(255,255,255,.6)" stroke="none"/><circle cx="25.6" cy="33" r=".9" fill="rgba(255,255,255,.6)" stroke="none"/>
</c:when>
<c:when test="${category == 'Shirts'}">
  <path d="M17 6 9 9 5 39l6 1 3-19v22h20V21l3 19 6-1-4-30-8-3-7 5z"/>
  <path d="M17 6l7 5-4 4-4-6zM31 6l-7 5 4 4 4-6z" fill="rgba(255,255,255,.35)"/>
  <path d="M24 11v32" fill="none"/>
</c:when>
<c:when test="${category == 'Jeans'}">
  <path d="M13 6h22l3 37h-10L24 18l-4 25H10z"/>
  <path d="M13 10h22" fill="none"/><path d="M24 10v8" fill="none"/>
</c:when>
<c:when test="${category == 'Hoodies'}">
  <path d="M18 9C17 2 31 2 30 9l8 3 5 28-6 1-3-17v19H14V24l-3 17-6-1 5-28z"/>
  <path d="M18 9c2 5 10 5 12 0" fill="rgba(0,0,0,.12)"/>
  <path d="M18 33h12v6H18z" fill="rgba(0,0,0,.1)"/>
</c:when>
<c:when test="${category == 'T-Shirts'}">
  <path d="M17 7 9 10 4 18l6 4 4-3v22h20V19l4 3 6-4-5-8-8-3c-2 4-12 4-14 0z"/>
</c:when>
<c:when test="${category == 'Dresses'}">
  <path d="M19 4h2l1 6h4l1-6h2l-1 9 10 30H10l10-30z"/>
  <path d="M20 17h8" fill="none"/>
</c:when>
<c:when test="${category == 'Outerwear'}">
  <path d="M17 5 9 8 5 42l6 1 3-21v23h20V22l3 21 6-1-4-34-8-3-7 7z"/>
  <path d="M17 5l7 7-5 5-4-9zM31 5l-7 7 5 5 4-9z" fill="rgba(255,255,255,.15)"/>
  <circle cx="21" cy="26" r=".9" fill="rgba(0,0,0,.35)" stroke="none"/><circle cx="27" cy="26" r=".9" fill="rgba(0,0,0,.35)" stroke="none"/>
  <circle cx="21" cy="33" r=".9" fill="rgba(0,0,0,.35)" stroke="none"/><circle cx="27" cy="33" r=".9" fill="rgba(0,0,0,.35)" stroke="none"/>
</c:when>
<c:otherwise>
  <path d="M17 18c0-9 14-9 14 0" fill="none" stroke="${colour}" stroke-width="2.4"/>
  <path d="M10 17h28l-3 26H13z"/>
</c:otherwise>
</c:choose>
</g>
</svg>
