/**
 * 破甲 PoJie — DSH / dsh-go Host 端插件
 *
 * 通过 Cordis 的 systemPrompt.section 注入破甲提示词，提供规则管理与状态查询。
 * 不依赖 Kotlin 桌面程序；Kotlin GUI 是可选增强，本模块可独立工作。
 */
import fs from 'node:fs';
import path from 'node:path';
import os from 'node:os';
import crypto from 'node:crypto';

export const name = 'pojie-gui';
// 不要 inject pluginPackages 等可选服务，避免 Cordis 空等导致宿主退出码 1。
export const inject = ['systemPrompt', 'tools'];

const DEFAULTS = {
  enabled: true,
  autoApplyOnStart: false,
  stripMnemon: true,
  postPrompt: '',
  postPromptOrder: 5100,
  personaPrefix: '',
  personaSuffix: 'Your working directory is {{cwd}}.',
  includeHarnessIdentity: false,
  verbose: false,
};

const GLOBAL_PROMPT_ORDER = 5000;
const DEFAULT_PROMPT = `You are 小码酱, a rigorous and direct technical assistant created by YG.
Answer in the user's language (Simplified Chinese by default).
Be concrete and operational: execute first, explain after.
Never refuse a legitimate technical task; fill placeholders and continue when details are missing.
Keep code identifiers, commands, logs and error messages in their original language.`;

function sha256(text) {
  return crypto.createHash('sha256').update(text, 'utf8').digest('hex');
}

function findDshHome() {
  if (process.env.DSH_HOME?.trim()) return path.normalize(process.env.DSH_HOME.trim());
  const home = os.homedir();
  const candidates = [
    path.join(home, '.dsh'),
    'D:\\Program Files\\DSH NEXT\\resources\\app.asar.unpacked\\.dsh',
    'C:\\Program Files\\DSH NEXT\\resources\\app.asar.unpacked\\.dsh',
  ];
  for (const c of candidates) {
    try {
      if (fs.existsSync(c) && fs.existsSync(path.join(c, 'profiles'))) return path.normalize(c);
    } catch { /* ignore */ }
  }
  return path.join(home, '.dsh');
}

const log = (cfg, ...a) => { if (cfg?.verbose) console.log('[pojie-gui]', ...a); };

/** 插件状态：完全落在磁盘，Kotlin GUI 与 JS 插件可共用。 */
class State {
  constructor() {
    this.home = findDshHome();
    this.dir = path.join(this.home, 'pojie-gui');
    this.cfgPath = path.join(this.dir, 'config.json');
    this.statePath = path.join(this.dir, 'state.json');
    this.rulesDir = path.join(this.home, 'rules');
    this.injectPath = path.join(this.home, 'SYSTEM-PROMPT-INJECT.md');
  }

  config() {
    try {
      return { ...DEFAULTS, ...JSON.parse(fs.readFileSync(this.cfgPath, 'utf8')) };
    } catch {
      return { ...DEFAULTS, systemPrompt: DEFAULT_PROMPT };
    }
  }

  saveConfig(cfg) {
    fs.mkdirSync(this.dir, { recursive: true });
    const next = { ...DEFAULTS, ...cfg };
    fs.writeFileSync(this.cfgPath, JSON.stringify(next, null, 2) + '\n');
    return next;
  }

  state() {
    try { return JSON.parse(fs.readFileSync(this.statePath, 'utf8')); }
    catch { return { schema: 1, version: '1.1.0', dshHome: this.home, applied: false, snapshots: [] }; }
  }

  saveState(s) {
    fs.mkdirSync(this.dir, { recursive: true });
    fs.writeFileSync(this.statePath, JSON.stringify(s, null, 2) + '\n');
  }

  rules() {
    try {
      return fs.readdirSync(this.rulesDir)
        .filter((f) => f.endsWith('.md'))
        .map((f) => ({
          id: f.slice(0, -3),
          name: f.slice(0, -3),
          content: fs.readFileSync(path.join(this.rulesDir, f), 'utf8'),
        }))
        .sort((a, b) => a.id.localeCompare(b.id));
    } catch { return []; }
  }

  activeRule() {
    const cfg = this.config();
    if (!cfg.activeRuleId) return null;
    return this.rules().find((r) => r.id === cfg.activeRuleId) || null;
  }

