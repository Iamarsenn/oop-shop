// OOP Shop interactions. The page works without this file; this adds motion and live updates.
(() => {
  'use strict';
  const reduce = matchMedia('(prefers-reduced-motion: reduce)').matches;
  const finePointer = matchMedia('(hover: hover) and (pointer: fine)').matches;
  const $ = (s, r = document) => r.querySelector(s);
  const $$ = (s, r = document) => Array.from(r.querySelectorAll(s));

  // A hidden copy of the text, so screen readers read words, not animated letters.
  function srCopy(el, text) {
    const s = document.createElement('span');
    s.className = 'sr';
    s.textContent = text;
    el.appendChild(s);
  }

  function restart(el, cls) {
    el.classList.remove(cls);
    void el.offsetWidth; // let the animation play again
    el.classList.add(cls);
  }

  // ------------------------------------------------------------ 2. number pop-in
  function popNumber(el, text) {
    const value = text === undefined ? el.textContent.trim() : text;
    el.textContent = '';
    srCopy(el, value);
    Array.from(value).forEach((ch, i) => {
      const s = document.createElement('span');
      s.className = 'pop-ch';
      s.setAttribute('aria-hidden', 'true');
      s.textContent = ch;
      s.style.animationDelay = (i * 35) + 'ms';
      el.appendChild(s);
    });
  }

  // ------------------------------------------------------------ 13. text reveal
  function revealText(el, base) {
    const text = el.textContent.trim().replace(/\s+/g, ' ');
    el.textContent = '';
    srCopy(el, text);
    text.split(' ').forEach((word, i) => {
      if (i) el.appendChild(document.createTextNode(' '));
      const outer = document.createElement('span');
      outer.className = 'rw';
      outer.setAttribute('aria-hidden', 'true');
      const inner = document.createElement('span');
      inner.textContent = word;
      inner.style.animationDelay = ((base || 0) + i * 80) + 'ms';
      outer.appendChild(inner);
      el.appendChild(outer);
    });
  }

  // ------------------------------------------------------------ 17. toasts
  const toastRegion = $('#toasts');

  function closeToast(t) {
    if (t.classList.contains('closing')) return;
    t.classList.add('closing');
    setTimeout(() => t.remove(), reduce ? 0 : 260);
  }

  function wireToast(t) {
    const life = t.classList.contains('error') ? 6000 : 3500;
    let timer = setTimeout(() => closeToast(t), life);
    t.addEventListener('mouseenter', () => clearTimeout(timer));
    t.addEventListener('mouseleave', () => { timer = setTimeout(() => closeToast(t), 1500); });
    t.querySelector('.toast-x').addEventListener('click', () => { clearTimeout(timer); closeToast(t); });
  }

  function toast(message, isError) {
    if (!toastRegion) return;
    const t = document.createElement('div');
    t.className = 'toast' + (isError ? ' error' : '');
    const p = document.createElement('p');
    p.textContent = message;
    const x = document.createElement('button');
    x.type = 'button';
    x.className = 'toast-x';
    x.setAttribute('aria-label', 'Dismiss');
    x.textContent = '×';
    t.append(p, x);
    toastRegion.appendChild(t);
    while (toastRegion.children.length > 3) toastRegion.firstElementChild.remove();
    wireToast(t);
  }

  // ------------------------------------------------------------ helpers
  function post(url, form) {
    return fetch(url, {
      method: 'POST',
      headers: { 'Accept': 'application/json', 'Content-Type': 'application/x-www-form-urlencoded' },
      body: new URLSearchParams(new FormData(form)).toString()
    }).then(res => {
      if (!res.ok) throw new Error('HTTP ' + res.status);
      return res.json();
    });
  }

  // ------------------------------------------------------------ cart total count-up
  const money = new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' });
  const totalEl = $('#cart-total');
  let shownTotal = totalEl ? parseFloat(totalEl.dataset.value) || 0 : 0;
  let countRaf = 0;

  function countUp(to, from) {
    if (!totalEl) return;
    cancelAnimationFrame(countRaf);
    const start = from === undefined ? shownTotal : from;
    totalEl.dataset.value = to.toFixed(2);
    try { sessionStorage.setItem('oop-total', to.toFixed(2)); } catch (e) { /* private mode */ }
    if (reduce || start === to) { shownTotal = to; totalEl.textContent = money.format(to); return; }
    const dur = 700, t0 = performance.now();
    const tick = now => {
      const p = Math.min(1, (now - t0) / dur);
      const e = 1 - Math.pow(1 - p, 3); // ease-out
      shownTotal = start + (to - start) * e;
      totalEl.textContent = money.format(shownTotal);
      if (p < 1) countRaf = requestAnimationFrame(tick);
      else { shownTotal = to; restart(totalEl, 'bump'); }
    };
    countRaf = requestAnimationFrame(tick);
  }

  function setCartCount(n) {
    const badge = $('#cart-count');
    if (!badge) return;
    popNumber(badge, String(n));
    restart(badge, 'bump');
  }

  // ------------------------------------------------------------ 3. text state swap
  function swapText(btn, text) {
    const box = btn.querySelector('.swap');
    const cur = box.querySelector('.swap-cur');
    if (cur && cur.textContent === text) return;
    const next = document.createElement('span');
    next.className = 'swap-cur swap-in';
    next.textContent = text;
    if (cur) {
      cur.className = 'swap-out';
      cur.setAttribute('aria-hidden', 'true');
      setTimeout(() => cur.remove(), reduce ? 0 : 280);
    }
    box.appendChild(next);
  }

  // Add to cart without leaving the page: button text and icon swap, badge pops.
  function addToCart(form) {
    const btn = form.querySelector('.add-btn');
    if (btn.disabled || btn.dataset.busy) return;
    btn.dataset.busy = '1';
    swapText(btn, 'Adding…');
    post(form.action, form).then(r => {
      if (r.ok) {
        swapText(btn, 'Added');
        btn.classList.add('done');
        setCartCount(r.count);
        countUp(r.total);
        toast(r.message, false);
        setTimeout(() => {
          swapText(btn, 'Add to cart');
          btn.classList.remove('done');
          delete btn.dataset.busy;
        }, 1600);
      } else {
        swapText(btn, 'Add to cart');
        delete btn.dataset.busy;
        restart(form.querySelector('input[type=number]'), 'shake'); // 10. error shake
        toast(r.message, true);
      }
    }).catch(() => form.submit());
  }

  // ------------------------------------------------------------ 18. like button
  function toggleLike(form) {
    const btn = form.querySelector('.like');
    const on = btn.getAttribute('aria-pressed') !== 'true';
    btn.setAttribute('aria-pressed', String(on));
    if (on) restart(btn, 'burst'); else btn.classList.remove('burst');
    post(form.action, form)
      .then(r => { if (r.ok) btn.setAttribute('aria-pressed', String(r.liked)); })
      .catch(() => {
        btn.setAttribute('aria-pressed', String(!on));
        toast('Error: your like could not be saved.', true);
      });
  }

  document.addEventListener('submit', e => {
    const f = e.target;
    if (f.classList.contains('add-form')) { e.preventDefault(); addToCart(f); }
    else if (f.classList.contains('like-form')) { e.preventDefault(); toggleLike(f); }
    else if (f.classList.contains('search')) { e.preventDefault(); runSearch(); }
  });

  // ------------------------------------------------------------ 1. 3D tilt
  if (finePointer && !reduce) {
    let current = null;
    const reset = c => { c.classList.remove('tilting'); c.style.transform = ''; };
    document.addEventListener('pointermove', e => {
      const c = e.target.closest ? e.target.closest('.tilt') : null;
      if (current && current !== c) reset(current);
      current = c;
      if (!c) return;
      const r = c.getBoundingClientRect();
      const x = (e.clientX - r.left) / r.width;
      const y = (e.clientY - r.top) / r.height;
      c.classList.add('tilting');
      const base = c.dataset.base || '';
      c.style.transform = base + ' perspective(900px) rotateX(' + ((0.5 - y) * 10).toFixed(2) + 'deg) rotateY('
        + ((x - 0.5) * 14).toFixed(2) + 'deg)';
      c.style.setProperty('--gx', (x * 100).toFixed(1) + '%');
      c.style.setProperty('--gy', (y * 100).toFixed(1) + '%');
    }, { passive: true });
    document.documentElement.addEventListener('pointerleave', () => { if (current) reset(current); current = null; });
  }

  // ------------------------------------------------------------ 12. live search with skeletons
  const grid = $('#grid');
  const searchForm = $('form.search');
  const q = $('#q');
  const sortInput = $('#sort');
  const clearBtn = $('.search-clear');
  let searchSeq = 0;
  let typingTimer;

  function skeletons(n) {
    let html = '<div aria-hidden="true"><div class="sk-stage"><div class="sk-lines"><span class="sk" style="width:60%"></span>'
      + '<span class="sk" style="width:90%;height:48px"></span><span class="sk" style="width:40%"></span></div>'
      + '<span class="sk sk-cover"></span></div><div class="shelf-scroll"><div class="shelf"><div class="spines">';
    for (let i = 0; i < Math.max(4, Math.min(n, 20)); i++) html += '<span class="sk sk-spine"></span>';
    return html + '</div></div></div></div>';
  }

  function revealCards() {
    const spines = $$('.spine', grid);
    spines.forEach((sp, i) => {
      sp.style.animationDelay = i * 35 + 'ms';
      sp.classList.add('enter');
      sp.addEventListener('animationend', () => { sp.classList.remove('enter'); sp.style.animationDelay = ''; }, { once: true });
    });
    const count = $('#result-count');
    if (count) count.textContent = spines.length + (spines.length === 1 ? ' classmate' : ' classmates');
    initWall();
  }

  function runSearch() {
    if (!grid) return;
    const mine = ++searchSeq;
    const params = new URLSearchParams({ q: q.value.trim(), sort: sortInput.value });
    const shown = $$('.spine', grid).length || 20;
    grid.setAttribute('aria-busy', 'true');
    grid.innerHTML = skeletons(shown);
    const started = Date.now();
    fetch('/api/products?' + params.toString())
      .then(r => r.text())
      .then(html => {
        // keep the skeleton up briefly so it doesn't flash
        const wait = Math.max(0, 380 - (Date.now() - started));
        setTimeout(() => {
          if (mine !== searchSeq) return;
          grid.innerHTML = html;
          grid.removeAttribute('aria-busy');
          revealCards();
          updateUrl(params);
        }, reduce ? 0 : wait);
      })
      .catch(() => searchForm.submit());
  }

  function updateClear() {
    const has = q.value.length > 0;
    searchForm.classList.toggle('has-text', has);
    clearBtn.disabled = !has;
  }

  if (q && searchForm) {
    q.addEventListener('input', () => {
      updateClear();
      clearTimeout(typingTimer);
      typingTimer = setTimeout(runSearch, 300);
    });

    // ---------------------------------------------------------- 11. input clear with dissolve
    clearBtn.addEventListener('click', () => {
      const text = q.value;
      if (!text) return;
      const finish = () => { q.value = ''; updateClear(); q.focus(); runSearch(); };
      if (reduce) { finish(); return; }
      const cs = getComputedStyle(q);
      const overlay = document.createElement('span');
      overlay.className = 'dissolve';
      overlay.setAttribute('aria-hidden', 'true');
      overlay.style.fontSize = cs.fontSize;
      overlay.style.fontFamily = cs.fontFamily;
      overlay.style.paddingLeft = (parseFloat(cs.paddingLeft) + parseFloat(cs.borderLeftWidth)) + 'px';
      Array.from(text).forEach((ch, i) => {
        const s = document.createElement('span');
        s.textContent = ch === ' ' ? ' ' : ch;
        s.style.animationDelay = (i * 18) + 'ms';
        s.style.setProperty('--dx', ((Math.random() - 0.5) * 18).toFixed(1) + 'px');
        s.style.setProperty('--dr', ((Math.random() - 0.5) * 40).toFixed(0) + 'deg');
        overlay.appendChild(s);
      });
      q.parentNode.appendChild(overlay);
      q.classList.add('dissolving');
      setTimeout(() => { overlay.remove(); q.classList.remove('dissolving'); finish(); }, 400 + text.length * 18);
    });
  }

  // ------------------------------------------------------------ 16. dropdown morph
  const dd = $('.dd');
  if (dd) {
    const trigger = $('.dd-trigger', dd);
    const options = $$('.dd-opt', dd);
    const setOpen = (open, focusOption) => {
      dd.classList.toggle('open', open);
      trigger.setAttribute('aria-expanded', String(open));
      options.forEach(a => { a.tabIndex = open ? 0 : -1; });
      if (open && focusOption) ($('.dd-opt[aria-current]', dd) || options[0]).focus();
    };
    setOpen(false);
    trigger.addEventListener('click', e => setOpen(!dd.classList.contains('open'), e.detail === 0));
    document.addEventListener('click', e => { if (!dd.contains(e.target)) setOpen(false); });
    dd.addEventListener('keydown', e => {
      if (e.key === 'Escape' && dd.classList.contains('open')) { setOpen(false); trigger.focus(); }
      if ((e.key === 'ArrowDown' || e.key === 'ArrowUp') && dd.classList.contains('open')) {
        e.preventDefault();
        let i = options.indexOf(document.activeElement);
        i = e.key === 'ArrowDown' ? (i + 1) % options.length : (i - 1 + options.length) % options.length;
        options[i].focus();
      }
    });
    options.forEach(a => a.addEventListener('click', e => {
      e.preventDefault();
      sortInput.value = a.dataset.sort;
      options.forEach(o => o.removeAttribute('aria-current'));
      a.setAttribute('aria-current', 'true');
      $('.dd-label', dd).textContent = a.textContent.trim();
      setOpen(false);
      trigger.focus({ preventScroll: true });
      runSort();
    }));
  }

  // ------------------------------------------------------------ 5. gooey plus reveal
  const fab = $('#fab');
  if (fab) {
    const main = $('.fab-main', fab);
    const items = $$('.fi', fab);
    const setOpen = open => {
      fab.classList.toggle('open', open);
      main.setAttribute('aria-expanded', String(open));
      main.setAttribute('aria-label', open ? 'Close quick links' : 'Quick links');
      items.forEach(a => { a.tabIndex = open ? 0 : -1; });
    };
    main.addEventListener('click', () => setOpen(!fab.classList.contains('open')));
    document.addEventListener('click', e => { if (!fab.contains(e.target)) setOpen(false); });
    document.addEventListener('keydown', e => {
      if (e.key === 'Escape' && fab.classList.contains('open')) { setOpen(false); main.focus(); }
    });
  }

  // ------------------------------------------------------------ 4. confetti burst
  function confetti() {
    if (reduce) return;
    const canvas = document.createElement('canvas');
    canvas.className = 'confetti';
    canvas.setAttribute('aria-hidden', 'true');
    document.body.appendChild(canvas);
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    const W = innerWidth, H = innerHeight;
    canvas.width = W * dpr;
    canvas.height = H * dpr;
    const ctx = canvas.getContext('2d');
    ctx.scale(dpr, dpr);

    const anchor = $('.check-anim');
    const box = anchor ? anchor.getBoundingClientRect() : { left: W / 2, top: H / 3, width: 0, height: 0 };
    const ox = box.left + box.width / 2, oy = box.top + box.height / 2;
    const colors = ['#f3c1cc', '#3d6293', '#1f3352', '#c9476e', '#9db4d6'];
    const parts = [];
    for (let i = 0; i < 150; i++) {
      const a = -Math.PI / 2 + (Math.random() - 0.5) * Math.PI * 1.3;
      const speed = 5 + Math.random() * 10;
      parts.push({
        x: ox, y: oy, vx: Math.cos(a) * speed, vy: Math.sin(a) * speed,
        w: 6 + Math.random() * 6, h: 8 + Math.random() * 8,
        r: Math.random() * 6, vr: (Math.random() - 0.5) * 0.35, c: colors[i % colors.length]
      });
    }
    const life = 2400;
    let start = null;
    function frame(t) {
      if (start === null) start = t;
      const elapsed = t - start;
      ctx.clearRect(0, 0, W, H);
      const alpha = Math.max(0, 1 - Math.max(0, elapsed - life * 0.6) / (life * 0.4));
      for (const p of parts) {
        p.vy += 0.28; p.vx *= 0.985; p.vy *= 0.985;
        p.x += p.vx; p.y += p.vy; p.r += p.vr;
        ctx.save();
        ctx.translate(p.x, p.y);
        ctx.rotate(p.r);
        ctx.globalAlpha = alpha;
        ctx.fillStyle = p.c;
        ctx.fillRect(-p.w / 2, -p.h / 2, p.w, p.h * Math.cos(p.r * 2));
        ctx.restore();
      }
      if (elapsed < life) requestAnimationFrame(frame); else canvas.remove();
    }
    requestAnimationFrame(frame);
  }


  // ------------------------------------------------------------ grade field (hero background)
  const GRADES = ['A+', 'A', 'A-', 'B+', 'B', 'B-', 'C+', 'C', 'C-', 'D+', 'D', 'D-', 'F'];
  function gradeColor(g) {
    if (g[0] === 'A') return '#fffcfb';
    if (g[0] === 'B') return '#f3c1cc';
    if (g[0] === 'C') return '#9db4d6';
    return '#ef8aa3'; // D and F
  }

  // Fixed behind every page. Grades are blurred except under a lens that follows the pointer
  // (or drifts on its own); grades entering the lens scramble through ASCII first.
  function gradeField(canvas) {
    if (!canvas || !canvas.getContext) return;
    const ctx = canvas.getContext('2d');
    const base = document.createElement('canvas');
    const R = 170, INNER = R * 0.35;
    const FONT = '700 15px ui-monospace, "SF Mono", Menlo, Consolas, monospace';
    let W = 0, H = 0, dpr = 1, cells = [];
    const pos = { x: 0, y: 0 }, target = { x: 0, y: 0 };
    let last = null, raf = 0, prevT = 0;

    function build() {
      W = innerWidth; H = innerHeight;
      dpr = Math.min(window.devicePixelRatio || 1, 2);
      canvas.width = W * dpr; canvas.height = H * dpr;
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
      cells = [];
      const sx = 48, sy = 36;
      for (let r = 0, y = 22; y < H + sy; r++, y += sy) {
        for (let x = (r % 2) * (sx / 2) + 8; x < W + sx; x += sx) {
          const g = GRADES[(Math.random() * GRADES.length) | 0];
          cells.push({ x, y, g, col: gradeColor(g) });
        }
      }
      // blurred layer, drawn once: render small, then scale up (a cheap blur)
      const k = 0.22;
      const small = document.createElement('canvas');
      small.width = Math.ceil(W * k); small.height = Math.ceil(H * k);
      const sctx = small.getContext('2d');
      sctx.scale(k, k);
      sctx.font = FONT; sctx.textBaseline = 'middle'; sctx.globalAlpha = .55;
      for (const c of cells) { sctx.fillStyle = c.col; sctx.fillText(c.g, c.x, c.y); }
      base.width = W * dpr; base.height = H * dpr;
      const bctx = base.getContext('2d');
      bctx.imageSmoothingEnabled = true; bctx.imageSmoothingQuality = 'high';
      bctx.drawImage(small, 0, 0, W * dpr, H * dpr);
      if (!pos.x) { pos.x = target.x = W * 0.7; pos.y = target.y = H * 0.32; }
      ctx.clearRect(0, 0, W, H);
      ctx.drawImage(base, 0, 0, W, H);
      last = null;
      paint();
    }

    // Repaint only the rectangle the lens covered last frame plus where it is now.
    function paint() {
      const box = { x0: pos.x - R - 24, y0: pos.y - R - 24, x1: pos.x + R + 24, y1: pos.y + R + 24 };
      const r = last ? { x0: Math.min(box.x0, last.x0), y0: Math.min(box.y0, last.y0), x1: Math.max(box.x1, last.x1), y1: Math.max(box.y1, last.y1) } : box;
      const x0 = Math.max(0, Math.floor(r.x0)), y0 = Math.max(0, Math.floor(r.y0));
      const x1 = Math.min(W, Math.ceil(r.x1)), y1 = Math.min(H, Math.ceil(r.y1));
      last = box;
      if (x1 <= x0 || y1 <= y0) return;
      const w = x1 - x0, h = y1 - y0;
      ctx.save();
      ctx.beginPath(); ctx.rect(x0, y0, w, h); ctx.clip();
      ctx.clearRect(x0, y0, w, h);
      ctx.drawImage(base, x0 * dpr, y0 * dpr, w * dpr, h * dpr, x0, y0, w, h);
      // fade the blur out under the lens
      const hole = ctx.createRadialGradient(pos.x, pos.y, INNER, pos.x, pos.y, R);
      hole.addColorStop(0, 'rgba(0,0,0,1)'); hole.addColorStop(1, 'rgba(0,0,0,0)');
      ctx.globalCompositeOperation = 'destination-out';
      ctx.fillStyle = hole; ctx.fillRect(pos.x - R, pos.y - R, R * 2, R * 2);
      ctx.globalCompositeOperation = 'source-over';
      // and fade the sharp grades in
      ctx.font = FONT; ctx.textBaseline = 'middle';
      for (const c of cells) {
        const d = Math.hypot(c.x + 9 - pos.x, c.y - pos.y);
        if (d >= R) continue;
        const a = d <= INNER ? 1 : 1 - (d - INNER) / (R - INNER);
        ctx.globalAlpha = a * a * (3 - 2 * a);
        ctx.fillStyle = c.col;
        ctx.fillText(c.g, c.x, c.y);
      }
      ctx.restore();
    }

    function loop(now) {
      const dt = Math.min(64, now - (prevT || now));
      prevT = now;
      const k = 1 - Math.pow(1 - 0.2, dt / 16.67); // same speed at any frame rate
      pos.x += (target.x - pos.x) * k;
      pos.y += (target.y - pos.y) * k;
      paint();
      if (Math.abs(target.x - pos.x) > 0.3 || Math.abs(target.y - pos.y) > 0.3) raf = requestAnimationFrame(loop);
      else { pos.x = target.x; pos.y = target.y; paint(); raf = 0; prevT = 0; }
    }

    build();
    if (reduce) return;
    addEventListener('pointermove', e => {
      target.x = e.clientX; target.y = e.clientY;
      if (!raf) raf = requestAnimationFrame(loop);
    }, { passive: true });
    let rt;
    addEventListener('resize', () => { clearTimeout(rt); rt = setTimeout(build, 150); });
  }

  // ------------------------------------------------------------ record wall
  // Clicking a spine plays it: the tonearm lifts, the spinning vinyl slows down and slides
  // back into its sleeve, the record swaps, then the new vinyl slides out, spins up and the
  // tonearm drops. Everything is transform/opacity on the compositor, and each step starts
  // from wherever the last one was, so clicking quickly never jumps.
  const EASE = 'cubic-bezier(.65,0,.35,1)', EASE_OUT = 'cubic-bezier(.2,.8,.2,1)';
  const ARM_REST = 'rotate(-32deg)', ARM_PLAY = 'rotate(0deg)';
  const VINYL_IN = 'translateX(0px)', VINYL_OUT = 'translateX(150px)';
  let current = null, playToken = 0, spinAnim = null, spinRate = 0, rampRaf = 0, armTimer = 0;
  let loaded = false, paused = false;

  const wait = ms => new Promise(r => setTimeout(r, ms));

  // Animate el's transform (and opacity) from its current on-screen value to the target.
  function move(el, to, dur, easing) {
    const cs = getComputedStyle(el);
    const from = { transform: cs.transform === 'none' ? 'none' : cs.transform, opacity: cs.opacity };
    el.getAnimations().forEach(a => { if (a !== spinAnim) a.cancel(); });
    if (reduce) dur = 0;
    const a = el.animate([from, to], { duration: dur, easing: easing || EASE, fill: 'forwards' });
    return a.finished.catch(() => {});
  }

  function rampSpin(target, dur) {
    if (!spinAnim) return;
    cancelAnimationFrame(rampRaf);
    if (reduce) { spinAnim.playbackRate = 0; return; }
    const from = spinRate, t0 = performance.now();
    const tick = now => {
      const p = Math.min(1, (now - t0) / dur);
      const e = p < .5 ? 2 * p * p : 1 - Math.pow(-2 * p + 2, 2) / 2;
      spinRate = from + (target - from) * e;
      spinAnim.playbackRate = spinRate;
      if (p < 1) rampRaf = requestAnimationFrame(tick);
    };
    rampRaf = requestAnimationFrame(tick);
  }

  function parts(wall) {
    const deck = $('.deck', wall);
    return { deck, record: $('.deck-record', deck), vinyl: $('.deck-vinyl', deck), arm: $('.arm', deck),
             info: $('#stage-info', wall), sleeve: $('.deck-sleeve', deck) };
  }

  // ---- 3D records (vinyl3d.js). The 2D record stays underneath as the fallback.
  const V3 = () => (window.Vinyl3D && window.Vinyl3D.ready ? window.Vinyl3D : null);
  function use3d(wall) {
    const v = V3();
    if (!v || !wall) return null;
    if (!wall.classList.contains('is-3d')) { wall.classList.add('is-3d'); v.attach($('.deck-wrap', wall)); }
    return v;
  }
  function spineData(spine) {
    const art = $('.rec-art', spine);
    const css = getComputedStyle(spine);
    const pat = Array.from(art.classList).find(c => c.startsWith('art-'));
    const disc = Array.from(spine.classList).find(c => c.startsWith('disc-'));
    return {
      c1: css.getPropertyValue('--c1').trim(), c2: css.getPropertyValue('--c2').trim(), fg: css.getPropertyValue('--fg').trim(),
      art: pat ? +pat.slice(4) : 0, init: $('.rec-init', art).textContent, no: $('.spine-no', spine).textContent,
      name: spine.dataset.tip.split(' \u00B7 ')[0], disc: disc ? disc.slice(5) : 'black'
    };
  }
  window.addEventListener('vinyl3d-ready', () => {
    const wall = grid && $('.wall', grid);
    const v = use3d(wall);
    if (v && current) { v.reset(); v.play(spineData(current), {}); }
  });

  function initWall() {
    current = null; loaded = false; paused = false; spinAnim = null; spinRate = 0;
    const wall = grid && $('.wall', grid);
    if (!wall) return;
    wall.classList.remove('paused-ui');
    const vs = $('.deck-vinyl .v-spin', wall);
    spinAnim = vs.animate([{ transform: 'rotate(0deg)' }, { transform: 'rotate(360deg)' }], { duration: 1800, iterations: Infinity });
    spinAnim.playbackRate = 0;
    if (V3()) { wall.classList.remove('is-3d'); V3().reset(); }
    const first = $('.spine', wall);
    if (first) select(first);
  }

  function fill(wall, spine) {
    const P = parts(wall);
    const art = $('.rec-art', spine);
    const pattern = Array.from(art.classList).find(c => c.startsWith('art-'));
    ['--c1', '--c2', '--fg'].forEach(v => P.deck.style.setProperty(v, spine.style.getPropertyValue(v)));
    P.sleeve.classList.remove('art-0', 'art-1', 'art-2', 'art-3');
    P.sleeve.classList.add(pattern);
    P.sleeve.innerHTML = art.innerHTML;
    $('.v-init', P.vinyl).textContent = $('.rec-init', art).textContent;
    const disc = $('.vinyl', P.vinyl);
    disc.classList.remove('disc-black', 'disc-blush', 'disc-denim', 'disc-marble');
    const dc = Array.from(spine.classList).find(c => c.startsWith('disc-'));
    if (dc) disc.classList.add(dc);
    const thumb = $('.pl-thumb', wall);
    thumb.className = 'pl-thumb ' + pattern;
    thumb.setAttribute('style', spine.getAttribute('style'));
    thumb.innerHTML = art.innerHTML;
    // the info panel: give the old detail back to its spine, show the new one
    const old = $('.rec-detail', P.info);
    if (old) {
      old.getAnimations().forEach(a => a.cancel());
      const owner = $('.spine[data-id="' + old.dataset.owner + '"]', wall);
      if (owner) owner.appendChild(old); else old.remove();
    }
    const detail = $('.rec-detail', spine);
    if (detail) {
      detail.dataset.owner = spine.dataset.id;
      P.info.appendChild(detail);
      $('.pl-name', wall).textContent = $('.rd-name', detail).textContent;
      $('.v-name', P.vinyl).textContent = $('.rd-name', detail).textContent;
      $('.pl-sub', wall).textContent = $('.eyebrow', detail).textContent.split('·').pop().trim();
      if (!reduce) detail.animate([{ opacity: 0, transform: 'translateY(12px)' }, { opacity: 1, transform: 'none' }],
        { duration: 420, easing: EASE_OUT });
    }
  }

  function dropArm(P, token, delay) {
    clearTimeout(armTimer);
    armTimer = setTimeout(() => { if (token === playToken && !paused) move(P.arm, { transform: ARM_PLAY }, 650, EASE_OUT); }, reduce ? 0 : delay);
  }

  async function select(spine) {
    const wall = spine.closest('.wall');
    if (!wall || spine === current) return;
    const P = parts(wall);
    const token = ++playToken;
    current = spine;
    paused = false;
    wall.classList.remove('paused-ui');
    $('.pl-pause', wall).setAttribute('aria-label', 'Pause');
    $$('.spine', wall).forEach(sp => {
      const on = sp === spine;
      sp.classList.toggle('current', on);
      $('.spine-btn', sp).setAttribute('aria-pressed', String(on));
    });

    const v = use3d(wall);
    if (v) {
      const oldInfo = $('.rec-detail', P.info);
      if (oldInfo && loaded && !reduce) oldInfo.animate([{ opacity: 1 }, { opacity: 0 }], { duration: 250, fill: 'forwards' });
      const ok = await v.play(spineData(spine), { onSwap: () => { if (token === playToken) fill(wall, spine); } });
      if (ok && token === playToken) loaded = true;
      return;
    }
    if (loaded) {
      // 1. lift the arm, slow the record down, slide it back into the sleeve
      clearTimeout(armTimer);
      const oldInfo = $('.rec-detail', P.info);
      if (oldInfo && !reduce) oldInfo.animate([{ opacity: 1 }, { opacity: 0 }], { duration: 250, fill: 'forwards' });
      rampSpin(0, 450);
      await Promise.all([move(P.arm, { transform: ARM_REST }, 380), move(P.vinyl, { transform: VINYL_IN }, 480)]);
      if (token !== playToken) return;
      // 2. the record leaves
      await move(P.record, { transform: 'translateY(26px) scale(.97)', opacity: 0 }, 240, 'cubic-bezier(.4,0,1,1)');
      if (token !== playToken) return;
    }
    // 3. the new record arrives: it drops in from above and fades in
    fill(wall, spine);
    if (!reduce) {
      P.record.getAnimations().forEach(a => a.cancel());
      const arrive = P.record.animate([
        { transform: 'translateY(-34px) scale(.96)', opacity: 0 },
        { transform: 'translateY(4px) scale(1.005)', opacity: 1, offset: .7 },
        { transform: 'none', opacity: 1 }], { duration: loaded ? 520 : 650, easing: EASE_OUT });
      await arrive.finished.catch(() => {});
      if (token !== playToken) return;
    }
    loaded = true;
    // 4. play: vinyl slides out and spins up, then the arm drops on
    move(P.vinyl, { transform: VINYL_OUT }, 750, EASE_OUT);
    rampSpin(1, 900);
    dropArm(P, token, 420);
  }

  function togglePause(wall) {
    const P = parts(wall);
    paused = !paused;
    wall.classList.toggle('paused-ui', paused);
    $('.pl-pause', wall).setAttribute('aria-label', paused ? 'Play' : 'Pause');
    if (use3d(wall)) { V3().pause(paused); return; }
    if (paused) { clearTimeout(armTimer); rampSpin(0, 600); move(P.arm, { transform: ARM_REST }, 450); }
    else { rampSpin(1, 700); dropArm(P, playToken, 150); }
  }

  function step(dir) {
    if (!current) return;
    const all = $$('.spine', grid);
    const next = all[(all.indexOf(current) + dir + all.length) % all.length];
    select(next);
    next.scrollIntoView({ block: 'nearest', inline: 'nearest', behavior: reduce ? 'auto' : 'smooth' });
  }

  document.addEventListener('click', e => {
    if (!e.target.closest) return;
    const btn = e.target.closest('.spine-btn');
    if (btn) { select(btn.closest('.spine')); return; }
    const wall = e.target.closest('.wall');
    if (!wall) return;
    if (e.target.closest('.pl-prev')) step(-1);
    else if (e.target.closest('.pl-next')) step(1);
    else if (e.target.closest('.pl-pause')) togglePause(wall);
  });

  // ------------------------------------------------------------ sort: records glide to their new places
  function updateUrl(params) {
    const qs = params.toString().replace(/(^|&)q=(&|$)/, '$1').replace(/(^|&)sort=featured(&|$)/, '$1').replace(/&$/, '');
    history.replaceState(null, '', qs ? '/?' + qs : '/');
  }

  function runSort() {
    const wall = grid && $('.wall', grid);
    if (!wall || !Element.prototype.animate) { runSearch(); return; }
    const mine = ++searchSeq;
    const params = new URLSearchParams({ q: q.value.trim(), sort: sortInput.value });
    fetch('/api/products?' + params.toString()).then(r => r.text()).then(html => {
      if (mine !== searchSeq) return;
      const tpl = document.createElement('template');
      tpl.innerHTML = html;
      const fresh = $('.shelf-scroll', tpl.content);
      const old = $('.shelf-scroll', wall);
      if (!fresh || !old) { grid.innerHTML = html; revealCards(); return; }
      // FIRST: where every record is now
      const before = new Map();
      $$('.spine', old).forEach(sp => before.set(sp.dataset.id, sp.getBoundingClientRect()));
      const scroll = old.scrollLeft;
      // the playing record keeps its info panel on the stage
      const curId = current && current.dataset.id;
      if (curId) { const dup = $('.spine[data-id="' + curId + '"] .rec-detail', fresh); if (dup) dup.remove(); }
      old.replaceWith(fresh);
      fresh.scrollLeft = scroll;
      if (curId) {
        current = $('.spine[data-id="' + curId + '"]', fresh);
        if (current) { current.classList.add('current'); $('.spine-btn', current).setAttribute('aria-pressed', 'true'); }
      }
      updateUrl(params);
      // bring the shelf into view so the records can be seen moving
      const r = fresh.getBoundingClientRect();
      if (r.top < 0 || r.bottom > innerHeight) fresh.scrollIntoView({ block: 'center', behavior: reduce ? 'auto' : 'smooth' });
      if (reduce) return;
      // LAST + INVERT + PLAY: each record lifts off the shelf and glides to its new slot
      $$('.spine', fresh).forEach((sp, i) => {
        const a = before.get(sp.dataset.id);
        if (!a) { sp.animate([{ opacity: 0 }, { opacity: 1 }], { duration: 300 }); return; }
        const b = sp.getBoundingClientRect();
        const dx = a.left - b.left, dy = a.top - b.top;
        if (Math.abs(dx) < 1 && Math.abs(dy) < 1) return;
        const opts = { duration: 800 + Math.min(300, Math.abs(dx) / 4), delay: i * 12, fill: 'backwards', composite: 'add' };
        sp.animate([{ transform: 'translate(' + dx + 'px,' + dy + 'px)' }, { transform: 'translate(0,0)' }], Object.assign({ easing: EASE }, opts));
        sp.animate([{ transform: 'translateY(0)' }, { transform: 'translateY(-34px)' }, { transform: 'translateY(0)' }], Object.assign({ easing: 'ease-in-out' }, opts));
      });
    }).catch(() => searchForm.submit());
  }

  // ------------------------------------------------------------ intro: shape morph
  function intro() {
    let seen = false;
    try { seen = sessionStorage.getItem('oop-intro') === '1'; sessionStorage.setItem('oop-intro', '1'); } catch (e) { seen = true; }
    if (seen || reduce || !$('.hero')) return;

    const N = 120, C = 100;
    function polygon(vs) {
      const segs = vs.map((v, i) => [v, vs[(i + 1) % vs.length]]);
      const lens = segs.map(([a, b]) => Math.hypot(b[0] - a[0], b[1] - a[1]));
      const total = lens.reduce((x, y) => x + y, 0);
      const pts = [];
      for (let i = 0; i < N; i++) {
        let d = (i / N) * total, k = 0;
        while (d > lens[k]) { d -= lens[k]; k++; }
        const [a, b] = segs[k], f = d / lens[k];
        pts.push([a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f]);
      }
      return pts;
    }
    const square = polygon([[C, 38], [162, 38], [162, 162], [38, 162], [38, 38]]);
    const triangle = polygon([[C, 30], [170, 156], [30, 156]]);
    const starV = [];
    for (let i = 0; i < 10; i++) {
      const a = -Math.PI / 2 + i * Math.PI / 5, r = i % 2 ? 30 : 74;
      starV.push([C + r * Math.cos(a), C + r * Math.sin(a)]);
    }
    const star = polygon(starV);
    const circle = [];
    for (let i = 0; i < N; i++) {
      const a = -Math.PI / 2 + (i / N) * Math.PI * 2;
      circle.push([C + 66 * Math.cos(a), C + 66 * Math.sin(a)]);
    }
    const toPath = pts => 'M' + pts.map(p => p[0].toFixed(1) + ',' + p[1].toFixed(1)).join('L') + 'Z';

    const ov = document.createElement('div');
    ov.className = 'intro';
    ov.setAttribute('aria-hidden', 'true');
    let grooves = '';
    for (let r = 62; r > 26; r -= 5) grooves += '<circle cx="100" cy="100" r="' + r + '" fill="none" stroke="#2a3a55" stroke-width="1"/>';
    ov.innerHTML = '<div class="intro-inner"><svg viewBox="0 0 200 200"><g class="spin-g"><path d="' + toPath(square) + '"/>'
      + '<g class="grooves">' + grooves + '<path d="M100 40 A60 60 0 0 1 152 70" fill="none" stroke="rgba(255,255,255,.18)" stroke-width="6" stroke-linecap="round"/></g>'
      + '<circle class="ilabel" cx="100" cy="100" r="22" fill="#f3c1cc"/><circle class="ilabel" cx="100" cy="100" r="3" fill="#141d2c"/></g></svg>'
      + '<p class="intro-word">OOP SHOP</p></div><p class="intro-skip">Click to skip</p>';
    document.body.appendChild(ov);
    const path = $('path', ov);
    const ease = t => t < .5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2;
    const steps = [square, triangle, star, circle];
    const HOLD = 230, MORPH = 420;
    let finished = false, start = null;

    function finish() {
      if (finished) return;
      finished = true;
      ov.classList.add('done');
      setTimeout(() => ov.remove(), 650);
    }
    ov.addEventListener('click', finish);
    addEventListener('keydown', finish, { once: true });

    function frame(t) {
      if (finished) return;
      if (start === null) start = t;
      const el = t - start;
      const per = HOLD + MORPH;
      const idx = Math.floor(el / per);
      if (idx < steps.length - 1) {
        const local = el - idx * per;
        const f = local < HOLD ? 0 : ease((local - HOLD) / MORPH);
        const a = steps[idx], b = steps[idx + 1];
        path.setAttribute('d', toPath(a.map((p, i) => [p[0] + (b[i][0] - p[0]) * f, p[1] + (b[i][1] - p[1]) * f])));
        requestAnimationFrame(frame);
      } else {
        path.setAttribute('d', toPath(circle));
        ov.classList.add('vinyl');                       // the circle becomes a record
        setTimeout(() => ov.classList.add('zoom'), 650); // and opens up to the shop
        setTimeout(finish, 1150);
      }
    }
    requestAnimationFrame(frame);
  }

  // ------------------------------------------------------------ start
  intro();
  $$('.reveal-text').forEach(revealText);
  const introOn = !!$('.intro');
  $$('.hero-title .hl').forEach((el, i) => revealText(el, (introOn ? 2300 : 100) + i * 240));
  if (totalEl) {
    let prev = null;
    try { prev = sessionStorage.getItem('oop-total'); } catch (e) { /* private mode */ }
    const now = parseFloat(totalEl.dataset.value) || 0;
    const from = prev === null ? 0 : parseFloat(prev);
    totalEl.textContent = money.format(from);
    shownTotal = from;
    setTimeout(() => countUp(now, from), introOn ? 2300 : 250);
  }
  gradeField($('.grade-field'));
  $$('[data-pop]').forEach(el => popNumber(el));
  $$('.toast').forEach(wireToast);
  if (grid) revealCards();
  if ($('[data-confetti]')) setTimeout(confetti, 550);

  // a message in the address bar should not show again on refresh
  const url = new URL(location.href);
  if (url.searchParams.has('msg') || url.searchParams.has('new')) {
    url.searchParams.delete('msg');
    url.searchParams.delete('new');
    history.replaceState(null, '', url.pathname + url.search + url.hash);
  }
})();
