<%@ tag description="Inline stroke icon (24×24 grid)" pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="name" required="true" %>
<%@ attribute name="cls" required="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<svg class="icon ${cls}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false">
<c:choose>
<c:when test="${name == 'home'}"><path d="M3 10.5 12 3l9 7.5"/><path d="M5 9.5V20a1 1 0 0 0 1 1h4v-6h4v6h4a1 1 0 0 0 1-1V9.5"/></c:when>
<c:when test="${name == 'box'}"><path d="M21 8 12 3 3 8v8l9 5 9-5z"/><path d="m3 8 9 5 9-5"/><path d="M12 13v8"/></c:when>
<c:when test="${name == 'boxes'}"><path d="M7 10.5 3 12.7v4.6l4 2.2 4-2.2v-4.6z"/><path d="M17 10.5l-4 2.2v4.6l4 2.2 4-2.2v-4.6z"/><path d="M12 3 8 5.2v4.6l4 2.2 4-2.2V5.2z"/></c:when>
<c:when test="${name == 'cart'}"><circle cx="9" cy="20" r="1.4"/><circle cx="18" cy="20" r="1.4"/><path d="M2.5 3h2.6l2.4 12.2a1.5 1.5 0 0 0 1.5 1.2h8.9a1.5 1.5 0 0 0 1.5-1.1L21.5 7H6"/></c:when>
<c:when test="${name == 'users'}"><circle cx="9" cy="8" r="3.5"/><path d="M2.5 20c0-3.6 2.9-6.2 6.5-6.2s6.5 2.6 6.5 6.2"/><path d="M16 4.6a3.5 3.5 0 0 1 0 6.8"/><path d="M18 14.2c2 .8 3.5 2.9 3.5 5.8"/></c:when>
<c:when test="${name == 'user'}"><circle cx="12" cy="8" r="4"/><path d="M4 21c0-4.2 3.6-7 8-7s8 2.8 8 7"/></c:when>
<c:when test="${name == 'truck'}"><path d="M2 6h11v10H2z"/><path d="M13 9h4.5L21 12.5V16h-8"/><circle cx="6.5" cy="17.5" r="1.8"/><circle cx="17" cy="17.5" r="1.8"/></c:when>
<c:when test="${name == 'clipboard'}"><rect x="5" y="4" width="14" height="17" rx="2"/><path d="M9 4V3h6v1"/><path d="M9 10h6M9 14h6M9 18h4"/></c:when>
<c:when test="${name == 'chart'}"><path d="M4 20V11"/><path d="M10 20V5"/><path d="M16 20v-7"/><path d="M21 20H3"/></c:when>
<c:when test="${name == 'user-cog'}"><circle cx="9" cy="8" r="3.5"/><path d="M2.5 20c0-3.6 2.9-6.2 6.5-6.2 1.3 0 2.5.3 3.5.9"/><circle cx="18" cy="17" r="2.2"/><path d="M18 13.3v1.5M18 19.2v1.5M14.8 15.2l1.3.7M19.9 18.1l1.3.7M14.8 18.8l1.3-.7M19.9 15.9l1.3-.7"/></c:when>
<c:when test="${name == 'settings'}"><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z"/></c:when>
<c:when test="${name == 'search'}"><circle cx="11" cy="11" r="7"/><path d="m20.5 20.5-4.5-4.5"/></c:when>
<c:when test="${name == 'bell'}"><path d="M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9"/><path d="M10.3 21a1.9 1.9 0 0 0 3.4 0"/></c:when>
<c:when test="${name == 'chevron-down'}"><path d="m6 9 6 6 6-6"/></c:when>
<c:when test="${name == 'calendar'}"><rect x="3" y="4.5" width="18" height="16.5" rx="2"/><path d="M16 2.5v4M8 2.5v4M3 10h18"/></c:when>
<c:when test="${name == 'arrow-up'}"><path d="M12 19V5"/><path d="m5 12 7-7 7 7"/></c:when>
<c:when test="${name == 'arrow-down'}"><path d="M12 5v14"/><path d="m19 12-7 7-7-7"/></c:when>
<c:when test="${name == 'arrow-right'}"><path d="M5 12h14"/><path d="m12 5 7 7-7 7"/></c:when>
<c:when test="${name == 'layers'}"><path d="m12 3 9 5-9 5-9-5z"/><path d="m3 13 9 5 9-5"/><path d="m3 16.5 9 5 9-5"/></c:when>
<c:when test="${name == 'alert'}"><path d="M10.3 3.9 1.8 18a2 2 0 0 0 1.7 3h17a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0z"/><path d="M12 9v4M12 17h.01"/></c:when>
<c:when test="${name == 'zap'}"><path d="M13 2 4 14h7l-1 8 9-12h-7z"/></c:when>
<c:when test="${name == 'plus-circle'}"><circle cx="12" cy="12" r="9"/><path d="M12 8v8M8 12h8"/></c:when>
<c:when test="${name == 'file'}"><path d="M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8z"/><path d="M14 3v5h5M9 13h6M9 17h6"/></c:when>
<c:when test="${name == 'sliders'}"><path d="M4 6h10M18 6h2M4 12h4M12 12h8M4 18h12M20 18h0"/><circle cx="16" cy="6" r="2"/><circle cx="10" cy="12" r="2"/><circle cx="18" cy="18" r="2"/></c:when>
<c:when test="${name == 'logout'}"><path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><path d="m16 17 5-5-5-5"/><path d="M21 12H9"/></c:when>
<c:when test="${name == 'menu'}"><path d="M3 6h18M3 12h18M3 18h18"/></c:when>
<c:when test="${name == 'tools'}"><path d="M14.7 6.3a4 4 0 0 0 5 5L21 13l-8 8-3-3 8-8-1.3-1.3"/><path d="M9 9 3 3"/><path d="m5 3-2 2"/></c:when>
<c:when test="${name == 'edit'}"><path d="M12 20h9"/><path d="M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4z"/></c:when>
<c:when test="${name == 'arrow-left'}"><path d="M19 12H5"/><path d="m12 19-7-7 7-7"/></c:when>
<c:when test="${name == 'check'}"><path d="M20 6 9 17l-5-5"/></c:when>
<c:when test="${name == 'mail'}"><rect x="3" y="5" width="18" height="14" rx="2"/><path d="m3.5 6.5 8.5 6.5 8.5-6.5"/></c:when>
<c:when test="${name == 'lock'}"><rect x="4.5" y="10.5" width="15" height="10.5" rx="2"/><path d="M8 10.5V7a4 4 0 0 1 8 0v3.5"/></c:when>
<c:when test="${name == 'shield'}"><path d="M12 3 4.5 6v6c0 4.5 3.2 7.7 7.5 9 4.3-1.3 7.5-4.5 7.5-9V6z"/><path d="m9 12 2 2 4-4"/></c:when>
<c:when test="${name == 'user-plus'}"><circle cx="9" cy="8" r="3.5"/><path d="M2.5 20c0-3.6 2.9-6.2 6.5-6.2s6.5 2.6 6.5 6.2"/><path d="M19 8v6M16 11h6"/></c:when>
<c:when test="${name == 'key'}"><circle cx="7.5" cy="15.5" r="4"/><path d="m10.5 12.5 9-9M16 7l2.5 2.5M18.5 4.5 21 7"/></c:when>
<c:when test="${name == 'x'}"><path d="M6 6l12 12M18 6 6 18"/></c:when>
<c:when test="${name == 'clock'}"><circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/></c:when>
<c:when test="${name == 'building'}"><rect x="4" y="3" width="16" height="18" rx="1.5"/><path d="M8 7h2M14 7h2M8 11h2M14 11h2M8 15h2M14 15h2M10 21v-3h4v3"/></c:when>
<c:when test="${name == 'printer'}"><path d="M7 9V3h10v6"/><rect x="3" y="9" width="18" height="8" rx="2"/><path d="M7 14h10v7H7z"/></c:when>
<c:when test="${name == 'activity'}"><path d="M3 12h4l3-8 4 16 3-8h4"/></c:when>
<c:otherwise><circle cx="12" cy="12" r="9"/></c:otherwise>
</c:choose>
</svg>
