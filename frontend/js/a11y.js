const FixiA11y = (() => {
  const KEYS = {
    text: 'fixi_text_scale',
    contrast: 'fixi_contrast',
    motion: 'fixi_reduce_motion'
  };

  /** Apply globally to <html> so every page inherits behaviour (not cosmetic-only). */
  function apply() {
    const scale = localStorage.getItem(KEYS.text) || '1';
    const high = localStorage.getItem(KEYS.contrast) === 'high';
    const reduce = localStorage.getItem(KEYS.motion) === 'true';

    document.documentElement.style.setProperty('--text-scale', scale);
    let sizeToken = 'default';
    if (Number(scale) >= 1.15) sizeToken = 'large';
    else if (Number(scale) <= 0.95) sizeToken = 'small';
    document.documentElement.setAttribute('data-text-size', sizeToken);
    document.documentElement.setAttribute('data-theme', high ? 'high-contrast' : '');
    document.documentElement.setAttribute('data-reduce-motion', reduce ? 'true' : 'false');

    // Body also gets classes for any CSS that targets body
    document.body?.classList.toggle('a11y-high-contrast', high);
    document.body?.classList.toggle('a11y-reduce-motion', reduce);
  }

  function setText(scale) {
    localStorage.setItem(KEYS.text, String(scale));
    apply();
  }
  function setContrast(high) {
    localStorage.setItem(KEYS.contrast, high ? 'high' : 'normal');
    apply();
  }
  function setMotion(reduce) {
    localStorage.setItem(KEYS.motion, reduce ? 'true' : 'false');
    apply();
  }

  function mountPanel() {
    if (document.getElementById('a11y-panel')) return;
    const panel = document.createElement('div');
    panel.id = 'a11y-panel';
    panel.className = 'a11y-panel';
    panel.setAttribute('role', 'dialog');
    panel.setAttribute('aria-modal', 'true');
    panel.setAttribute('aria-label', 'Accessibility options');
    panel.innerHTML = `
      <div class="row" style="justify-content:space-between;margin-bottom:.75rem">
        <strong data-i18n="a11y">Accessibility</strong>
        <button type="button" class="icon-btn" id="a11y-close" aria-label="Close">✕</button>
      </div>
      <p class="help">These settings change the whole site immediately and stay on this device. Sound (♪) is separate and never replaces on-screen feedback.</p>
      <div class="field">
        <label class="label" id="text-size-label">Text size</label>
        <div class="row" role="group" aria-labelledby="text-size-label">
          <button type="button" class="btn btn-ghost" data-text="0.9" aria-label="Smaller text">A-</button>
          <button type="button" class="btn btn-ghost" data-text="1" aria-label="Default text">A</button>
          <button type="button" class="btn btn-ghost" data-text="1.2" aria-label="Larger text">A+</button>
        </div>
      </div>
      <div class="field">
        <label class="label"><input type="checkbox" id="a11y-contrast"> High contrast</label>
      </div>
      <div class="field">
        <label class="label"><input type="checkbox" id="a11y-motion"> Reduce motion</label>
      </div>
      <p class="help">Keyboard: Tab cycles; Escape closes panels and Call dialogs; Skip link jumps to main content.</p>
    `;
    document.body.appendChild(panel);
    const releaseTrap = window.FixiUI ? FixiUI.trapFocus(panel) : () => {};
    panel._releaseTrap = releaseTrap;

    panel.querySelectorAll('[data-text]').forEach(btn => btn.addEventListener('click', () => {
      setText(btn.dataset.text);
      if (window.FixiUI) FixiUI.toast('Text size updated — applied to whole site', 'success');
    }));
    panel.querySelector('#a11y-contrast').checked = localStorage.getItem(KEYS.contrast) === 'high';
    panel.querySelector('#a11y-motion').checked = localStorage.getItem(KEYS.motion) === 'true';
    panel.querySelector('#a11y-contrast').addEventListener('change', e => {
      setContrast(e.target.checked);
      if (window.FixiUI) FixiUI.toast(e.target.checked ? 'High contrast on site-wide' : 'High contrast off', 'success');
    });
    panel.querySelector('#a11y-motion').addEventListener('change', e => {
      setMotion(e.target.checked);
      if (window.FixiUI) FixiUI.toast(e.target.checked ? 'Motion reduced site-wide' : 'Motion restored', 'success');
    });
    const close = () => {
      panel.classList.remove('open');
      if (panel._releaseTrap) { /* keep trap registered while mounted */ }
    };
    panel.querySelector('#a11y-close').addEventListener('click', close);
    document.addEventListener('keydown', (ev) => {
      if (ev.key === 'Escape' && panel.classList.contains('open')) {
        // Prefer open Call modal first
        if (document.getElementById('call-dialog') || document.getElementById('post-call-dialog')) return;
        close();
      }
    });
  }

  function toggle() {
    mountPanel();
    const panel = document.getElementById('a11y-panel');
    panel.classList.toggle('open');
    if (window.FixiI18n) FixiI18n.apply(panel);
    if (panel.classList.contains('open')) panel.querySelector('#a11y-close')?.focus();
  }

  // Apply as early as this script loads (before paint of late content)
  if (document.documentElement) apply();
  document.addEventListener('DOMContentLoaded', apply);

  const api = { apply, toggle, setText, setContrast, setMotion };
  window.FixiA11y = api;
  return api;
})();
