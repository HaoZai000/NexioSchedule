/* ==========================================================================
   Nexio 课程表 · 官网脚本
   无依赖。主题切换 / 滚动状态 / 进场 / 数字滚动 / 画廊 / GitHub 数据 / 赞赏名单
   ========================================================================== */
(function () {
  'use strict';

  var root = document.documentElement;
  function $(s, c) { return (c || document).querySelector(s); }
  function $$(s, c) { return Array.prototype.slice.call((c || document).querySelectorAll(s)); }
  var reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  function raf(fn) {
    var t = null;
    return function () {
      if (t) return;
      t = requestAnimationFrame(function () { t = null; fn(); });
    };
  }
  function fmt(n) {
    if (n >= 10000) return (n / 1000).toFixed(1).replace(/\.0$/, '') + 'k';
    return n.toLocaleString('en-US');
  }

  /* ==================== 主题 ==================== */
  var toggle = $('#theme-toggle');
  var meta = $('meta[name="theme-color"]');

  function paint(t) {
    root.setAttribute('data-theme', t);
    try { localStorage.setItem('theme', t); } catch (e) {}
    if (meta) meta.setAttribute('content', t === 'dark' ? '#0a0d14' : '#eef2f9');
    if (toggle) {
      toggle.setAttribute('aria-label', t === 'dark' ? '切换为浅色主题' : '切换为深色主题');
      toggle.setAttribute('aria-pressed', String(t === 'dark'));
    }
  }

  function setTheme(next, x, y) {
    if (reduce || !document.startViewTransition) { paint(next); return; }
    var r = Math.hypot(Math.max(x, window.innerWidth - x), Math.max(y, window.innerHeight - y));
    try {
      var vt = document.startViewTransition(function () { paint(next); });
      vt.ready.then(function () {
        root.animate(
          { clipPath: ['circle(0px at ' + x + 'px ' + y + 'px)', 'circle(' + r + 'px at ' + x + 'px ' + y + 'px)'] },
          { duration: 520, easing: 'cubic-bezier(.2,.7,.2,1)', pseudoElement: '::view-transition-new(root)' }
        );
      }).catch(function () {});
    } catch (e) { paint(next); }
  }

  if (toggle) {
    paint(root.getAttribute('data-theme') === 'dark' ? 'dark' : 'light');
    toggle.addEventListener('click', function (e) {
      var r = toggle.getBoundingClientRect();
      setTheme(root.getAttribute('data-theme') === 'dark' ? 'light' : 'dark', r.left + r.width / 2, r.top + r.height / 2);
      e.currentTarget.blur();
    });
  }

  /* ==================== 导航与滚动状态 ==================== */
  var navbar = $('#navbar');
  var backTop = $('#back-to-top');
  var sections = $$('main section[id]');
  var navLinks = $$('[data-nav]');
  var dockLinks = $$('[data-dock]');
  var progress = $('.progress');
  var scrollTimeline = !reduce && window.CSS && CSS.supports && CSS.supports('animation-timeline', 'scroll()');

  var onScroll = raf(function () {
    var y = window.scrollY;
    if (navbar) navbar.classList.toggle('is-scrolled', y > 24);
    if (backTop) backTop.classList.toggle('is-show', y > 620);
    if (progress && !scrollTimeline) {
      var max = document.documentElement.scrollHeight - window.innerHeight;
      progress.style.transform = 'scaleX(' + (max > 0 ? Math.min(1, y / max) : 0).toFixed(4) + ')';
    }
    var mid = window.innerHeight * 0.38;
    var active = '';
    sections.forEach(function (s) {
      var r = s.getBoundingClientRect();
      if (r.top <= mid && r.bottom > mid) active = s.id;
    });
    navLinks.forEach(function (a) { a.classList.toggle('is-active', a.getAttribute('data-nav') === active); });
    dockLinks.forEach(function (a) { a.classList.toggle('is-active', a.getAttribute('data-dock') === active); });
  });

  window.addEventListener('scroll', onScroll, { passive: true });
  window.addEventListener('resize', onScroll, { passive: true });
  onScroll();

  if (backTop) {
    backTop.addEventListener('click', function () {
      window.scrollTo({ top: 0, behavior: reduce ? 'auto' : 'smooth' });
    });
  }

  /* ==================== 进场 ==================== */
  var revealEls = $$('.sec-head,.feat,.dl-card,.dl-links li,.sup-card,.sup-list,.ask');
  function showAll() { revealEls.forEach(function (el) { el.classList.add('is-in'); }); }

  if (reduce || !('IntersectionObserver' in window)) {
    showAll();
  } else {
    var io = new IntersectionObserver(function (entries) {
      entries.forEach(function (e) {
        if (!e.isIntersecting) return;
        e.target.classList.add('is-in');
        io.unobserve(e.target);
        e.target.addEventListener('transitionend', function () {
          e.target.classList.remove('rv', 'is-in');
          e.target.style.transitionDelay = '';
        }, { once: true });
      });
    }, { rootMargin: '0px 0px -6% 0px', threshold: 0.1 });

    revealEls.forEach(function (el, i) {
      el.classList.add('rv');
      el.style.transitionDelay = ((i % 4) * 55) + 'ms';
      io.observe(el);
    });
  }

  /* ==================== 数字滚动 ==================== */
  function countTo(el, to, suffix) {
    if (!el) return;
    suffix = suffix || '';
    if (reduce || to <= 0) { el.textContent = fmt(to) + suffix; return; }
    var start = performance.now();
    var dur = 900;
    (function step(now) {
      var p = Math.min(1, (now - start) / dur);
      var e = 1 - Math.pow(1 - p, 3);
      el.textContent = fmt(Math.round(to * e)) + suffix;
      if (p < 1) requestAnimationFrame(step);
    })(start);
  }

  var stats = $('.stats');
  var starsEl = $('#stars-count');
  var dlEl = $('#downloads-count');
  var statsSeen = false;

  function runStats() {
    if (statsSeen) return;
    statsSeen = true;
    var cells = $$('.stats dd');
    cells.forEach(function (dd) {
      var m = dd.textContent.trim().match(/^([\d,]+)(.*)$/);
      if (m) countTo(dd, parseInt(m[1].replace(/,/g, ''), 10), m[2]);
    });
  }

  if (stats && 'IntersectionObserver' in window && !reduce) {
    var sio = new IntersectionObserver(function (entries) {
      if (entries[0].isIntersecting) { runStats(); sio.disconnect(); }
    }, { threshold: 0.3 });
    sio.observe(stats);
  }

  /* ==================== GitHub 数据 ==================== */
  (function () {
    var verEls = [$('#app-version'), $('#app-version-2')];
    var sizeEl = $('#apk-size');
    if (!starsEl && !dlEl) return;

    var KEY = 'gh_stats_v2';
    var TTL = 30 * 60 * 1000;

    function render(d, animate) {
      if (animate && statsSeen) {
        countTo(starsEl, d.stars);
        countTo(dlEl, d.downloads);
      } else {
        if (starsEl) starsEl.textContent = fmt(d.stars);
        if (dlEl) dlEl.textContent = fmt(d.downloads);
      }
      if (d.tag) verEls.forEach(function (el) { if (el) el.textContent = d.tag; });
      if (sizeEl) {
        if (d.size) {
          sizeEl.textContent = (d.size / 1048576).toFixed(1) + ' MB';
        } else {
          var sep = sizeEl.previousElementSibling;
          if (sep && sep.tagName === 'I') sep.remove();
          sizeEl.remove();
        }
      }
    }

    function fail() {
      // 限流或断网：优先用上次缓存，否则保留 HTML 里的快照，不留「—」
      try {
        var stale = JSON.parse(localStorage.getItem(KEY));
        if (stale && stale.stars) { render(stale, false); return; }
      } catch (e) {}
    }

    try {
      var cached = JSON.parse(sessionStorage.getItem(KEY) || localStorage.getItem(KEY) || 'null');
      if (cached && Date.now() - cached.ts < TTL) { render(cached, false); return; }
    } catch (e) {}

    var ctrl = window.AbortController ? new AbortController() : null;
    var timer = ctrl ? setTimeout(function () { ctrl.abort(); }, 6000) : null;

    fetch('https://api.github.com/repos/HaoZai000/NexioSchedule', ctrl ? { signal: ctrl.signal } : {})
      .then(function (r) { if (!r.ok) throw new Error(r.status); return r.json(); })
      .then(function (repo) {
        return fetch('https://api.github.com/repos/HaoZai000/NexioSchedule/releases', ctrl ? { signal: ctrl.signal } : {})
          .then(function (r) { return r.ok ? r.json() : []; })
          .then(function (rel) {
            var dl = 0;
            if (Array.isArray(rel)) rel.forEach(function (x) { (x.assets || []).forEach(function (a) { dl += a.download_count || 0; }); });
            var tag = Array.isArray(rel) && rel[0] && rel[0].tag_name ? rel[0].tag_name : '';
            var size = 0;
            if (Array.isArray(rel) && rel[0]) {
              (rel[0].assets || []).forEach(function (a) {
                if (/\.apk$/i.test(a.name || '') && (a.size || 0) > size) size = a.size;
              });
            }
            var data = { stars: repo.stargazers_count || 0, downloads: dl, tag: tag, size: size, ts: Date.now() };
            render(data, true);
            try {
              sessionStorage.setItem(KEY, JSON.stringify(data));
              localStorage.setItem(KEY, JSON.stringify(data));
            } catch (e) {}
          });
      })
      .catch(fail)
      .finally(function () { if (timer) clearTimeout(timer); });
  })();

  /* ==================== 界面画廊 ==================== */
  (function () {
    var rail = $('#rail');
    var track = $('#rail-track');
    var idxEl = $('#rail-index');
    var prev = $('#rail-prev');
    var next = $('#rail-next');
    if (!rail || !track) return;
    var shots = $$('.shot', track);
    var total = shots.length;
    var pin = false;
    var maxShift = 0;
    var current = 0;

    function setIndex(i) {
      current = Math.max(0, Math.min(total - 1, i));
      if (idxEl) idxEl.textContent = String(current + 1);
      if (prev) prev.disabled = current === 0;
      if (next) next.disabled = current === total - 1;
    }

    function measure() {
      maxShift = pin
        ? Math.max(0, track.scrollWidth - window.innerWidth)
        : Math.max(0, track.scrollWidth - track.clientWidth);
    }

    function update() {
      if (!pin) {
        var mid = window.innerWidth / 2;
        var best = 0;
        var bestD = Infinity;
        shots.forEach(function (s, i) {
          var r = s.getBoundingClientRect();
          var d = Math.abs(r.left + r.width / 2 - mid);
          if (d < bestD) { bestD = d; best = i; }
        });
        setIndex(best);
        return;
      }
      var r = rail.getBoundingClientRect();
      var range = rail.offsetHeight - window.innerHeight;
      var p = range > 0 ? Math.min(1, Math.max(0, -r.top / range)) : 0;
      track.style.transform = 'translate3d(' + (-p * maxShift).toFixed(1) + 'px,0,0)';
      setIndex(Math.round(p * (total - 1)));
    }

    function setup() {
      var want = !reduce && window.innerWidth > 720;
      if (want) {
        track.style.transform = '';
        if (track.scrollWidth - window.innerWidth < 40) want = false;
      }
      if (want !== pin) {
        pin = want;
        rail.classList.toggle('is-pinned', pin);
        if (!pin) { track.style.transform = ''; track.scrollLeft = 0; }
      }
      measure();
      update();
    }

    function go(i) {
      i = Math.max(0, Math.min(total - 1, i));
      if (pin) {
        var range = rail.offsetHeight - window.innerHeight;
        var railTop = rail.getBoundingClientRect().top + window.scrollY;
        var top = railTop + (total > 1 ? (i / (total - 1)) * range : 0);
        window.scrollTo({ top: top, behavior: reduce ? 'auto' : 'smooth' });
      } else {
        var pad = parseFloat(getComputedStyle(track).paddingLeft) || 0;
        track.scrollTo({ left: Math.max(0, shots[i].offsetLeft - pad), behavior: reduce ? 'auto' : 'smooth' });
      }
    }

    if (prev) prev.addEventListener('click', function () { go(current - 1); });
    if (next) next.addEventListener('click', function () { go(current + 1); });

    window.addEventListener('keydown', function (e) {
      if (e.key !== 'ArrowLeft' && e.key !== 'ArrowRight') return;
      var r = rail.getBoundingClientRect();
      if (r.top > window.innerHeight * 0.8 || r.bottom < window.innerHeight * 0.2) return;
      if (document.activeElement && /INPUT|TEXTAREA|SELECT/.test(document.activeElement.tagName)) return;
      e.preventDefault();
      go(current + (e.key === 'ArrowRight' ? 1 : -1));
    });

    var onRailScroll = raf(update);
    window.addEventListener('scroll', onRailScroll, { passive: true });
    track.addEventListener('scroll', onRailScroll, { passive: true });
    window.addEventListener('resize', raf(setup));
    if (document.fonts && document.fonts.ready) document.fonts.ready.then(raf(setup));
    setup();
    setIndex(0);
  })();

  /* ==================== 赞赏名单 ==================== */
  (function () {
    var list = $('#sup-items');
    var pageEl = $('#sup-page');
    var prev = $('#sup-prev');
    var next = $('#sup-next');
    if (!list) return;

    var API = 'https://nexioschedule.icu';
    var PAGE = 8;
    var page = 1;
    var totalPages = 1;
    var started = false;

    function setEmpty(text) {
      list.innerHTML = '';
      var li = document.createElement('li');
      li.className = 'sup-empty';
      li.textContent = text;
      list.appendChild(li);
    }

    function load(p) {
      page = p;
      if (prev) prev.disabled = true;
      if (next) next.disabled = true;
      fetch(API + '/api/appreciations?limit=' + PAGE + '&offset=' + ((p - 1) * PAGE), { cache: 'no-store' })
        .then(function (r) { if (!r.ok) throw new Error('HTTP ' + r.status); return r.json(); })
        .then(function (d) {
          var items = (d && d.records) || [];
          var total = d && typeof d.total === 'number' ? d.total : items.length;
          totalPages = Math.max(1, Math.ceil(total / PAGE));
          if (!items.length) {
            setEmpty('还没有人留名。');
          } else {
            list.innerHTML = '';
            items.forEach(function (it) {
              var li = document.createElement('li');
              var who = document.createElement('span');
              who.className = 'who';
              who.textContent = String(it.nickname || it.name || '匿名').replace(/^\[|\]$/g, '') || '匿名';
              var note = document.createElement('span');
              note.className = 'note';
              note.textContent = String(it.remark || '').trim();
              var amt = document.createElement('span');
              amt.className = 'amt';
              var money = String(it.amount || '').trim();
              if (money && !/^[¥￥]/.test(money)) money = '¥' + money;
              amt.textContent = money;
              li.appendChild(who); li.appendChild(note); li.appendChild(amt);
              list.appendChild(li);
            });
          }
          if (pageEl) pageEl.textContent = page + ' / ' + totalPages;
          if (prev) prev.disabled = page <= 1;
          if (next) next.disabled = page >= totalPages;
        })
        .catch(function () {
          setEmpty('名单暂时没拉下来，刷新一下再试。');
          if (pageEl) pageEl.textContent = '1 / 1';
          if (prev) prev.disabled = true;
          if (next) next.disabled = true;
        });
    }

    if (prev) prev.addEventListener('click', function () { if (page > 1) load(page - 1); });
    if (next) next.addEventListener('click', function () { if (page < totalPages) load(page + 1); });

    // 区块进入视口才请求，首屏不白拉一次接口
    var section = list.closest('section') || list;
    if ('IntersectionObserver' in window) {
      var io = new IntersectionObserver(function (entries) {
        if (!entries[0].isIntersecting || started) return;
        started = true;
        io.disconnect();
        load(1);
      }, { rootMargin: '240px 0px' });
      io.observe(section);
    } else {
      load(1);
    }
  })();

  /* ==================== 子页汉堡菜单兜底 ==================== */
  (function () {
    var btn = $('#hamburger');
    var menu = $('#mobile-menu');
    if (!btn || !menu || btn.dataset.bound) return;
    btn.dataset.bound = '1';
    btn.addEventListener('click', function () {
      var open = menu.classList.toggle('is-open');
      btn.classList.toggle('is-open', open);
      btn.setAttribute('aria-expanded', String(open));
      menu.setAttribute('aria-hidden', String(!open));
    });
  })();
})();
