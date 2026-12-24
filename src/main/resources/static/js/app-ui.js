(() => {
  'use strict';
  const closeNavigation = (header) => {
    if (!header) return;
    header.classList.remove('nav-open');
    header.querySelectorAll('.nav-toggle').forEach((button) => {
      button.setAttribute('aria-expanded', 'false');
      button.setAttribute('aria-label', 'Open navigation menu');
    });
  };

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

  // Bind after the DOM is parsed; use capture so nested icon spans cannot swallow the tap.
  document.addEventListener('click', (event) => {
    const target = event.target instanceof Element ? event.target : event.target && event.target.parentElement;
    const toggle = target && target.closest('.unified-nav-toggle, .nav-toggle');
    if (toggle) {
      const header = toggle.closest('header');
      if (!header || header.classList.contains('unified-app-header')) return;
      const willOpen = !header.classList.contains('nav-open');
      document.querySelectorAll('header.nav-open').forEach((openHeader) => {
        if (openHeader !== header) closeNavigation(openHeader);
      });
      header.classList.toggle('nav-open', willOpen);
      toggle.setAttribute('aria-expanded', String(willOpen));
      toggle.setAttribute('aria-label', willOpen ? 'Close navigation menu' : 'Open navigation menu');
      event.preventDefault();
      event.stopPropagation();
      return;
    }

    document.querySelectorAll('header.nav-open').forEach((header) => {
      if (!header.classList.contains('unified-app-header') && (!header.contains(target) || (target && target.closest('.site-nav a')))) closeNavigation(header);
    });
  }, true);

  document.addEventListener('keydown', (event) => {
    if (event.key === 'Escape') document.querySelectorAll('header.nav-open:not(.unified-app-header)').forEach(closeNavigation);
  });
})();
