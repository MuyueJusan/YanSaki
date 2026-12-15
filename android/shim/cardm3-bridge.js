// YanSaki APK-exclusive bridge for the Material 3 Expressive Character Card Editor (cardm3).
// Injected by MainActivity.onPageFinished(); saki.html itself is untouched.
(function () {
    'use strict';
    if (window.__ysCardM3BridgeLoaded) return;
    window.__ysCardM3BridgeLoaded = true;

    var N = window.YanSakiNative;
    if (!N) return;

    var origSet = Storage.prototype.setItem;
    var origRemove = Storage.prototype.removeItem;
    var origClear = Storage.prototype.clear;

    function applyPending(allowReload) {
        if (typeof N.cardStorePending !== 'function') return false;
        var raw = '';
        try { raw = N.cardStorePending(); } catch (e) { return false; }
        if (!raw || raw === '[]') {
            try { sessionStorage.removeItem('__ys_cardm3_reloaded'); } catch (e) { }
            return false;
        }
        var items = [];
        try { items = JSON.parse(raw); } catch (e) { return false; }
        if (!Array.isArray(items) || !items.length) return false;
        for (var i = 0; i < items.length; i++) {
            var it = items[i];
            if (!it || typeof it.k !== 'string') continue;
            try {
                if (it.v === null || it.v === undefined) {
                    origRemove.call(localStorage, it.k);
                } else {
                    origSet.call(localStorage, it.k, String(it.v));
                }
            } catch (e) { }
        }
        if (allowReload) {
            var already = false;
            try { already = sessionStorage.getItem('__ys_cardm3_reloaded') === '1'; } catch (e) { }
            if (!already) {
                try { sessionStorage.setItem('__ys_cardm3_reloaded', '1'); } catch (e) { }
                location.reload();
                return true;
            }
        }
        return true;
    }

    function collectSnapshot() {
        var snap = {};
        try {
            for (var i = 0; i < localStorage.length; i++) {
                var k = localStorage.key(i);
                if (k !== null) snap[k] = localStorage.getItem(k);
            }
        } catch (e) { }
        // Push single-source-of-truth page tables to native
        try {
            if (typeof AI_PROVIDERS !== 'undefined' && Array.isArray(AI_PROVIDERS)) {
                snap.__ys_providers = JSON.stringify(AI_PROVIDERS.map(function (p) {
                    return [p.value || '', p.label || '', p.baseUrl || '', p.proto || 'openai'];
                }));
            }
        } catch (e) { }
        try {
            if (typeof ST_PERSONA_TPLS_BUILTIN !== 'undefined' && Array.isArray(ST_PERSONA_TPLS_BUILTIN)) {
                snap.__ys_persona_tpls = JSON.stringify(ST_PERSONA_TPLS_BUILTIN.map(function (t) {
                    return { id: t.id || '', name: t.name || '', body: t.body || '' };
                }));
            }
        } catch (e) { }
        try {
            if (typeof stPersonaSysPrompt === 'function') {
                snap.__ys_persona_sys = String(stPersonaSysPrompt() || '');
            }
        } catch (e) { }
        try {
            var presets = {};
            if (typeof ST_AI_REQ_PRESETS !== 'undefined' && Array.isArray(ST_AI_REQ_PRESETS)) {
                presets.req = ST_AI_REQ_PRESETS;
            }
            if (typeof ST_AI_MOOD_PRESETS !== 'undefined' && Array.isArray(ST_AI_MOOD_PRESETS)) {
                presets.mood = ST_AI_MOOD_PRESETS;
            }
            if (typeof ST_AI_FORMAT_PRESETS !== 'undefined' && Array.isArray(ST_AI_FORMAT_PRESETS)) {
                presets.format = ST_AI_FORMAT_PRESETS;
            }
            if (presets.req || presets.mood || presets.format) {
                snap.__ys_ai_presets = JSON.stringify(presets);
            }
        } catch (e) { }
        return snap;
    }

    function syncAllToNative() {
        if (typeof N.cardStoreSync !== 'function') return;
        try {
            N.cardStoreSync(JSON.stringify(collectSnapshot()));
        } catch (e) { }
    }

    // 1. Drain any pending native mutations before mirroring
    if (applyPending(true)) return;

    // 2. Push initial full snapshot to native
    syncAllToNative();

    // 3. Hook Storage.prototype for live write-through
    Storage.prototype.setItem = function (k, v) {
        var res = origSet.apply(this, arguments);
        if (this === window.localStorage && typeof N.cardStorePut === 'function') {
            try { N.cardStorePut(String(k), String(v)); } catch (e) { }
        }
        return res;
    };
    Storage.prototype.removeItem = function (k) {
        var res = origRemove.apply(this, arguments);
        if (this === window.localStorage && typeof N.cardStoreRemove === 'function') {
            try { N.cardStoreRemove(String(k)); } catch (e) { }
        }
        return res;
    };
    Storage.prototype.clear = function () {
        var res = origClear.apply(this, arguments);
        if (this === window.localStorage && typeof N.cardStoreClear === 'function') {
            try { N.cardStoreClear(); } catch (e) { }
        }
        return res;
    };

    // 3b. Extend stAiIsLocal so LAN / intranet model URLs (192.168.x.x, 10.x.x.x, *.local, etc.)
    // do not force an API Key in WebView UI either (single source of truth in AiProxy).
    if (typeof window.stAiIsLocal === 'function' && typeof N.aiIsLan === 'function') {
        var origIsLocal = window.stAiIsLocal;
        window.stAiIsLocal = function (baseUrl) {
            if (origIsLocal(baseUrl)) return true;
            try { return !!N.aiIsLan(String(baseUrl || '')); } catch (e) { return false; }
        };
    }

    // 4. Inject Expressive entry button at the VERY END of `#st-tabs`
    var ENTRY_ID = 'st-tab-m3e-entry';

    function injectStyleOnce() {
        if (document.getElementById('ys-cardm3-entry-style')) return;
        var st = document.createElement('style');
        st.id = 'ys-cardm3-entry-style';
        st.textContent =
            '#' + ENTRY_ID + '{' +
            '  margin-top:8px;' +
            '  border:1.5px solid #006874 !important;' +
            '  background:linear-gradient(135deg,#9eeffd 0%,#e4dfff 100%) !important;' +
            '  color:#001f24 !important;' +
            '  border-radius:16px !important;' +
            '  font-weight:700;' +
            '}' +
            '#' + ENTRY_ID + ' .st-tab-count{' +
            '  background:#006874 !important;' +
            '  color:#ffffff !important;' +
            '}';
        (document.head || document.documentElement).appendChild(st);
    }

    function openNativeCardEditor() {
        try {
            if (typeof stSaveDraft === 'function') stSaveDraft();
        } catch (e) { }
        syncAllToNative();
        if (typeof N.openCardM3 === 'function') {
            N.openCardM3();
        }
    }

    function ensureTabEntry() {
        var rail = document.getElementById('st-tabs');
        if (!rail) return;
        // Only append once renderStTabs() has populated tabs (so it is always at the end)
        if (!rail.children.length) return;
        var existing = document.getElementById(ENTRY_ID);
        if (existing) {
            if (rail.lastElementChild !== existing) {
                rail.appendChild(existing);
            }
            return;
        }
        injectStyleOnce();
        var btn = document.createElement('button');
        btn.type = 'button';
        btn.id = ENTRY_ID;
        btn.className = 'st-tab ys-cardm3-entry';
        btn.setAttribute('data-ys-cardm3-entry', '1');
        btn.title = '进入 Material 3 Expressive 角色卡编辑器';
        btn.innerHTML =
            '<span class="st-tab-ico">✨</span>' +
            '<span class="st-tab-label">M3 新界面</span>' +
            '<span class="st-tab-count">NEW</span>';
        btn.addEventListener('click', openNativeCardEditor);
        rail.appendChild(btn);
    }

    function installTabObserver() {
        var rail = document.getElementById('st-tabs');
        if (!rail || rail.__ysCardM3Observed) return;
        rail.__ysCardM3Observed = true;
        var obs = new MutationObserver(function () {
            ensureTabEntry();
        });
        obs.observe(rail, { childList: true });
        ensureTabEntry();
    }

    installTabObserver();
    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', installTabObserver);
    }

    // 5. Return callback invoked by MainActivity when CardEditorActivity finishes
    window.__ysCardM3Return = function (jumpTab) {
        var changed = applyPending(false);
        try {
            if (changed) {
                if (typeof stEditor !== 'undefined' && stEditor) {
                    if (!localStorage.getItem('stCardAvatar')) {
                        stEditor.avatar = null;
                        stEditor.avatarName = '';
                    }
                    // Reset lazy-loaded persona caches so updated templates reload cleanly
                    stEditor.personaTpl = null;
                    stEditor.personaTpls = null;
                    stEditor.personaTplOv = null;
                }
                if (typeof stLoadDraft === 'function') stLoadDraft();
            }
            if (jumpTab && typeof jumpTab === 'string') {
                if (typeof stIsOpen === 'function' && !stIsOpen() && typeof openStEditor === 'function') {
                    openStEditor();
                }
                if (typeof stSwitchTab === 'function') stSwitchTab(jumpTab);
            } else if (changed) {
                if (typeof stIsOpen === 'function' && stIsOpen() && typeof renderStEditor === 'function') {
                    renderStEditor();
                }
                if (typeof renderStCard === 'function') renderStCard();
            }
        } catch (e) {
            console.error('__ysCardM3Return failed:', e);
        }
        ensureTabEntry();
    };
})();
