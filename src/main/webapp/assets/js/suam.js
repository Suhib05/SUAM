/* SUAM — progressive enhancements. Every feature still works without JavaScript. */
(function () {
  'use strict';

  // ------------------------------------------------------------------ bindings (re-run after live refresh)

  function bind(root) {
    // Selects / date pickers navigate as soon as a value is chosen.
    root.querySelectorAll('.js-autosubmit').forEach(function (input) {
      input.addEventListener('change', function () {
        if (input.tagName === 'SELECT' || input.value) input.form.submit();
      });
    });

    // Forms that need a second thought (deactivate, reject …) carry data-confirm="message".
    root.querySelectorAll('form[data-confirm]').forEach(function (form) {
      form.addEventListener('submit', function (e) {
        if (!window.confirm(form.getAttribute('data-confirm'))) e.preventDefault();
      });
    });

    // Whole table rows open their detail page (the first cell keeps a real link for keyboards).
    root.querySelectorAll('.js-row-link').forEach(function (row) {
      row.addEventListener('click', function (e) {
        if (e.target.closest('a, button, input, select')) return;
        var href = row.getAttribute('data-href');
        if (href && href.charAt(0) === '/') window.location.assign(href);
      });
    });

    // Print buttons (receipts). No inline handlers — the CSP forbids them.
    root.querySelectorAll('.js-print').forEach(function (b) {
      b.addEventListener('click', function () { window.print(); });
    });

    // Password strength meter (length + variety; the server still enforces the real policy).
    root.querySelectorAll('.js-strength').forEach(function (input) {
      var meter = input.parentElement.querySelector('.strength');
      if (!meter) return;
      input.addEventListener('input', function () {
        var v = input.value, score = 0;
        if (v.length >= 12) score++;
        if (v.length >= 16) score++;
        if (/[a-z]/.test(v) && /[A-Z]/.test(v)) score++;
        if (/\d/.test(v) && /[^A-Za-z0-9]/.test(v)) score++;
        if (v.length < 12) score = Math.min(score, 1);
        meter.setAttribute('data-score', v ? String(Math.max(score, 1)) : '0');
      });
    });
  }

  bind(document);

  // Success messages fade after a few seconds (errors stay until dismissed by navigation).
  document.querySelectorAll('.js-flash.flash-success').forEach(function (el) {
    setTimeout(function () { el.classList.add('is-hidden'); }, 4000);
  });

  // ------------------------------------------------------------------ profile menu

  var profile = document.querySelector('.profile');
  if (profile) {
    document.addEventListener('click', function (e) {
      if (profile.open && !profile.contains(e.target)) profile.open = false;
    });
    document.addEventListener('keydown', function (e) {
      if (e.key === 'Escape') {
        profile.open = false;
        var toggle = document.getElementById('nav-toggle');
        if (toggle) toggle.checked = false;
      }
    });
  }

  // ------------------------------------------------------------------ toasts

  var toastBox = null;
  function toast(title, body, tone) {
    if (!toastBox) {
      toastBox = document.createElement('div');
      toastBox.className = 'toasts';
      toastBox.setAttribute('role', 'status');
      toastBox.setAttribute('aria-live', 'polite');
      document.body.appendChild(toastBox);
    }
    var t = document.createElement('div');
    t.className = 'toast toast-' + (tone || 'ok');
    var strong = document.createElement('strong');
    strong.textContent = title;               // textContent: never interpret data as HTML
    var span = document.createElement('span');
    span.textContent = body;
    t.appendChild(strong);
    t.appendChild(span);
    toastBox.appendChild(t);
    requestAnimationFrame(function () { t.classList.add('is-in'); });
    setTimeout(function () {
      t.classList.remove('is-in');
      setTimeout(function () { t.remove(); }, 400);
    }, 6000);
  }

  // ------------------------------------------------------------------ live dashboard

  var live = document.getElementById('live-root');
  if (!live || live.getAttribute('data-live') !== 'true' || !window.fetch || !window.DOMParser) return;

  var POLL_MS = 10000;
  var IDLE_LIMIT_MS = 20 * 60 * 1000;   // stop polling when the person is away, so the session can time out
  var lastActivity = Date.now();
  var timer = null;
  var busy = false;

  ['mousemove', 'keydown', 'click', 'scroll', 'touchstart'].forEach(function (evt) {
    window.addEventListener(evt, function () { lastActivity = Date.now(); }, { passive: true });
  });

  function ids(root, selector, attr) {
    var out = {};
    root.querySelectorAll(selector).forEach(function (el) { out[el.getAttribute(attr)] = el; });
    return out;
  }

  function setStatus(state) {
    var pill = document.querySelector('.live-pill');
    if (pill) pill.setAttribute('data-state', state);
  }

  function poll() {
    if (busy || document.hidden) return;
    if (Date.now() - lastActivity > IDLE_LIMIT_MS) { setStatus('paused'); return; }
    busy = true;
    fetch(window.location.href, { credentials: 'same-origin', headers: { 'X-SUAM-Live': '1' }, cache: 'no-store' })
      .then(function (res) {
        if (res.redirected || !res.ok) throw new Error('signed-out-or-error');
        return res.text();
      })
      .then(function (html) {
        var doc = new DOMParser().parseFromString(html, 'text/html');
        var fresh = doc.getElementById('live-root');
        if (!fresh) throw new Error('no-root');
        setStatus('on');
        if (fresh.getAttribute('data-version') === live.getAttribute('data-version')) return;

        // What's new? Compare before swapping.
        var oldSales = ids(live, '[data-sale-id]', 'data-sale-id');
        var oldLow = ids(live, '[data-low-id]', 'data-low-id');
        fresh.querySelectorAll('[data-sale-id]').forEach(function (row) {
          if (!oldSales[row.getAttribute('data-sale-id')]) {
            toast('New sale ' + row.getAttribute('data-sale-number'), row.getAttribute('data-sale-summary'), 'ok');
          }
        });
        fresh.querySelectorAll('[data-low-id]').forEach(function (li) {
          if (!oldLow[li.getAttribute('data-low-id')]) {
            toast('Low stock', li.getAttribute('data-low-summary'), 'warn');
          }
        });

        live.innerHTML = fresh.innerHTML;
        live.setAttribute('data-version', fresh.getAttribute('data-version'));
        bind(live);
        live.querySelectorAll('.kpi-value, .week-total .big, .donut-num').forEach(function (el) {
          el.classList.add('is-updated');
        });

        // Bell count lives in the top bar, outside the live root.
        var bell = document.querySelector('.bell');
        var freshBell = doc.querySelector('.bell');
        if (bell && freshBell) bell.innerHTML = freshBell.innerHTML;
      })
      .catch(function (err) {
        setStatus('off');
        if (String(err && err.message) === 'signed-out-or-error') {
          clearInterval(timer);                 // session ended: stop quietly; next click goes to login
        }
      })
      .then(function () { busy = false; });
  }

  timer = setInterval(poll, POLL_MS);
  document.addEventListener('visibilitychange', function () { if (!document.hidden) poll(); });
})();
