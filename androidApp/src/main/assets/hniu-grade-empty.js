// Input is a native-generated round key and a validated numeric term, never form data.
(() => {
  try {
    const key = 'ROUND_KEY';
    const term = 'EXPECTED_TERM';
    const base = 'https://jw.hniu.cn/jsxsd/kscj/';
    const exact = (doc, path) => doc && doc.readyState === 'complete' &&
      (doc.URL === base + path || (!term && path === 'cjcx_list' &&
        doc.URL.startsWith(base + path + '?'))) && doc.location.href === doc.URL &&
      doc.location.origin === 'https://jw.hniu.cn' && doc.visibilityState === 'visible';
    if (window !== window.top || !exact(document, 'cjcx_frm')) return null;
    const id = 'cjcx_list_frm';
    const candidates = document.querySelectorAll('[id="cjcx_list_frm"],[name="cjcx_list_frm"]');
    const frame = candidates[0];
    if (candidates.length !== 1 || frame.tagName !== 'IFRAME' || frame.id !== id ||
        frame.name !== id || frame.ownerDocument !== document || !frame.isConnected ||
        frame.hasAttribute('srcdoc') || frame.hasAttribute('sandbox')) return null;
    const frames = document.querySelectorAll('iframe,frame');
    if (frames.length !== 2 || [...frames].filter(f => f.tagName === 'IFRAME' &&
        f.id === 'cjcx_query_frm').length !== 1) return null;
    const child = frame.contentWindow;
    const doc = frame.contentDocument;
    if (!child || child.parent !== window || child.frameElement !== frame ||
        !exact(doc, 'cjcx_list') || doc.defaultView !== child || child.document !== doc ||
        doc.querySelector('iframe,frame,object,embed,form,input')) return null;
    const query = [...frames].find(f => f.id === 'cjcx_query_frm');
    const formDoc = query.contentDocument;
    if (!formDoc || formDoc.location.origin !== 'https://jw.hniu.cn' ||
        formDoc.readyState !== 'complete' || query.contentWindow.parent !== window ||
        query.contentWindow.frameElement !== query || formDoc.defaultView !== query.contentWindow ||
        query.hasAttribute('srcdoc') || query.hasAttribute('sandbox')) return null;
    if (!term) {
      // Nothing is submitted by this observer. JS-only submissions without a trusted
      // submit event and an unambiguous submitter are deliberately unsupported.
      const cancelKey = Symbol.for('nexio.hniu.grade.cancel');
      if (typeof document[cancelKey] === 'function') document[cancelKey]();
      const initial = new WeakSet([doc, frame, formDoc]);
      let clicked, submitted, loaded, expiry, stopped = false;
      const options = {capture: true, passive: true};
      const stop = expectedKey => {
        if (typeof expectedKey === 'string' && expectedKey !== key) return;
        if (stopped) return;
        stopped = true;
        clearTimeout(expiry);
        formDoc.removeEventListener('click', click, true);
        formDoc.removeEventListener('submit', submit, true);
        frame.removeEventListener('load', load, true);
        document.removeEventListener('visibilitychange', stop, true);
        delete document[key];
        if (document[cancelKey] === stop) delete document[cancelKey];
      };
      const click = e => {
        if (document.visibilityState !== 'visible') return stop();
        const b = e.target.closest('button,input[type="submit"],input[type="button"]');
        if (!b) return;
        if (!e.isTrusted || clicked || document.visibilityState !== 'visible' ||
            b.id !== 'btn_query' || b.type !== 'submit' || b.ownerDocument !== formDoc ||
            (b.tagName === 'BUTTON' ? b.innerText : b.value).trim() !== '查询' ||
            !b.getClientRects().length || !initial.has(frame.contentDocument)) return stop();
        clicked = b;
        // Only the synchronous default action of this click can arm the submission.
        setTimeout(() => { if (!submitted) stop(); }, 0);
      };
      const submit = e => {
        if (document.visibilityState !== 'visible') return stop();
        if (!clicked || !e.isTrusted || submitted || e.submitter !== clicked ||
            e.target !== clicked.form || e.target.method !== 'post' ||
            e.target.action !== base + 'cjcx_list' || e.target.target !== id ||
            clicked.hasAttribute('formaction') || clicked.hasAttribute('formmethod') ||
            clicked.hasAttribute('formtarget') || !initial.has(frame.contentDocument)) return stop();
        submitted = e;
      };
      const load = e => {
        if (document.visibilityState !== 'visible') return stop();
        const next = frame.contentDocument;
        if (!e.isTrusted || !submitted || submitted.defaultPrevented || loaded ||
            !next || initial.has(next) || next.URL !== base + 'cjcx_list' ||
            document.visibilityState !== 'visible') return stop();
        loaded = new WeakSet([next]);
      };
      const matches = (f, q, result) => !stopped && initial.has(f) && initial.has(q) &&
        loaded && loaded.has(result);
      Object.defineProperty(document, cancelKey, {value: stop, configurable: true});
      Object.defineProperty(document, key, {value: matches, configurable: true});
      formDoc.addEventListener('click', click, options);
      formDoc.addEventListener('submit', submit, options);
      frame.addEventListener('load', load, options);
      document.addEventListener('visibilitychange', stop, options);
      expiry = setTimeout(stop, 120000);
      return 'armed';
    }
    if (typeof document[key] !== 'function' || !document[key](frame, formDoc, doc)) return null;
    const tables = doc.querySelectorAll('[id="dataList"]');
    const table = tables[0];
    if (tables.length !== 1 || !table.matches('table#dataList.layui-table')) return null;
    const cells = table.querySelectorAll('td');
    const cell = cells[0];
    if (cells.length !== 1 || cell.closest('table') !== table ||
        cell.getAttribute('colspan') !== '14' || cell.childElementCount !== 0 ||
        cell.parentElement.tagName !== 'TR' || cell.parentElement.cells.length !== 1 ||
        table.tBodies.length !== 1 || table.tBodies[0].rows.length !== 1 ||
        table.tBodies[0].rows[0] !== cell.parentElement || table.tFoot) return null;
    for (const element of [frame, cell]) {
      if (!element.getClientRects().length) return null;
      for (let e = element; e; e = e.parentElement) {
        const style = e.ownerDocument.defaultView.getComputedStyle(e);
        if (style.visibility !== 'visible' || style.display === 'none' || style.opacity === '0') return null;
      }
    }
    if (cell.innerText.trim() !== '未查询到数据' || frame.contentDocument !== doc ||
        !exact(doc, 'cjcx_list') || !exact(document, 'cjcx_frm')) return null;
    // Read only simple text labels in one header row after matching the empty body.
    if (!table.tHead || table.tHead.rows.length !== 1 ||
        table.rows.length !== 2) return null;
    const required = new Set(['开课学期', '课程名称', '成绩']);
    const found = new Set();
    for (const header of table.tHead.rows[0].cells) {
      if (header.tagName !== 'TH' || header.childNodes.length !== 1 ||
          header.firstChild.nodeType !== 3 || !header.getClientRects().length) continue;
      const label = header.firstChild.nodeValue.trim();
      if (required.has(label)) {
        if (found.has(label)) return null;
        found.add(label);
      }
    }
    if (found.size !== required.size) return null;
    // Provisional structural contract: one simple condition line immediately
    // before the table in a two-element container. No document text scan.
    const region = table.parentElement;
    const line = table.previousElementSibling;
    if (!region || region.children.length !== 2 || region.firstElementChild !== line ||
        region.lastElementChild !== table || !line || !line.matches('div,p,span') ||
        line.childNodes.length !== 1 || line.firstChild.nodeType !== 3 ||
        !line.getClientRects().length || child.getComputedStyle(line).visibility !== 'visible' ||
        child.getComputedStyle(line).opacity === '0' ||
        line.firstChild.length > 64 ||
        line.firstChild.nodeValue.trim() !== '查询条件：开课时间【' + term + '】' ||
        frame.contentDocument !== doc) return null;
    // Local equality check across evaluations only. Never used as session or origin proof.
    const stamps = [window.performance.timeOrigin, child.performance.timeOrigin];
    return stamps.every(n => Number.isFinite(n) && n > 0) ? stamps.join(':') : null;
  } catch (_) {
    return null;
  }
})()
