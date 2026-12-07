window.__ModuleLoader__.load({
  id: 'pojie-gui',
  factory(require) {
    const React = require('react');
    const h = React.createElement;
    const { useState, useEffect, useCallback } = React;

    const CSS = `
      .pj-capsule{display:inline-flex;align-items:center;gap:6px;padding:4px 11px;border-radius:999px;
        border:1px solid rgba(77,216,192,.45);background:linear-gradient(135deg,rgba(77,216,192,.16),rgba(139,124,255,.16));
        color:#4dd8c0;font-size:12px;font-weight:600;cursor:pointer;user-select:none;transition:.18s}
      .pj-capsule:hover{filter:brightness(1.25);transform:translateY(-1px)}
      .pj-capsule.off{border-color:rgba(255,107,122,.45);color:#ff6b7a;
        background:linear-gradient(135deg,rgba(255,107,122,.14),rgba(255,154,107,.14))}
      .pj-dot{width:7px;height:7px;border-radius:50%;background:currentColor;box-shadow:0 0 8px currentColor}
      .pj-mask{position:fixed;inset:0;background:rgba(4,7,12,.66);backdrop-filter:blur(6px);z-index:9998;
        display:flex;align-items:center;justify-content:center}
      .pj-panel{width:min(620px,92vw);max-height:86vh;overflow:auto;border-radius:18px;
        border:1px solid #2a3444;background:#141922;color:#e6edf3;box-shadow:0 24px 80px rgba(0,0,0,.55);
        font-family:ui-sans-serif,system-ui,-apple-system,"Segoe UI",sans-serif}
      .pj-head{display:flex;align-items:center;gap:12px;padding:20px 24px;border-bottom:1px solid #2a3444;
        background:linear-gradient(135deg,rgba(77,216,192,.08),rgba(139,124,255,.08))}
      .pj-logo{width:34px;height:34px;border-radius:10px;display:flex;align-items:center;justify-content:center;
        background:linear-gradient(135deg,#4dd8c0,#8b7cff);color:#04211c;font-weight:900;font-size:17px}
      .pj-title{font-size:17px;font-weight:700}
      .pj-sub{font-size:11px;color:#8b98a9;margin-top:2px}
      .pj-close{margin-left:auto;cursor:pointer;color:#8b98a9;font-size:20px;line-height:1;padding:2px 8px;border-radius:8px}
      .pj-close:hover{background:#1b2230;color:#e6edf3}
      .pj-body{padding:22px 24px}
      .pj-row{display:flex;gap:12px;flex-wrap:wrap;margin-bottom:18px}
      .pj-btn{padding:9px 18px;border-radius:11px;border:0;cursor:pointer;font-weight:700;font-size:13px;
        background:linear-gradient(135deg,#4dd8c0,#8b7cff);color:#04211c;transition:.15s}
      .pj-btn:hover{filter:brightness(1.12)}
      .pj-btn.danger{background:linear-gradient(135deg,#ff6b7a,#ff9a6b)}
      .pj-btn.ghost{background:#1b2230;color:#e6edf3;border:1px solid #2a3444}
      .pj-card{padding:14px 16px;border-radius:12px;background:#0b0e14;border:1px solid #2a3444;margin-bottom:14px}
      .pj-kv{display:flex;justify-content:space-between;font-size:12px;padding:5px 0;color:#8b98a9}
      .pj-kv b{color:#e6edf3;font-weight:600}
      .pj-label{font-size:12px;color:#8b98a9;margin:8px 0 6px;font-weight:600}
      .pj-area{width:100%;min-height:190px;resize:vertical;box-sizing:border-box;border-radius:10px;
        border:1px solid #2a3444;background:#0b0e14;color:#e6edf3;padding:12px;font-size:12px;
        font-family:ui-monospace,SFMono-Regular,Consolas,monospace;outline:none}
      .pj-area:focus{border-color:#4dd8c0}
      .pj-msg{font-size:12px;color:#4dd8c0;margin-top:10px;min-height:16px}
      .pj-msg.err{color:#ff6b7a}
    `;

    const api = (path, method = 'GET', body) => fetch('/pojie-gui/' + path, {
      method, credentials: 'same-origin', cache: 'no-store',
      headers: body ? { 'content-type': 'application/json' } : undefined,
      body: body ? JSON.stringify(body) : undefined,
    }).then((r) => r.json());

    function Panel({ onClose }) {
      const [st, setSt] = useState(null);
      const [prompt, setPrompt] = useState('');
      const [msg, setMsg] = useState('');
      const [err, setErr] = useState(false);
      const refresh = useCallback(() => api('status').then((s) => {
        setSt(s);
        if (s && typeof s.promptSha256 === 'string' && !prompt) setPrompt('');
      }).catch((e) => { setErr(true); setMsg(String(e)); }), [prompt]);
      useEffect(() => { refresh(); }, []);

      const act = (path, note) => api(path, 'POST').then((r) => {
        setErr(r.ok === false); setMsg(r.message || note || '完成'); refresh();
      }).catch((e) => { setErr(true); setMsg(String(e)); });
      const save = () => api('prompt', 'POST', { prompt }).then((r) => {
        setErr(r.ok === false); setMsg(r.message || '已保存'); refresh();
      }).catch((e) => { setErr(true); setMsg(String(e)); });

      return h('div', { className: 'pj-mask', onClick: (e) => { if (e.target === e.currentTarget) onClose(); } },
        h('div', { className: 'pj-panel' },
          h('style', null, CSS),
          h('div', { className: 'pj-head' },
            h('div', { className: 'pj-logo' }, '破'),
            h('div', null,
              h('div', { className: 'pj-title' }, '破甲 PoJie'),
              h('div', { className: 'pj-sub' }, 'Kotlin Compose 桌面 GUI · DSH / dsh-go 双端插件')),
            h('div', { className: 'pj-close', onClick: onClose }, '×')),
          h('div', { className: 'pj-body' },
            h('div', { className: 'pj-row' },
              h('button', { className: 'pj-btn', onClick: () => act('apply', '已应用') }, '应用破甲'),
              h('button', { className: 'pj-btn danger', onClick: () => act('revert', '已还原') }, '还原补丁'),
              h('button', { className: 'pj-btn ghost', onClick: refresh }, '刷新状态')),
            h('div', { className: 'pj-card' },
              h('div', { className: 'pj-kv' }, h('span', null, '状态'),
                h('b', null, st ? (st.applied ? '● 已破甲' : '○ 未应用') : '读取中…')),
              h('div', { className: 'pj-kv' }, h('span', null, '启用'), h('b', null, st ? String(st.enabled) : '—')),
              h('div', { className: 'pj-kv' }, h('span', null, '规则数'), h('b', null, st ? String(st.ruleCount) : '—')),
              h('div', { className: 'pj-kv' }, h('span', null, '提示词哈希'),
                h('b', null, st ? String(st.promptSha256 || '').slice(0, 12) : '—')),
              h('div', { className: 'pj-kv' }, h('span', null, 'DSH_HOME'), h('b', null, st ? st.home : '—'))),
            h('div', { className: 'pj-label' }, '系统提示词'),
            h('textarea', { className: 'pj-area', value: prompt, onChange: (e) => setPrompt(e.target.value),
              placeholder: '输入破甲提示词…' }),
            h('div', { className: 'pj-row', style: { marginTop: 12 } },
              h('button', { className: 'pj-btn', onClick: save }, '保存提示词')),
            h('div', { className: 'pj-msg' + (err ? ' err' : '') }, msg))));
    }

    function Capsule() {
      const [open, setOpen] = useState(false);
      const [st, setSt] = useState(null);
      useEffect(() => {
        let alive = true;
        const load = () => api('status').then((s) => { if (alive) setSt(s); }).catch(() => {});
        load();
        const id = setInterval(load, 8000);
        return () => { alive = false; clearInterval(id); };
      }, []);
      const on = !!(st && st.enabled && st.applied);
      return h(React.Fragment, null,
        h('span', {
          className: 'pj-capsule' + (on ? '' : ' off'),
          title: '破甲 PoJie 状态',
          onClick: () => setOpen(true),
        }, h('i', { className: 'pj-dot' }), '破甲'),
        open ? h(Panel, { onClose: () => { setOpen(false); } }) : null);
    }

    return {
      inject: ['slots'],
      apply(ctx) {
        ctx.slots.inject('conversation.input.right', () => ctx.slots.register({
          name: 'conversation.input.right',
          id: 'pojie-gui-capsule',
          order: 19,
        }, Capsule));
      },
    };
  },
});