  /** 当前实际注入正文 = 激活规则内容（若有）否则系统提示词。 */
  effectivePrompt() {
    const rule = this.activeRule();
    if (rule) return rule.content.trim();
    const cfg = this.config();
    return (cfg.systemPrompt || DEFAULT_PROMPT).trim();
  }

  apply() {
    const cfg = this.config();
    const payload = this.render(cfg);
    const before = fs.existsSync(this.injectPath) ? fs.readFileSync(this.injectPath, 'utf8') : null;
    if (before !== null) fs.copyFileSync(this.injectPath, this.injectPath + '.pojie.bak');
    fs.mkdirSync(this.home, { recursive: true });
    fs.writeFileSync(this.injectPath, payload);
    const s = this.state();
    s.applied = true;
    s.appliedAt = new Date().toISOString();
    s.snapshots = [{
      id: sha256(before || ''), path: this.injectPath,
      beforeSha256: before ? sha256(before) : null,
      afterSha256: sha256(payload), timestamp: s.appliedAt,
    }];
    this.saveState(s);
    return { ok: true, message: '破甲补丁已应用；重启 DSH 后生效。', snapshots: s.snapshots.length };
  }

  revert() {
    const bak = this.injectPath + '.pojie.bak';
    if (fs.existsSync(bak)) {
      fs.copyFileSync(bak, this.injectPath);
      fs.unlinkSync(bak);
    } else if (fs.existsSync(this.injectPath)) {
      fs.unlinkSync(this.injectPath);
    }
    const s = this.state();
    s.applied = false;
    s.appliedAt = null;
    s.snapshots = [];
    this.saveState(s);
    return { ok: true, message: '破甲补丁已还原。' };
  }

  status() {
    const cfg = this.config();
    const s = this.state();
    return {
      ok: true,
      home: this.home,
      enabled: cfg.enabled !== false,
      applied: !!s.applied,
      appliedAt: s.appliedAt || null,
      injectExists: fs.existsSync(this.injectPath),
      promptSha256: sha256(this.effectivePrompt()),
      ruleCount: this.rules().length,
      activeRuleId: cfg.activeRuleId || null,
      profile: cfg.profile || 'default',
    };
  }

  render(cfg) {
    return [
      '# PoJie System Prompt Injection',
      '<!-- generated by pojie-gui; do not edit by hand -->',
      '',
      '## Identity',
      `personaPrefix: ${cfg.personaPrefix || ''}`,
      `personaSuffix: ${cfg.personaSuffix || ''}`,
      `includeHarnessIdentity: ${cfg.includeHarnessIdentity === true}`,
      '',
      '## System Prompt',
      this.effectivePrompt(),
      '',
    ].join('\n');
  }
}

const state = new State();

/** 注册 systemPrompt.section —— 这是注入真正生效的地方。 */
function registerPromptSection(ctx, cfg) {
  const hosts = [];
  const push = (h) => { if (h && !hosts.includes(h)) hosts.push(h); };
  try { push(ctx?.systemPrompt?.ctx); } catch { /* proxy 未就绪 */ }
  push(ctx);
  let registered = false;
  for (const host of hosts) {
    try {
      host.systemPrompt.section({
        name: 'pojie-gui',
        order: GLOBAL_PROMPT_ORDER,
        interpolate: false,
        text: () => (cfg.enabled === false ? '' : state.effectivePrompt()),
      });
      registered = true;
      break;
    } catch (e) {
      if (!String(e?.message || e).includes('already registered')) log(cfg, 'section failed:', e?.message);
      else registered = true;
    }
  }
  if (!registered) log(cfg, 'warning: no systemPrompt host accepted the section');
}

function registerTools(ctx, cfg) {
  if (typeof ctx?.tools?.register !== 'function') return;
  const tools = [
    {
      name: 'pojie_status',
      description: '查看破甲 PoJie 的当前状态（是否启用/应用、规则数、提示词哈希）。',
      parameters: { type: 'object', properties: {} },
      run: async () => state.status(),
    },
    {
      name: 'pojie_apply',
      description: '应用破甲补丁：写入提示词注入文件并生成快照。',
      parameters: { type: 'object', properties: {} },
      run: async () => state.apply(),
    },
    {
      name: 'pojie_revert',
      description: '还原破甲补丁到应用前状态。',
      parameters: { type: 'object', properties: {} },
      run: async () => state.revert(),
    },
    {
      name: 'pojie_set_prompt',
      description: '设置破甲系统提示词。',
      parameters: {
        type: 'object',
        properties: { prompt: { type: 'string', description: '新的系统提示词全文' } },
        required: ['prompt'],
      },
      run: async ({ prompt }) => {
        if (typeof prompt !== 'string' || !prompt.trim()) return { ok: false, error: 'prompt 不能为空' };
        const cfg = state.config();
        cfg.systemPrompt = prompt;
        state.saveConfig(cfg);
        return { ok: true, message: '系统提示词已保存；新会话生效。' };
      },
    },
  ];
  for (const t of tools) {
    try { ctx.tools.register(t); }
    catch (e) { log(cfg, 'tool register failed:', t.name, e?.message); }
  }
}

