/* SUAM — small progressive enhancements. Every feature still works without JavaScript. */
(function () {
  'use strict';

  // Date selector: navigate as soon as a date is picked.
  document.querySelectorAll('.js-autosubmit').forEach(function (input) {
    input.addEventListener('change', function () {
      if (input.value) input.form.submit();
    });
  });

  // Whole table rows open their detail page (the first cell keeps a real link for keyboards).
  document.querySelectorAll('.js-row-link').forEach(function (row) {
    row.addEventListener('click', function (e) {
      if (e.target.closest('a, button')) return;
      var href = row.getAttribute('data-href');
      if (href && href.charAt(0) === '/') window.location.assign(href);
    });
  });

  // Close the profile menu on outside click or Escape.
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
})();
