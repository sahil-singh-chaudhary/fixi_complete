const FixiUI = (() => {
  const JOURNEY_KEY = 'fixi_journey';
  const SEARCH_CTX_KEY = 'fixi_search_context';
  const DRAFT_KEY = 'fixi_enquiry_draft';
  const STEPS = [
    { id: 'service', labelKey: 'step_service', href: '/index.html#categories' },
    { id: 'location', labelKey: 'step_location', href: '/pages/customer/browse.html' },
    { id: 'pros', labelKey: 'step_pros', href: '/pages/customer/browse.html' },
    { id: 'contact', labelKey: 'step_contact', href: null }
  ];

  function toast(message, type = 'info') {
    let host = document.querySelector('.toast-host');
    if (!host) {
      host = document.createElement('div');
      host.className = 'toast-host';
      host.setAttribute('role', 'status');
      document.body.appendChild(host);
    }
    host.setAttribute('aria-live', type === 'error' ? 'assertive' : 'polite');
    const el = document.createElement('div');
    el.className = `toast ${type}`;
    el.textContent = message;
    host.appendChild(el);
    if (type === 'success' && window.FixiSounds) FixiSounds.success();
    if (type === 'error' && window.FixiSounds) FixiSounds.error();
    setTimeout(() => el.remove(), 3800);
  }

  function emptyState({ title, help, actionLabel, actionHref, actionId }) {
    const action = actionHref
      ? `<a class="btn btn-primary" href="${escapeHtml(actionHref)}">${escapeHtml(actionLabel || 'Continue')}</a>`
      : (actionId
        ? `<button type="button" class="btn btn-primary" id="${escapeHtml(actionId)}">${escapeHtml(actionLabel || 'Continue')}</button>`
        : '');
    return `<div class="empty-action" role="status">
      <strong>${escapeHtml(title || FixiI18n.t('empty'))}</strong>
      ${help ? `<p class="help" style="margin:0">${escapeHtml(help)}</p>` : ''}
      ${action}
    </div>`;
  }

  function maskPhone(phone) {
    const digits = String(phone || '').replace(/\D/g, '');
    if (digits.length < 4) return phone || '';
    return digits.slice(0, 2) + '••••••' + digits.slice(-2);
  }

  function trapFocus(container) {
    const focusables = () => [...container.querySelectorAll(
      'a[href], button:not([disabled]), textarea, input, select, [tabindex]:not([tabindex="-1"])'
    )].filter(el => el.offsetParent !== null || el === document.activeElement);
    const onKey = (e) => {
      if (e.key !== 'Tab') return;
      const list = focusables();
      if (!list.length) return;
      const first = list[0];
      const last = list[list.length - 1];
      if (e.shiftKey && document.activeElement === first) {
        e.preventDefault(); last.focus();
      } else if (!e.shiftKey && document.activeElement === last) {
        e.preventDefault(); first.focus();
      }
    };
    container.addEventListener('keydown', onKey);
    return () => container.removeEventListener('keydown', onKey);
  }

  /** Confirm Call with visible number; optional post-call enquiry prompt (never forced). */
  function showCallDialog({ phone, businessName, providerId, onCall } = {}) {
    if (!phone) {
      toast(FixiI18n.t('call_no_phone'), 'warning');
      return;
    }
    const existing = document.getElementById('call-dialog');
    if (existing) existing.remove();

    const backdrop = document.createElement('div');
    backdrop.id = 'call-dialog';
    backdrop.className = 'modal-backdrop';
    backdrop.setAttribute('role', 'dialog');
    backdrop.setAttribute('aria-modal', 'true');
    backdrop.setAttribute('aria-labelledby', 'call-dialog-title');
    const title = businessName ? `${FixiI18n.t('call')} ${businessName}` : FixiI18n.t('call_provider');
    backdrop.innerHTML = `
      <div class="modal-panel" role="document">
        <h2 id="call-dialog-title">${escapeHtml(title)}</h2>
        <p class="muted">${escapeHtml(FixiI18n.t('call_help'))}</p>
        <div class="phone-display" id="call-phone-value">${escapeHtml(phone)}</div>
        <div class="row" style="justify-content:flex-end;flex-wrap:wrap">
          <button type="button" class="btn btn-ghost" data-call-cancel>${escapeHtml(FixiI18n.t('cancel'))}</button>
          <button type="button" class="btn btn-secondary" data-call-copy>${escapeHtml(FixiI18n.t('copy_number'))}</button>
          <a class="btn btn-primary" data-call-now href="tel:${escapeHtml(phone)}">${escapeHtml(FixiI18n.t('call_now'))}</a>
        </div>
      </div>`;
    document.body.appendChild(backdrop);
    const panel = backdrop.querySelector('.modal-panel');
    const releaseTrap = trapFocus(panel);
    const previouslyFocused = document.activeElement;

    const close = () => {
      releaseTrap();
      backdrop.remove();
      document.removeEventListener('keydown', onKey);
      if (previouslyFocused && previouslyFocused.focus) previouslyFocused.focus();
    };
    const onKey = (ev) => { if (ev.key === 'Escape') { ev.preventDefault(); close(); } };
    document.addEventListener('keydown', onKey);
    backdrop.addEventListener('click', (e) => { if (e.target === backdrop) close(); });
    backdrop.querySelector('[data-call-cancel]').addEventListener('click', close);
    backdrop.querySelector('[data-call-copy]').addEventListener('click', async () => {
      try {
        await navigator.clipboard.writeText(phone);
        toast(FixiI18n.t('number_copied'), 'success');
      } catch {
        const range = document.createRange();
        range.selectNodeContents(backdrop.querySelector('#call-phone-value'));
        const sel = window.getSelection();
        sel.removeAllRanges();
        sel.addRange(range);
        toast(FixiI18n.t('copy_manual'), 'warning');
      }
    });
    backdrop.querySelector('[data-call-now]').addEventListener('click', async () => {
      if (typeof onCall === 'function') {
        try { await onCall(); } catch (_) { /* non-blocking */ }
      }
      setTimeout(() => {
        close();
        if (providerId) promptOptionalEnquiry(providerId, businessName);
      }, 350);
    });
    backdrop.querySelector('[data-call-cancel]').focus();
  }

  /** After Call — optional enquiry, never forced. */
  function promptOptionalEnquiry(providerId, businessName) {
    if (document.getElementById('post-call-dialog')) return;
    const backdrop = document.createElement('div');
    backdrop.id = 'post-call-dialog';
    backdrop.className = 'modal-backdrop';
    backdrop.setAttribute('role', 'dialog');
    backdrop.setAttribute('aria-modal', 'true');
    backdrop.setAttribute('aria-labelledby', 'post-call-title');
    const name = businessName || FixiI18n.t('provider');
    backdrop.innerHTML = `
      <div class="modal-panel">
        <h2 id="post-call-title">${escapeHtml(FixiI18n.t('after_call_title'))}</h2>
        <p class="muted">${escapeHtml(FixiI18n.t('after_call_body').replace('{name}', name))}</p>
        <div class="row" style="justify-content:flex-end;flex-wrap:wrap">
          <button type="button" class="btn btn-ghost" data-skip>${escapeHtml(FixiI18n.t('not_now'))}</button>
          <a class="btn btn-primary" href="/pages/customer/enquiry.html?providerId=${Number(providerId)}">${escapeHtml(FixiI18n.t('enquire'))}</a>
        </div>
      </div>`;
    document.body.appendChild(backdrop);
    const panel = backdrop.querySelector('.modal-panel');
    const releaseTrap = trapFocus(panel);
    const close = () => {
      releaseTrap();
      backdrop.remove();
      document.removeEventListener('keydown', onKey);
    };
    const onKey = (ev) => { if (ev.key === 'Escape') close(); };
    document.addEventListener('keydown', onKey);
    backdrop.addEventListener('click', (e) => { if (e.target === backdrop) close(); });
    backdrop.querySelector('[data-skip]').addEventListener('click', close);
    backdrop.querySelector('[data-skip]').focus();
  }

  function money(n) {
    if (n == null) return '—';
    return '₹' + Number(n).toLocaleString('en-IN');
  }

  function qs(sel, root = document) { return root.querySelector(sel); }
  function qsa(sel, root = document) { return [...root.querySelectorAll(sel)]; }
  function params() { return new URLSearchParams(location.search); }

  function escapeHtml(s) {
    return String(s || '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
  }

  /* ---------- Journey / search context (behavioural) ---------- */
  function loadJourney() {
    try {
      return JSON.parse(localStorage.getItem(JOURNEY_KEY) || '{}') || {};
    } catch { return {}; }
  }
  function saveJourney(patch) {
    const next = { ...loadJourney(), ...patch, updatedAt: Date.now() };
    localStorage.setItem(JOURNEY_KEY, JSON.stringify(next));
    return next;
  }
  function clearJourney() {
    localStorage.removeItem(JOURNEY_KEY);
    renderJourneyBar();
  }
  function setJourneyStep(stepId) {
    const j = saveJourney({ step: stepId });
    renderJourneyBar();
    return j;
  }
  function saveSearchContext(ctx) {
    localStorage.setItem(SEARCH_CTX_KEY, JSON.stringify({ ...ctx, savedAt: Date.now() }));
    if (ctx.city || ctx.categoryId || ctx.categoryName) {
      saveJourney({
        city: ctx.city || '',
        categoryId: ctx.categoryId || '',
        categoryName: ctx.categoryName || '',
        step: ctx.step || loadJourney().step || 'pros'
      });
    }
  }
  function loadSearchContext() {
    try { return JSON.parse(localStorage.getItem(SEARCH_CTX_KEY) || 'null'); } catch { return null; }
  }
  function browseUrlFromContext(ctx) {
    const c = ctx || loadSearchContext() || loadJourney();
    const q = new URLSearchParams();
    if (c?.city) q.set('city', c.city);
    if (c?.categoryId) q.set('categoryId', c.categoryId);
    if (c?.q) q.set('q', c.q);
    const s = q.toString();
    return '/pages/customer/browse.html' + (s ? '?' + s : '');
  }

  function renderJourneyBar(forceStep) {
    const path = location.pathname;
    const show = /\/(browse|provider|enquiry|smart-finder|compare)\.html/.test(path) || path.endsWith('/index.html') || path === '/';
    let bar = document.getElementById('journey-bar');
    if (!show) {
      if (bar) bar.remove();
      return;
    }
    if (!bar) {
      bar = document.createElement('div');
      bar.id = 'journey-bar';
      bar.className = 'journey-bar';
      bar.setAttribute('aria-label', FixiI18n.t('journey_label'));
      const header = document.querySelector('.site-header');
      if (header) header.insertAdjacentElement('afterend', bar);
      else document.body.insertAdjacentElement('afterbegin', bar);
    }
    const j = loadJourney();
    let current = forceStep || j.step || 'service';
    if (/browse\.html/.test(path)) current = j.city || j.categoryId ? 'pros' : (j.step === 'service' ? 'location' : (j.step || 'location'));
    if (/provider\.html/.test(path)) current = 'pros';
    if (/enquiry\.html/.test(path)) current = 'contact';
    if (/compare\.html/.test(path)) current = 'pros';

    const idx = STEPS.findIndex(s => s.id === current);
    const ctxBits = [];
    if (j.categoryName) ctxBits.push(j.categoryName);
    if (j.city) ctxBits.push(j.city);

    bar.innerHTML = `<div class="container journey-inner">
      <ol class="journey-steps">
        ${STEPS.map((s, i) => {
          const done = idx > i;
          const cur = idx === i;
          const cls = cur ? 'is-current' : (done ? 'is-done' : '');
          const href = s.id === 'contact' && j.providerId
            ? `/pages/customer/enquiry.html?providerId=${j.providerId}`
            : (s.id === 'pros' || s.id === 'location' ? browseUrlFromContext(j) : (s.href || '#'));
          const label = FixiI18n.t(s.labelKey);
          return `<li><a class="journey-step ${cls}" href="${href}" data-step="${s.id}" ${cur ? 'aria-current="step"' : ''}>
            <span class="num" aria-hidden="true">${i + 1}</span><span class="lbl">${escapeHtml(label)}</span>
          </a></li>`;
        }).join('')}
      </ol>
      <div class="journey-actions">
        <button type="button" class="btn btn-ghost" id="journey-back">${escapeHtml(FixiI18n.t('back'))}</button>
        <button type="button" class="btn btn-ghost" id="journey-skip">${escapeHtml(FixiI18n.t('skip_step'))}</button>
      </div>
      ${ctxBits.length ? `<p class="journey-context">${escapeHtml(FixiI18n.t('your_filters'))}: ${escapeHtml(ctxBits.join(' · '))}</p>` : ''}
    </div>`;

    bar.querySelector('#journey-back')?.addEventListener('click', () => {
      const i = Math.max(0, idx - 1);
      const prev = STEPS[i];
      setJourneyStep(prev.id);
      if (prev.id === 'service') location.href = '/index.html#categories';
      else if (prev.id === 'contact' && j.providerId) location.href = `/pages/customer/provider.html?id=${j.providerId}`;
      else location.href = browseUrlFromContext(j);
    });
    bar.querySelector('#journey-skip')?.addEventListener('click', () => {
      const next = STEPS[Math.min(STEPS.length - 1, idx + 1)];
      setJourneyStep(next.id);
      toast(FixiI18n.t('step_skipped'), 'info');
      if (next.id === 'contact' && j.providerId) location.href = `/pages/customer/enquiry.html?providerId=${j.providerId}`;
      else if (next.id === 'service') location.href = '/index.html#categories';
      else location.href = browseUrlFromContext(j);
    });
  }

  /* ---------- Compare (max 3, removable chips, preserve search) ---------- */
  function compareState() {
    try { return JSON.parse(localStorage.getItem('fixi_compare') || '[]'); } catch { return []; }
  }
  function setCompare(ids) {
    localStorage.setItem('fixi_compare', JSON.stringify(ids.slice(0, 3).map(Number)));
    renderCompareBar();
  }
  function toggleCompare(id) {
    let ids = compareState().map(Number);
    const n = Number(id);
    if (ids.includes(n)) {
      ids = ids.filter(x => x !== n);
      toast(FixiI18n.t('compare_removed'), 'info');
    } else {
      if (ids.length >= 3) {
        toast(FixiI18n.t('compare_max'), 'warning');
        return false;
      }
      ids.push(n);
      toast(`${ids.length}/3 ${FixiI18n.t('compare_added')}`, 'success');
    }
    setCompare(ids);
    if (window.FixiSounds) FixiSounds.click();
    return true;
  }
  function removeCompare(id) {
    setCompare(compareState().map(Number).filter(x => x !== Number(id)));
    toast(FixiI18n.t('compare_removed'), 'info');
  }
  function renderCompareBar() {
    let bar = document.getElementById('compare-bar');
    if (!bar) {
      bar = document.createElement('div');
      bar.id = 'compare-bar';
      bar.className = 'compare-bar';
      bar.innerHTML = `<div class="compare-chips" id="compare-chips"></div>
        <span id="compare-count"></span>
        <a class="btn btn-primary" href="/pages/customer/compare.html">${escapeHtml(FixiI18n.t('compare_now'))}</a>
        <button type="button" class="btn btn-secondary" id="compare-clear">${escapeHtml(FixiI18n.t('clear'))}</button>
        <a class="btn btn-ghost" id="compare-back-search" href="/pages/customer/browse.html" style="color:#fff;border-color:rgba(255,255,255,.4)">${escapeHtml(FixiI18n.t('back_to_results'))}</a>`;
      document.body.appendChild(bar);
      bar.querySelector('#compare-clear').addEventListener('click', () => {
        setCompare([]);
        toast(FixiI18n.t('compare_cleared'), 'info');
      });
    }
    const ids = compareState();
    bar.classList.toggle('show', ids.length > 0);
    document.body.classList.toggle('has-compare-bar', ids.length > 0);
    const count = bar.querySelector('#compare-count');
    if (count) count.textContent = `${ids.length}/3`;
    const chips = bar.querySelector('#compare-chips');
    if (chips) {
      chips.innerHTML = ids.map(id =>
        `<span class="compare-chip">#${id}<button type="button" data-rm-compare="${id}" aria-label="${escapeHtml(FixiI18n.t('remove'))}">×</button></span>`
      ).join('');
      chips.querySelectorAll('[data-rm-compare]').forEach(btn => {
        btn.addEventListener('click', () => removeCompare(btn.dataset.rmCompare));
      });
    }
    const back = bar.querySelector('#compare-back-search');
    if (back) back.href = browseUrlFromContext();
  }

  function formatApproxDistance(distanceKm, { unavailable = false } = {}) {
    if (distanceKm == null || Number.isNaN(Number(distanceKm))) {
      return unavailable
        ? (window.FixiI18n ? FixiI18n.t('distance_unavailable') : 'Distance unavailable')
        : '';
    }
    const km = Number(distanceKm);
    const label = window.FixiI18n ? FixiI18n.t('approx_km_away') : 'km away (approx.)';
    return `~${km} ${label}`;
  }

  function materialDecisionLabel(decision) {
    const d = String(decision || 'PENDING').toUpperCase();
    const map = {
      PENDING: window.FixiI18n ? FixiI18n.t('mat_undecided') : 'Undecided',
      DECLINED: window.FixiI18n ? FixiI18n.t('mat_declined') : 'Declined',
      ALREADY_HAVE: window.FixiI18n ? FixiI18n.t('mat_already_have') : 'Already have',
      BOUGHT_LOCALLY: window.FixiI18n ? FixiI18n.t('mat_bought_locally') : 'Bought locally',
      WILL_BUY_MYSELF: window.FixiI18n ? FixiI18n.t('mat_buy_myself') : "I'll buy it myself",
      MART_DEMO_CHECKOUT: window.FixiI18n ? FixiI18n.t('mat_mart_demo') : 'Demo Mart checkout',
      ACCEPTED: window.FixiI18n ? FixiI18n.t('mat_undecided') : 'Undecided'
    };
    return map[d] || d;
  }

  /** Full-size photo lightbox with next/prev and Escape. urls: string[] of blob or http URLs. */
  function openLightbox(urls, startIndex = 0, altPrefix = 'Photo') {
    const list = (urls || []).filter(Boolean);
    if (!list.length) return;
    let idx = Math.max(0, Math.min(startIndex, list.length - 1));
    let root = document.getElementById('fixi-lightbox');
    if (!root) {
      root = document.createElement('div');
      root.id = 'fixi-lightbox';
      document.body.appendChild(root);
    }
    const render = () => {
      root.innerHTML = `
        <div class="lightbox-backdrop" role="dialog" aria-modal="true" aria-label="Photo viewer">
          <button type="button" class="lightbox-close icon-btn" aria-label="Close">✕</button>
          ${list.length > 1 ? `<button type="button" class="lightbox-nav lightbox-prev" aria-label="Previous">‹</button>` : ''}
          <img class="lightbox-img" src="${escapeHtml(list[idx])}" alt="${escapeHtml(altPrefix + ' ' + (idx + 1))}">
          ${list.length > 1 ? `<button type="button" class="lightbox-nav lightbox-next" aria-label="Next">›</button>` : ''}
          ${list.length > 1 ? `<p class="lightbox-count">${idx + 1} / ${list.length}</p>` : ''}
        </div>`;
      const close = () => {
        root.innerHTML = '';
        document.removeEventListener('keydown', onKey);
      };
      const onKey = (ev) => {
        if (ev.key === 'Escape') close();
        if (ev.key === 'ArrowRight' && list.length > 1) { idx = (idx + 1) % list.length; render(); }
        if (ev.key === 'ArrowLeft' && list.length > 1) { idx = (idx - 1 + list.length) % list.length; render(); }
      };
      document.addEventListener('keydown', onKey);
      root.querySelector('.lightbox-close').onclick = close;
      root.querySelector('.lightbox-backdrop').addEventListener('click', (e) => {
        if (e.target.classList.contains('lightbox-backdrop')) close();
      });
      root.querySelector('.lightbox-prev')?.addEventListener('click', (e) => {
        e.stopPropagation(); idx = (idx - 1 + list.length) % list.length; render();
      });
      root.querySelector('.lightbox-next')?.addEventListener('click', (e) => {
        e.stopPropagation(); idx = (idx + 1) % list.length; render();
      });
      trapFocus(root.querySelector('.lightbox-backdrop'));
    };
    render();
  }

  function providerCard(p, { compare = true } = {}) {
    const rating = p.averageRating != null ? p.averageRating.toFixed(1) : '—';
    const count = p.reviewCount || 0;
    const dist = formatApproxDistance(p.distanceKm, { unavailable: true });
    const cats = (p.categories || []).slice(0, 3).join(' · ');
    const inCompare = compareState().map(Number).includes(Number(p.id));
    return `
      <article class="card-interactive provider-card" data-provider-id="${p.id}"
        data-lat="${p.latitude != null ? p.latitude : ''}" data-lon="${p.longitude != null ? p.longitude : ''}"
        data-distance="${p.distanceKm != null ? p.distanceKm : ''}">
        <div class="row" style="justify-content:space-between">
          <h3><a href="/pages/customer/provider.html?id=${p.id}">${escapeHtml(p.businessName)}</a></h3>
        </div>
        <p class="muted">${escapeHtml(p.city || '')}${p.pinCode ? ' · ' + escapeHtml(p.pinCode) : ''} · ${escapeHtml(dist)}</p>
        <div class="meta-row">
          ${p.verificationStatus === 'APPROVED' ? trustChip('verified') : `<span class="badge badge-pending">${FixiI18n.t('pending')}</span>`}
          ${p.availableNow ? `<span class="badge badge-avail">${FixiI18n.t('available_only')}</span>` : ''}
          <span class="badge">${rating}★ · ${count} ${FixiI18n.t('reviews')}</span>
          ${count ? trustChip('review') : ''}
          ${cats ? `<span class="badge">${escapeHtml(cats)}</span>` : ''}
        </div>
        <p class="help" style="margin:0 0 .5rem;font-size:.8rem">${escapeHtml(FixiI18n.t('price_review_help'))}</p>
        <p class="price">${FixiI18n.t('starting')} ${money(p.startingPrice)}</p>
        <div class="row">
          <a class="btn btn-primary" href="/pages/customer/provider.html?id=${p.id}">${escapeHtml(FixiI18n.t('view'))}</a>
          ${compare ? `<button type="button" class="btn btn-ghost" data-compare="${p.id}" aria-pressed="${inCompare}">${inCompare ? escapeHtml(FixiI18n.t('in_compare')) : FixiI18n.t('compare')}</button>` : ''}
        </div>
      </article>`;
  }

  function verificationNext(status) {
    const s = String(status || '').toUpperCase();
    if (s === 'APPROVED') {
      return `<div class="verify-next ok" role="status">
        <strong>${escapeHtml(FixiI18n.t('verify_approved_title'))}</strong>
        <p class="help" style="margin:.35rem 0 0">${escapeHtml(FixiI18n.t('verify_approved_next'))}</p>
      </div>`;
    }
    if (s === 'REJECTED') {
      return `<div class="verify-next bad" role="status">
        <strong>${escapeHtml(FixiI18n.t('verify_rejected_title'))}</strong>
        <p class="help" style="margin:.35rem 0 0">${escapeHtml(FixiI18n.t('verify_rejected_next'))}</p>
      </div>`;
    }
    return `<div class="verify-next" role="status">
      <strong>${escapeHtml(FixiI18n.t('verify_pending_title'))}</strong>
      <p class="help" style="margin:.35rem 0 0">${escapeHtml(FixiI18n.t('verify_pending_next'))}</p>
    </div>`;
  }

  /* ---------- Enquiry draft persistence ---------- */
  function saveEnquiryDraft(providerId, data) {
    localStorage.setItem(DRAFT_KEY, JSON.stringify({ providerId: Number(providerId), ...data, savedAt: Date.now() }));
  }
  function loadEnquiryDraft(providerId) {
    try {
      const d = JSON.parse(localStorage.getItem(DRAFT_KEY) || 'null');
      if (!d || Number(d.providerId) !== Number(providerId)) return null;
      return d;
    } catch { return null; }
  }
  function clearEnquiryDraft(providerId) {
    const d = loadEnquiryDraft(providerId);
    if (d) localStorage.removeItem(DRAFT_KEY);
  }

  function mountChrome() {
    if (window.FixiA11y) FixiA11y.apply();
    if (window.FixiI18n) FixiI18n.apply();
    renderCompareBar();
    renderJourneyBar();
    document.addEventListener('click', (e) => {
      const btn = e.target.closest('[data-compare]');
      if (btn) {
        toggleCompare(btn.dataset.compare);
        // refresh pressed state if still on page
        const pressed = compareState().map(Number).includes(Number(btn.dataset.compare));
        btn.setAttribute('aria-pressed', pressed ? 'true' : 'false');
        btn.textContent = pressed ? FixiI18n.t('in_compare') : FixiI18n.t('compare');
      }
    });

    const soundBtn = document.getElementById('sound-toggle');
    if (soundBtn) {
      const sync = () => {
        const on = FixiSounds.enabled();
        soundBtn.setAttribute('aria-pressed', on ? 'true' : 'false');
        soundBtn.title = on ? FixiI18n.t('sound_on') : FixiI18n.t('sound_off');
      };
      sync();
      soundBtn.addEventListener('click', () => {
        FixiSounds.setEnabled(!FixiSounds.enabled());
        sync();
        FixiSounds.click();
        toast(FixiSounds.enabled() ? FixiI18n.t('sound_on') : FixiI18n.t('sound_off'), 'info');
      });
    }
    const a11yBtn = document.getElementById('a11y-toggle');
    if (a11yBtn) a11yBtn.addEventListener('click', () => FixiA11y.toggle());
    const langSel = document.getElementById('lang-select');
    if (langSel) {
      langSel.value = FixiI18n.lang();
      langSel.addEventListener('change', () => {
        FixiI18n.setLang(langSel.value);
        location.reload();
      });
    }
    const menu = document.getElementById('menu-toggle');
    const links = document.getElementById('nav-links');
    if (menu && links) {
      menu.addEventListener('click', () => {
        const open = links.classList.toggle('open');
        menu.setAttribute('aria-expanded', open ? 'true' : 'false');
      });
    }

    renderAuthChrome();

    syncProviderCtas();
    // Refresh session so role / verificationStatus stay accurate after login / page reload
    if (window.FixiAuth && FixiAuth.isLoggedIn()) {
      FixiAuth.refreshMe().then(() => {
        renderAuthChrome();
        syncProviderCtas();
      }).catch(() => syncProviderCtas());
    }
  }

  function accountHref() {
    const auth = window.FixiAuth || (typeof FixiAuth !== 'undefined' ? FixiAuth : null);
    if (!auth) return '/pages/customer/login.html';
    // Prefer role from persisted session (user JSON) so menu works even if token
    // refresh is mid-flight; still require a login signal (token or user record).
    const loggedIn = auth.isLoggedIn() || !!auth.user();
    if (!loggedIn) return '/pages/customer/login.html';
    const role = auth.roleOf();
    if (role === 'PROVIDER') return '/pages/provider/profile.html';
    if (role === 'ADMIN') return '/pages/admin/dashboard.html';
    if (role === 'CUSTOMER') return '/pages/customer/account.html';
    return '/pages/customer/login.html';
  }

  function accountLabel() {
    return window.FixiI18n ? FixiI18n.t('nav_account') : 'My account';
  }

  function userInitials(u) {
    const name = String(u?.fullName || u?.email || '?').trim();
    const parts = name.split(/\s+/).filter(Boolean);
    if (parts.length >= 2) return (parts[0][0] + parts[1][0]).toUpperCase();
    if (parts.length === 1 && parts[0].length >= 2) return parts[0].slice(0, 2).toUpperCase();
    return (parts[0]?.[0] || '?').toUpperCase();
  }

  /** Dashboard link in primary nav for customers; My account lives in avatar menu. */
  function syncAuthNavLinks() {
    document.querySelectorAll('[data-auth-nav]').forEach(el => el.remove());
    const nav = document.getElementById('nav-links');
    if (!nav || !window.FixiAuth || !FixiAuth.isLoggedIn()) return;
    const u = FixiAuth.user();
    if (!u) return;
    const dashHref = FixiAuth.dashboardFor(u.role);
    const dashLabel = window.FixiI18n ? FixiI18n.t('nav_dashboard') : 'Dashboard';
    const dashLink = FixiAuth.isProviderAccount()
      ? ''
      : `<a href="${dashHref}" data-auth-nav="dashboard" data-i18n="nav_dashboard">${escapeHtml(dashLabel)}</a>`;
    // Mobile drawer still offers My account for reachability alongside avatar menu.
    nav.insertAdjacentHTML('beforeend', `
      <a href="${accountHref()}" data-auth-nav="account" class="nav-account-mobile" data-i18n="nav_account">${escapeHtml(accountLabel())}</a>
      ${dashLink}
    `);
    if (window.FixiI18n) FixiI18n.apply(nav);
  }

  function closeUserMenu() {
    const menu = document.getElementById('user-menu');
    const btn = document.getElementById('user-avatar-btn');
    if (menu) menu.hidden = true;
    if (btn) btn.setAttribute('aria-expanded', 'false');
  }

  function renderAuthSlot(authSlot) {
    if (!authSlot) return;
    const u = FixiAuth.user();
    if (u) {
      const initials = userInitials(u);
      const name = escapeHtml(u.fullName || u.email || 'Account');
      authSlot.innerHTML = `
        <div class="user-menu-wrap" id="user-menu-wrap">
          <button type="button" class="user-avatar-btn" id="user-avatar-btn"
            aria-haspopup="menu" aria-expanded="false" aria-controls="user-menu"
            title="${name}" aria-label="${escapeHtml(accountLabel())}">
            <span class="user-avatar" aria-hidden="true">${escapeHtml(initials)}</span>
          </button>
          <div class="user-menu" id="user-menu" role="menu" hidden>
            <p class="user-menu-name">${name}</p>
            <a role="menuitem" href="${accountHref()}" id="user-menu-account" data-i18n="nav_account">${escapeHtml(accountLabel())}</a>
          </div>
        </div>
        <button type="button" class="btn btn-secondary btn-auth" id="logout-btn" data-i18n="logout">Log out</button>`;
      if (window.FixiI18n) FixiI18n.apply(authSlot);
      const avatarBtn = authSlot.querySelector('#user-avatar-btn');
      const menu = authSlot.querySelector('#user-menu');
      avatarBtn.addEventListener('click', (ev) => {
        ev.stopPropagation();
        const open = menu.hidden;
        menu.hidden = !open;
        avatarBtn.setAttribute('aria-expanded', open ? 'true' : 'false');
      });
      menu.addEventListener('click', (ev) => ev.stopPropagation());
      authSlot.querySelector('#logout-btn').addEventListener('click', () => {
        FixiAuth.clear();
        syncProviderCtas();
        location.href = '/index.html';
      });
      if (!document.body.dataset.userMenuBound) {
        document.body.dataset.userMenuBound = '1';
        document.addEventListener('click', () => closeUserMenu());
        document.addEventListener('keydown', (ev) => {
          if (ev.key === 'Escape') closeUserMenu();
        });
      }
    } else {
      authSlot.innerHTML = `<a class="btn btn-secondary btn-auth" href="/pages/customer/login.html" data-i18n="nav_login">Log in</a>`;
      if (window.FixiI18n) FixiI18n.apply(authSlot);
    }
  }

  function renderAuthChrome() {
    renderAuthSlot(document.getElementById('auth-slot'));
    syncAuthNavLinks();
  }

  function providerCtaLabel() {
    if (!window.FixiAuth || !FixiAuth.isProviderAccount()) {
      return window.FixiI18n ? FixiI18n.t('nav_join') : 'Join as Provider';
    }
    const status = FixiAuth.providerVerificationStatus();
    if (status === 'PENDING') return window.FixiI18n ? FixiI18n.t('provider_status') : 'Application status';
    if (status === 'REJECTED') return window.FixiI18n ? FixiI18n.t('provider_status_rejected') : 'Verification update';
    return window.FixiI18n ? FixiI18n.t('provider_dashboard') : 'Provider dashboard';
  }

  function providerCtaHref() {
    if (window.FixiAuth && FixiAuth.isProviderAccount()) return '/pages/provider/dashboard.html';
    return '/pages/provider/register.html';
  }

  function providerNavLink() {
    const isProvider = window.FixiAuth && FixiAuth.isProviderAccount();
    const label = providerCtaLabel();
    if (isProvider) {
      return `<a href="${providerCtaHref()}" id="nav-provider-cta" data-provider-cta="nav" data-provider-mode="account">${escapeHtml(label)}</a>`;
    }
    return `<a href="${providerCtaHref()}" id="nav-provider-cta" data-provider-cta="nav" data-i18n="nav_join">${escapeHtml(label)}</a>`;
  }

  function looksLikeJoinCta(el) {
    const href = (el.getAttribute('href') || '').toLowerCase();
    const text = (el.textContent || '').trim().toLowerCase();
    const i18n = el.getAttribute('data-i18n') || '';
    return href.includes('/pages/provider/register.html')
      || href.includes('/pages/provider/login.html')
      || i18n === 'nav_join'
      || /join as provider|register as provider|join fixi|प्रोवाइडर बनें|provider login/.test(text);
  }

  /** Hide every Join / Register / Login-as-Provider control for providers; show dashboard/status instead. */
  function syncProviderCtas() {
    const isProvider = window.FixiAuth && FixiAuth.isProviderAccount();
    const href = providerCtaHref();
    const label = providerCtaLabel();

    document.querySelectorAll('[data-provider-cta]').forEach(el => {
      if (el.tagName === 'A' || el.tagName === 'BUTTON') {
        if (isProvider) {
          if (el.tagName === 'A') el.setAttribute('href', href);
          el.textContent = label;
          el.removeAttribute('data-i18n');
          el.setAttribute('data-provider-mode', 'account');
        } else {
          if (el.tagName === 'A' && !el.getAttribute('href')) el.setAttribute('href', '/pages/provider/register.html');
          el.setAttribute('data-i18n', 'nav_join');
          el.removeAttribute('data-provider-mode');
          if (window.FixiI18n) el.textContent = FixiI18n.t('nav_join');
        }
      }
    });

    if (isProvider) {
      // Sweep any leftover Join/Register/Login-as-provider anchors anywhere on the page.
      document.querySelectorAll('a').forEach(a => {
        if (a.closest('#auth-slot')) return;
        if (a.hasAttribute('data-auth-nav')) return;
        if (!looksLikeJoinCta(a)) return;
        a.setAttribute('href', href);
        a.textContent = label;
        a.removeAttribute('data-i18n');
        a.setAttribute('data-provider-cta', a.getAttribute('data-provider-cta') || 'swept');
        a.setAttribute('data-provider-mode', 'account');
      });
      // Never leave Join wording on buttons either.
      document.querySelectorAll('button').forEach(btn => {
        const text = (btn.textContent || '').trim().toLowerCase();
        if (/join as provider|register as provider|प्रोवाइडर बनें/.test(text)) {
          btn.hidden = true;
        }
      });
    }

    const navCta = document.getElementById('nav-provider-cta');
    if (navCta) {
      navCta.outerHTML = providerNavLink();
    }

    const foot = document.getElementById('footer-provider-links');
    if (foot) {
      if (isProvider) {
        foot.innerHTML = `<a href="${href}" data-provider-cta="footer" data-provider-mode="account">${escapeHtml(label)}</a><br>
          <a href="${accountHref()}">${escapeHtml(accountLabel())}</a>`;
      } else {
        foot.innerHTML = `<a href="/pages/provider/register.html" data-provider-cta="footer" data-i18n="nav_join">Join as Provider</a><br>
          <a href="/pages/provider/login.html" data-provider-login="1">Provider login</a>`;
        if (window.FixiI18n) FixiI18n.apply(foot);
      }
    }

    let fab = document.getElementById('join-provider-fab');
    if (isProvider) {
      if (fab) fab.remove();
      // Also remove any duplicate FABs.
      document.querySelectorAll('.join-provider-fab').forEach(el => el.remove());
    } else if (!fab && document.body) {
      fab = document.createElement('a');
      fab.id = 'join-provider-fab';
      fab.className = 'join-provider-fab';
      fab.href = '/pages/provider/register.html';
      fab.setAttribute('data-provider-cta', 'fab');
      fab.setAttribute('data-i18n', 'nav_join');
      fab.textContent = window.FixiI18n ? FixiI18n.t('nav_join') : 'Join as Provider';
      document.body.appendChild(fab);
    } else if (fab) {
      fab.hidden = false;
      fab.href = '/pages/provider/register.html';
      fab.setAttribute('data-i18n', 'nav_join');
      fab.textContent = window.FixiI18n ? FixiI18n.t('nav_join') : 'Join as Provider';
    }

    const regWrap = document.getElementById('register-link-wrap');
    if (regWrap && isProvider) {
      regWrap.innerHTML = `<a href="${href}" data-provider-cta="login-register" data-provider-mode="account">${escapeHtml(label)}</a>`;
    }
    const loginAlt = document.getElementById('login-alt-links');
    if (loginAlt && isProvider) {
      loginAlt.innerHTML = `Signed in as provider · <a href="${href}">${escapeHtml(label)}</a> · <a href="${accountHref()}">${escapeHtml(accountLabel())}</a>`;
    }

    // Final assert: provider nav never says Join.
    const again = document.getElementById('nav-provider-cta');
    if (again && isProvider) {
      again.textContent = label;
      again.setAttribute('href', href);
      again.removeAttribute('data-i18n');
      again.setAttribute('data-provider-mode', 'account');
    }

    // Keep account/dashboard links arranged after CTA rewrites.
    syncAuthNavLinks();
  }

  function headerHtml() {
    return `
    <a class="skip-link" href="#main" data-i18n="skip_content">Skip to content</a>
    <header class="site-header">
      <div class="container nav">
        <a class="brand" href="/index.html" aria-label="FIXI home">
          <span class="brand-mark" aria-hidden="true">F</span>
          <span class="brand-copy">
            <span class="brand-text">FIXI</span>
            <span class="brand-tag" data-i18n="tagline">Find. Connect. Fix.</span>
          </span>
        </a>
        <nav class="nav-links" id="nav-links" aria-label="Primary">
          <a href="/index.html" data-i18n="nav_home">Home</a>
          <a href="/pages/customer/browse.html" data-i18n="nav_find">Find Services</a>
          <a href="/pages/customer/mart.html" data-i18n="nav_mart">FIXI Mart</a>
          ${providerNavLink()}
        </nav>
        <div class="nav-actions">
          <label class="sr-only" for="lang-select" data-i18n="lang">Language</label>
          <select id="lang-select" class="select nav-lang" aria-label="Language">
            <option value="en">EN</option>
            <option value="hi">HI</option>
          </select>
          <button type="button" class="icon-btn" id="sound-toggle" aria-pressed="true" title="Sounds">♪</button>
          <button type="button" class="icon-btn" id="a11y-toggle" data-i18n-aria="a11y" aria-label="Accessibility">♿</button>
          <div id="auth-slot" class="auth-slot"></div>
          <button type="button" class="icon-btn menu-toggle" id="menu-toggle" aria-label="Menu" aria-controls="nav-links" aria-expanded="false">☰</button>
        </div>
      </div>
    </header>`;
  }

  function footerHtml() {
    return `
    <footer class="site-footer">
      <div class="container footer-grid">
        <div>
          <div class="footer-brand">FIXI</div>
          <p data-i18n="tagline">Find. Connect. Fix.</p>
        </div>
        <div>
          <strong data-i18n="nav_login">Customer</strong>
          <p><a href="/pages/customer/browse.html" data-i18n="nav_find">Find services</a><br>
          <a href="/pages/customer/mart.html" data-i18n="nav_mart">FIXI Mart</a><br>
          <a href="/pages/customer/login.html" data-i18n="nav_login">Log in</a></p>
        </div>
        <div>
          <strong data-i18n="nav_provider_section">Provider</strong>
          <p id="footer-provider-links"></p>
        </div>
        <div>
          <strong data-i18n="trust_title">Trust</strong>
          <p data-i18n="trust_body">Verification and ratings reflect real reviews and admin checks.</p>
        </div>
      </div>
      <div class="container footer-copy">© FIXI · Human Factors course project · Demo payments labeled clearly</div>
    </footer>`;
  }

  function shell(mainHtml) {
    document.body.classList.add('page-shell');
    document.body.insertAdjacentHTML('afterbegin', headerHtml());
    const main = document.createElement('main');
    main.id = 'main';
    main.innerHTML = mainHtml;
    document.body.appendChild(main);
    document.body.insertAdjacentHTML('beforeend', footerHtml());
    mountChrome();
  }

  function breadcrumbs(items) {
    const parts = items.map((it, i) => {
      const last = i === items.length - 1;
      if (last || !it.href) {
        return `<span aria-current="page">${escapeHtml(it.label)}</span>`;
      }
      return `<a href="${escapeHtml(it.href)}">${escapeHtml(it.label)}</a><span aria-hidden="true">/</span>`;
    }).join(' ');
    return `<nav class="breadcrumb" aria-label="Breadcrumb">${parts}</nav>`;
  }

  function trustChip(kind) {
    const map = {
      verified: ['trust-verified', FixiI18n.t('trust_verified')],
      provider: ['trust-provider', FixiI18n.t('trust_provider')],
      review: ['trust-review', FixiI18n.t('trust_review')],
      demo: ['trust-demo', FixiI18n.t('trust_demo')]
    };
    const [cls, label] = map[kind] || map.provider;
    return `<span class="trust-chip ${cls}">${escapeHtml(label)}</span>`;
  }

  function statusChip(status) {
    const s = String(status || '').toUpperCase();
    let cls = '';
    if (['COMPLETED', 'DELIVERED', 'APPROVED', 'ACCEPTED'].includes(s)) cls = 'ok';
    else if (['CANCELLED', 'REJECTED', 'SUSPENDED'].includes(s)) cls = 'bad';
    else if (['PENDING', 'SUBMITTED', 'ESTIMATE_SENT', 'ESTIMATE_DECLINED', 'PLACED', 'VIEWED'].includes(s)) cls = 'warn';
    return `<span class="status-chip ${cls}">${escapeHtml(status || '—')}</span>`;
  }

  function skeletonCards(n = 3) {
    return Array.from({ length: n }, () => `<div class="skeleton skeleton-card" aria-hidden="true"></div>`).join('');
  }

  function setBusy(btn, busy, busyLabel) {
    if (!btn) return;
    if (busy) {
      btn.dataset.prevLabel = btn.textContent;
      if (busyLabel) btn.textContent = busyLabel;
      btn.setAttribute('aria-busy', 'true');
      btn.disabled = true;
      btn.classList.add('busy');
    } else {
      if (btn.dataset.prevLabel) btn.textContent = btn.dataset.prevLabel;
      btn.removeAttribute('aria-busy');
      btn.disabled = false;
      btn.classList.remove('busy');
    }
  }

  function saveLocationPref(city, pin) {
    const pref = { city: city || '', pin: pin || '', savedAt: Date.now() };
    localStorage.setItem('fixi_location_pref', JSON.stringify(pref));
    if (city) saveJourney({ city });
    return pref;
  }
  function loadLocationPref() {
    try { return JSON.parse(localStorage.getItem('fixi_location_pref') || 'null'); } catch { return null; }
  }

  function rememberViewedProvider(summary) {
    if (!summary || !summary.id) return;
    let list = [];
    try { list = JSON.parse(localStorage.getItem('fixi_recent_providers') || '[]'); } catch { list = []; }
    list = list.filter(x => Number(x.id) !== Number(summary.id));
    list.unshift({ id: summary.id, businessName: summary.businessName, city: summary.city || '' });
    localStorage.setItem('fixi_recent_providers', JSON.stringify(list.slice(0, 5)));
    saveJourney({ providerId: summary.id, step: 'pros' });
  }
  function recentProviders() {
    try { return JSON.parse(localStorage.getItem('fixi_recent_providers') || '[]'); } catch { return []; }
  }
  function recentProvidersHtml() {
    const list = recentProviders();
    if (!list.length) return '';
    return `<div class="recent-strip" aria-label="${escapeHtml(FixiI18n.t('recently_viewed'))}">
      <span class="muted" style="align-self:center">${escapeHtml(FixiI18n.t('recently_viewed'))}:</span>
      ${list.map(p => `<a class="recent-chip" href="/pages/customer/provider.html?id=${p.id}">${escapeHtml(p.businessName)}</a>`).join('')}
    </div>`;
  }

  /**
   * Format provider weekly hours.
   * API dayOfWeek: 0=Sunday … 6=Saturday (see ProviderAvailability).
   */
  function formatSchedule(availability) {
    const rows = (availability || [])
      .slice()
      .sort((a, b) => Number(a.dayOfWeek) - Number(b.dayOfWeek));
    if (!rows.length) {
      return `<p class="schedule-empty muted">${escapeHtml(FixiI18n.t('hours_not_set'))}</p>`;
    }
    return `<ul class="schedule-list" role="list">
      ${rows.map(a => {
        const day = FixiI18n.weekdayName(a.dayOfWeek);
        const open = a.available !== false;
        const hours = open
          ? `${escapeHtml(a.startTime || '—')} – ${escapeHtml(a.endTime || '—')}`
          : escapeHtml(FixiI18n.t('closed'));
        return `<li class="schedule-row ${open ? '' : 'is-closed'}">
          <span class="schedule-day">${escapeHtml(day)}</span>
          <span class="schedule-hours">${hours}</span>
        </li>`;
      }).join('')}
    </ul>`;
  }

  function normalizeEmail(raw) {
    return String(raw || '').trim().toLowerCase();
  }

  function isValidEmail(raw) {
    const email = normalizeEmail(raw);
    if (!email || email.length > 180) return false;
    if (email.includes(' ') || email.includes('..') || email.includes('@.') || email.startsWith('.') || email.endsWith('.')) {
      return false;
    }
    // Practical format check — allow apostrophe in local part (O'Neil@…); require domain.tld
    return /^[A-Za-z0-9._%+'’-]+@[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?(?:\.[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?)+$/.test(email);
  }

  /** Returns normalized email or throws Error. */
  function readValidatedEmail(inputOrId) {
    const input = typeof inputOrId === 'string' ? document.getElementById(inputOrId) : inputOrId;
    const raw = input ? input.value : '';
    const email = normalizeEmail(raw);
    if (input) input.value = email;
    if (!isValidEmail(email)) {
      const msg = window.FixiI18n ? FixiI18n.t('email_invalid') : 'Enter a valid email address';
      throw new Error(msg);
    }
    return email;
  }

  /** India mobile: exactly 10 digits, optional +91/0 prefix stripped. */
  function normalizePhoneDigits(raw) {
    let digits = String(raw || '').replace(/\D/g, '');
    if (digits.length === 12 && digits.startsWith('91')) digits = digits.slice(2);
    else if (digits.length === 11 && digits.startsWith('0')) digits = digits.slice(1);
    return digits;
  }

  function isValidIndianPhone(raw) {
    return /^[6-9]\d{9}$/.test(normalizePhoneDigits(raw));
  }

  function phoneFieldHtml({ id = 'phone', value = '', startReadonly = true } = {}) {
    const digits = normalizePhoneDigits(value);
    const ro = startReadonly ? 'readonly' : '';
    const editBtn = startReadonly
      ? `<button type="button" class="btn btn-ghost" data-phone-edit>${escapeHtml(window.FixiI18n ? FixiI18n.t('edit_phone') : 'Edit')}</button>`
      : '';
    return `<div class="field phone-field" data-phone-field>
      <label class="label" for="${id}">${escapeHtml(window.FixiI18n ? FixiI18n.t('phone') : 'Phone')}</label>
      <div class="row phone-field-row">
        <input class="input" id="${id}" name="${id}" inputmode="numeric" autocomplete="tel"
          maxlength="14" ${ro} value="${escapeHtml(digits)}"
          placeholder="10-digit mobile" aria-describedby="${id}-help">
        ${editBtn}
      </div>
      <p class="help" id="${id}-help">${escapeHtml(window.FixiI18n ? FixiI18n.t('phone_help') : 'Enter a 10-digit Indian mobile number.')}</p>
      <p class="error-text" data-phone-error hidden></p>
    </div>`;
  }

  function bindPhoneField(root = document) {
    (root.querySelectorAll ? root : document).querySelectorAll('[data-phone-field]').forEach(wrap => {
      const input = wrap.querySelector('input');
      const btn = wrap.querySelector('[data-phone-edit]');
      const err = wrap.querySelector('[data-phone-error]');
      if (!input || input.dataset.phoneBound === '1') return;
      input.dataset.phoneBound = '1';
      if (btn) {
        btn.addEventListener('click', () => {
          input.readOnly = false;
          input.focus();
          btn.hidden = true;
          if (err) { err.hidden = true; err.textContent = ''; }
        });
      }
      input.addEventListener('input', () => {
        const cleaned = normalizePhoneDigits(input.value);
        if (cleaned !== input.value.replace(/\D/g, '') && cleaned.length <= 10) {
          // keep typing flexible; normalize on blur/validate
        }
        if (err) err.hidden = true;
      });
      input.addEventListener('blur', () => {
        const n = normalizePhoneDigits(input.value);
        if (n) input.value = n;
      });
    });
  }

  /** Returns normalized 10-digit phone or throws Error with message. Blank allowed if allowBlank. */
  function readValidatedPhone(inputOrId, { allowBlank = true } = {}) {
    const input = typeof inputOrId === 'string' ? document.getElementById(inputOrId) : inputOrId;
    const wrap = input?.closest?.('[data-phone-field]');
    const err = wrap?.querySelector?.('[data-phone-error]');
    const raw = input ? input.value : '';
    const digits = normalizePhoneDigits(raw);
    if (!digits) {
      if (allowBlank) {
        if (err) { err.hidden = true; err.textContent = ''; }
        return null;
      }
      const msg = window.FixiI18n ? FixiI18n.t('phone_invalid') : 'Phone must be a valid 10-digit Indian mobile number';
      if (err) { err.hidden = false; err.textContent = msg; }
      throw new Error(msg);
    }
    if (!/^[6-9]\d{9}$/.test(digits)) {
      const msg = window.FixiI18n ? FixiI18n.t('phone_invalid') : 'Phone must be a valid 10-digit Indian mobile number';
      if (err) { err.hidden = false; err.textContent = msg; }
      if (input) input.value = digits;
      throw new Error(msg);
    }
    if (input) input.value = digits;
    if (err) { err.hidden = true; err.textContent = ''; }
    return digits;
  }

  function locationFieldsHtml({
    addressId = 'addressLine', cityId = 'city', pinId = 'pinCode',
    latId = 'latitude', lonId = 'longitude',
    addressLine = '', city = '', pinCode = '',
    latitude = '', longitude = ''
  } = {}) {
    return `
      <div class="field">
        <label class="label" for="${addressId}">${escapeHtml(window.FixiI18n ? FixiI18n.t('address_area') : 'Address / area')}</label>
        <input class="input" id="${addressId}" value="${escapeHtml(addressLine || '')}" autocomplete="street-address">
      </div>
      <div class="field">
        <label class="label" for="${cityId}">${escapeHtml(window.FixiI18n ? FixiI18n.t('city') : 'City')}</label>
        <input class="input" id="${cityId}" value="${escapeHtml(city || '')}" autocomplete="address-level2">
      </div>
      <div class="field">
        <label class="label" for="${pinId}">${escapeHtml(window.FixiI18n ? FixiI18n.t('pin_code') : 'PIN')}</label>
        <input class="input" id="${pinId}" value="${escapeHtml(pinCode || '')}" inputmode="numeric" autocomplete="postal-code">
      </div>
      <input type="hidden" id="${latId}" value="${latitude != null && latitude !== '' ? escapeHtml(String(latitude)) : ''}">
      <input type="hidden" id="${lonId}" value="${longitude != null && longitude !== '' ? escapeHtml(String(longitude)) : ''}">
      <div class="row location-detect-row" data-location-detect
           data-address="${addressId}" data-city="${cityId}" data-pin="${pinId}" data-lat="${latId}" data-lon="${lonId}">
        <button type="button" class="btn btn-ghost" data-detect-location>
          ${escapeHtml(window.FixiI18n ? FixiI18n.t('detect_location') : 'Detect my location')}
        </button>
        <p class="help" data-location-status style="margin:0"></p>
      </div>
      <p class="help">${escapeHtml(window.FixiI18n ? FixiI18n.t('location_detect_help') : 'We fill address, city and PIN from your location. Coordinates are stored privately and not shown.')}</p>`;
  }

  function bindLocationDetect(root = document) {
    const scope = root.querySelectorAll ? root : document;
    scope.querySelectorAll('[data-location-detect]').forEach(wrap => {
      const btn = wrap.querySelector('[data-detect-location]');
      if (!btn || btn.dataset.bound === '1') return;
      btn.dataset.bound = '1';
      const status = wrap.querySelector('[data-location-status]');
      btn.addEventListener('click', async () => {
        if (!navigator.geolocation) {
          toast(window.FixiI18n ? FixiI18n.t('geo_unsupported') : 'Location is not supported in this browser', 'warning');
          return;
        }
        setBusy(btn, true, '…');
        if (status) status.textContent = window.FixiI18n ? FixiI18n.t('detecting_location') : 'Detecting location…';
        try {
          const pos = await new Promise((resolve, reject) => {
            navigator.geolocation.getCurrentPosition(resolve, reject, {
              enableHighAccuracy: true, timeout: 15000, maximumAge: 60000
            });
          });
          const lat = pos.coords.latitude;
          const lon = pos.coords.longitude;
          const latEl = document.getElementById(wrap.dataset.lat);
          const lonEl = document.getElementById(wrap.dataset.lon);
          if (latEl) latEl.value = String(lat);
          if (lonEl) lonEl.value = String(lon);
          let place = null;
          try {
            place = await FixiApi.get(`/geo/reverse?lat=${encodeURIComponent(lat)}&lon=${encodeURIComponent(lon)}`);
          } catch (ex) {
            throw new Error(ex.message || (window.FixiI18n ? FixiI18n.t('geo_reverse_failed') : 'Could not resolve address'));
          }
          const addrEl = document.getElementById(wrap.dataset.address);
          const cityEl = document.getElementById(wrap.dataset.city);
          const pinEl = document.getElementById(wrap.dataset.pin);
          if (addrEl && place.addressLine) addrEl.value = place.addressLine;
          else if (addrEl && place.area) addrEl.value = place.area;
          if (cityEl && place.city) cityEl.value = place.city;
          if (pinEl && place.pinCode) pinEl.value = place.pinCode;
          if (status) {
            const bits = [place.addressLine || place.area, place.city, place.pinCode].filter(Boolean);
            status.textContent = bits.length
              ? ((window.FixiI18n ? FixiI18n.t('location_filled') : 'Location filled') + ': ' + bits.join(', '))
              : (window.FixiI18n ? FixiI18n.t('location_coords_saved') : 'Location saved. Add city or PIN if needed.');
          }
          toast(window.FixiI18n ? FixiI18n.t('location_filled') : 'Location filled', 'success');
        } catch (ex) {
          const denied = ex && (ex.code === 1 || /denied/i.test(String(ex.message || '')));
          const msg = denied
            ? (window.FixiI18n ? FixiI18n.t('geo_denied') : 'Location permission denied — enter address manually')
            : (ex.message || (window.FixiI18n ? FixiI18n.t('geo_failed') : 'Could not detect location'));
          if (status) status.textContent = msg;
          toast(msg, 'warning');
        } finally {
          setBusy(btn, false);
        }
      });
    });
  }

  function readHiddenCoord(id) {
    const el = document.getElementById(id);
    if (!el || el.value === '' || el.value == null) return null;
    const n = Number(el.value);
    return Number.isFinite(n) ? n : null;
  }

  const api = {
    toast, money, qs, qsa, params, providerCard, escapeHtml, emptyState,
    maskPhone, showCallDialog, promptOptionalEnquiry, trapFocus,
    breadcrumbs, trustChip, statusChip, skeletonCards, setBusy, verificationNext,
    saveLocationPref, loadLocationPref, rememberViewedProvider, recentProviders, recentProvidersHtml,
    compareState, setCompare, toggleCompare, removeCompare, renderCompareBar,
    loadJourney, saveJourney, setJourneyStep, clearJourney, renderJourneyBar,
    saveSearchContext, loadSearchContext, browseUrlFromContext,
    saveEnquiryDraft, loadEnquiryDraft, clearEnquiryDraft, formatSchedule,
    mountChrome, headerHtml, footerHtml, shell, syncProviderCtas, formatApproxDistance,
    providerCtaLabel, providerCtaHref, accountHref, accountLabel, openLightbox, materialDecisionLabel,
    normalizePhoneDigits, isValidIndianPhone, phoneFieldHtml, bindPhoneField, readValidatedPhone,
    locationFieldsHtml, bindLocationDetect, readHiddenCoord,
    normalizeEmail, isValidEmail, readValidatedEmail, userInitials
  };
  window.FixiUI = api;
  return api;
})();