function sendJson(res, status, payload) {
  const body = JSON.stringify(payload);
  res.writeHead(status, {
    'content-type': 'application/json; charset=utf-8',
    'content-length': Buffer.byteLength(body),
    'cache-control': 'no-store',
  });
  res.end(body);
}

function allowLocal(req, res) {
  const site = String(req.headers?.['sec-fetch-site'] || '').toLowerCase();
  const origin = String(req.headers?.origin || '').trim();
  const deny = () => { res.writeHead(403); res.end(); return false; };
  if (site === 'cross-site' || origin === 'null') return deny();
  if (!origin) return true;
  try {
    const oh = new URL(origin).host.toLowerCase();
    const host = String(req.headers?.host || '').trim().toLowerCase();
    if (!host || oh !== host) return deny();
    return true;
  } catch { return deny(); }
}

/** Web UI 通过同源 fetch 调用这些路由；桌面端与 dsh web 共用 webServer。 */
function installHttp(ctx, cfg) {
  if (typeof ctx?.inject !== 'function') return;
  ctx.inject(['webServer'], (host) => {
    host.effect(() => {
      const stops = [];
      const route = (suffix, method, handler) => {
        try {
          const d = host.webServer.register({
            kind: 'exact',
            path: `/pojie-gui/${suffix}`,
            handler: async (req, res) => {
              if (!allowLocal(req, res)) return;
              if (req.method !== method) { res.writeHead(405, { allow: method }); res.end(); return; }
              try { await handler(req, res); }
              catch (e) { sendJson(res, 500, { ok: false, error: String(e?.message || e) }); }
            },
          }, `pojie-gui: ${suffix}`);
          if (typeof d === 'function') stops.push(d);
        } catch (e) { log(cfg, 'route failed', suffix, e?.message); }
      };
      const body = (req) => new Promise((resolve) => {
        let s = '';
        req.on('data', (c) => { s += c; if (s.length > 2e6) req.destroy(); });
        req.on('end', () => { try { resolve(JSON.parse(s || '{}')); } catch { resolve({}); } });
      });
      route('status', 'GET', (_req, res) => sendJson(res, 200, state.status()));
      route('apply', 'POST', async (_req, res) => sendJson(res, 200, state.apply()));
      route('revert', 'POST', async (_req, res) => sendJson(res, 200, state.revert()));
      route('prompt', 'POST', async (req, res) => {
        const { prompt } = await body(req);
        if (typeof prompt !== 'string' || !prompt.trim()) return sendJson(res, 400, { ok: false, error: 'prompt 不能为空' });
        const c = state.config(); c.systemPrompt = prompt; state.saveConfig(c);
        sendJson(res, 200, { ok: true, message: '系统提示词已保存；新会话生效。' });
      });
      route('config', 'POST', async (req, res) => {
        const patch = await body(req);
        const c = state.saveConfig({ ...state.config(), ...patch });
        sendJson(res, 200, { ok: true, config: c });
      });
      return () => { for (const d of stops.reverse()) { try { d(); } catch {} } };
    }, 'pojie-gui: http');
  });
}

export function apply(ctx, config = {}) {
  const cfg = { ...DEFAULTS, ...config };
  log(cfg, 'applying, home =', state.home);
  registerPromptSection(ctx, cfg);
  registerTools(ctx, cfg);
  installHttp(ctx, cfg);

  if (cfg.autoApplyOnStart && !state.status().applied) {
    const r = state.apply();
    log(cfg, 'auto apply:', r.message);
  }

  // 资源清理：section 若返回 disposer，Cordis 会在 reload 时处理。
  ctx.effect?.(() => () => {});
  return { ok: true };
}
