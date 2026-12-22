(() => {
  'use strict';
  document.querySelectorAll('[data-password-toggle]').forEach((toggle) => {
    toggle.addEventListener('click', () => {
      const field = document.getElementById(toggle.dataset.passwordToggle);
      if (!field) return;
      const reveal = field.type === 'password';
      field.type = reveal ? 'text' : 'password';
      toggle.textContent = reveal ? 'Hide' : 'Show';
      toggle.setAttribute('aria-label', reveal ? 'Hide password' : 'Show password');
    });
  });
  document.querySelectorAll('.profile-menu').forEach((menu) => {
    document.addEventListener('click', (event) => {
      if (!menu.contains(event.target)) menu.removeAttribute('open');
    });
    menu.querySelectorAll('a').forEach((link) => link.addEventListener('click', () => menu.removeAttribute('open')));
  });
  // Delegated, idempotent navigation handling. This also works when a Thymeleaf
  // fragment is inserted after the initial page script has loaded.
  if (!document.documentElement.dataset.asmjNavBound) {
    document.documentElement.dataset.asmjNavBound = 'true';
    document.addEventListener('click', (event) => {
      const toggle = event.target.closest?.('.nav-toggle');
      if (toggle) {
        const header = toggle.closest('header');
        if (!header) return;
        const expanded = toggle.getAttribute('aria-expanded') === 'true';
        toggle.setAttribute('aria-expanded', String(!expanded));
        toggle.setAttribute('aria-label', expanded ? 'Open navigation menu' : 'Close navigation menu');
        header.classList.toggle('nav-open', !expanded);
        event.preventDefault();
        return;
      }

      document.querySelectorAll('header.nav-open').forEach((header) => {
        if (!header.contains(event.target)) {
          header.classList.remove('nav-open');
          header.querySelectorAll('.nav-toggle').forEach((button) => {
            button.setAttribute('aria-expanded', 'false');
            button.setAttribute('aria-label', 'Open navigation menu');
          });
        } else if (event.target.closest('.unified-site-nav a, .site-nav a')) {
          header.classList.remove('nav-open');
          header.querySelectorAll('.nav-toggle').forEach((button) => {
            button.setAttribute('aria-expanded', 'false');
            button.setAttribute('aria-label', 'Open navigation menu');
          });
        }
      });
    });

    document.addEventListener('keydown', (event) => {
      if (event.key !== 'Escape') return;
      document.querySelectorAll('header.nav-open').forEach((header) => {
        header.classList.remove('nav-open');
        header.querySelectorAll('.nav-toggle').forEach((button) => {
          button.setAttribute('aria-expanded', 'false');
          button.setAttribute('aria-label', 'Open navigation menu');
        });
      });
    });
  }
})();
