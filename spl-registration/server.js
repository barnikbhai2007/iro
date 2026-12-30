'use strict';
/*
 * SPL Season 4 registration server.
 * Serves the registration page at /, the admin page at /admin, and saves everything on this machine:
 *   DATA_DIR/entries/SPL4-001.json   one file per registration
 *   DATA_DIR/pictures/               photos and payment screenshots
 *   DATA_DIR/deleted/                what was deleted in the admin page, so it can be put back
 * General + Student players get a Shastrarth account on the way (email code, password, username), through SHASTRARTH_URL.
 * Passwords and codes are only passed on, never saved or logged here.
 * Needs only Node.js 18 or newer. Fees, ages and categories come from CONFIG in index.html.
 */
const http = require('http'), fs = require('fs'), path = require('path'), crypto = require('crypto'), vm = require('vm'), zlib = require('zlib');
const DATA = process.env.DATA_DIR || path.join(__dirname, 'data');
const PORT = Number(process.env.PORT || 8870), HOST = process.env.HOST || '127.0.0.1';
const SHASTRARTH = (process.env.SHASTRARTH_URL || 'http://127.0.0.1:8765').replace(/\/$/, '');
const DIR = { entries: path.join(DATA, 'entries'), pictures: path.join(DATA, 'pictures'), deleted: path.join(DATA, 'deleted') };
const SECRET = path.join(DATA, 'admin.json');
for (const d of Object.values(DIR)) fs.mkdirSync(d, { recursive: true, mode: 0o700 });

/* write to a side file first, so a power cut can never leave half a file */
const write = (file, body) => {
  const tmp = `${file}.${process.pid}.tmp`, fd = fs.openSync(tmp, 'w', 0o600);
  try { fs.writeFileSync(fd, body); fs.fsyncSync(fd); } finally { fs.closeSync(fd); }
  fs.renameSync(tmp, file);
};

/* ── admin password: only a slow hash of it is kept ── */
const newPassword = () => {
  const abc = 'abcdefghjkmnpqrstuvwxyz23456789', pick = () => abc[crypto.randomInt(abc.length)];
  const pass = Array.from({ length: 4 }, () => Array.from({ length: 5 }, pick).join('')).join('-'), salt = crypto.randomBytes(16).toString('hex');
  write(SECRET, JSON.stringify({ salt, hash: crypto.scryptSync(pass, salt, 32).toString('hex') }));
  return pass;
};
if (process.argv[2] === 'new-password') { console.log(newPassword()); process.exit(0); }
if (process.argv[2] === 'has-password') process.exit(fs.existsSync(SECRET) ? 0 : 1);
const secret = () => { try { return JSON.parse(fs.readFileSync(SECRET, 'utf8')); } catch { return null; } };
const passwordOk = pass => new Promise(done => {
  const s = secret();
  if (!s) return done(false);
  crypto.scrypt(String(pass || '').trim().slice(0, 100), s.salt, 32, (err, h) => done(!err && crypto.timingSafeEqual(h, Buffer.from(s.hash, 'hex'))));
});

/* ── pages ── */
const read = f => fs.readFileSync(path.join(__dirname, f), 'utf8');
const live = html => {
  const out = html.replace('endpoint: ""', 'endpoint: "/api"');
  if (out === html) throw Error('The page has no empty endpoint line in CONFIG.');
  return out;
};
const page = html => { const body = Buffer.from(live(html)); return { body, gz: zlib.gzipSync(body, { level: 9 }), tag: `"${crypto.createHash('sha256').update(body).digest('hex').slice(0, 24)}"` }; };
const INDEX = read('index.html'), PAGES = { '/': page(INDEX), '/admin': page(read('admin.html')) };
const CONFIG = vm.runInNewContext(`(${/const CONFIG = (\{[\s\S]*?\n\});/.exec(INDEX)[1]})`);

/* ── registrations, kept in memory and on disk ── */
const entries = new Map();
for (const f of fs.readdirSync(DIR.entries)) if (/^SPL4-\d+\.json$/.test(f)) {
  try { const e = JSON.parse(fs.readFileSync(path.join(DIR.entries, f), 'utf8')); entries.set(e.ref, e); } catch (x) { console.error(`Could not read ${f}:`, x.message); }
}
const number = f => Number((/^SPL4-(\d+)\.json$/.exec(f) || [])[1]) || 0;
let last = Math.max(0, ...fs.readdirSync(DIR.entries).map(number), ...fs.readdirSync(DIR.deleted).map(number));
const saveEntry = e => write(path.join(DIR.entries, `${e.ref}.json`), JSON.stringify(e, null, 1));
const picture = (ref, kind) => path.join(DIR.pictures, `${ref}-${kind}.jpg`);

const LUNCH = { two: '2 days', one: '1 day', none: 'No food', '': 'Not answered' };
const nope = m => { throw Object.assign(Error(m), { friendly: true }); };
const text = (v, max) => String(v == null ? '' : v).trim().slice(0, max);

/* the page checks answers too, but a page can be bypassed */
const check = d => {
  const list = Array.isArray(d.specialisation) ? d.specialisation.slice(0, 40).map(t => text(t, 80)).filter(Boolean) : [];
  const o = { id: text(d.id, 60), name: text(d.name, 80), address: text(d.address, 300), student: !!d.student, education: text(d.education, 80), whatsapp: text(d.whatsapp, 10), phone: text(d.phone, 10), category: text(d.category, 20), specialisation: list.join(', ') };
  const c = CONFIG.categories.find(x => x.id === o.category);
  if (!o.id) nope('Please reload the page and try again.');
  if (o.name.length < 2) nope('Please add your name.');
  if (o.address.length < 5) nope('Please add your address.');
  if (!c) nope('Please pick your category.');
  if (!o.education) nope('Please add your class or qualification.');
  if (!/^[6-9]\d{9}$/.test(o.whatsapp) || !/^[6-9]\d{9}$/.test(o.phone)) nope('Please check your phone numbers.');
  if (!list.length) nope('Please add a specialisation.');
  let food = Object.hasOwn(LUNCH, d.food) ? d.food : '';
  if (c.noFood == null) food = 'two';
  o.lunch = LUNCH[food];
  o.fee = food === 'two' ? c.twoDays : c.noFood + (food === 'one' ? CONFIG.oneDayLunch : 0);
  const m = /^(\d{4})-(\d\d)-(\d\d)$/.exec(d.dob || ''), day = m && new Date(Date.UTC(+m[1], m[2] - 1, +m[3]));
  if (!m || day.getUTCMonth() !== m[2] - 1 || day > new Date()) nope('Please check your date of birth.');
  o.dob = m[0];
  const R = CONFIG.ageRules, rule = c.id === 'Toddler' ? R.Toddler : R.General, on = rule.on || R.General.on, slack = rule.on ? 0 : 1;
  const age = on[0] - m[1] - (on[1] < +m[2] || (on[1] === +m[2] && on[2] < +m[3]) ? 1 : 0);
  if (age < rule.min - slack || age > rule.max + slack) nope('This date of birth is outside the age limit for this category.');
  o.age = rule.on ? String(age) : '';
  const pics = {};
  for (const k of ['photo', 'payment']) {
    const g = /^data:image\/jpeg;base64,([A-Za-z0-9+/]+={0,2})$/.exec(d[k] || ''), b = g && Buffer.from(g[1], 'base64');
    if (!b || b.length > 4.5e6 || b[0] !== 0xff || b[1] !== 0xd8 || b[2] !== 0xff) nope(k === 'photo' ? 'Please add your photo again.' : 'Please add your payment screenshot again.');
    pics[k] = b;
  }
  return { o, pics };
};
const now = () => new Date().toLocaleString('sv-SE', { timeZone: 'Asia/Kolkata' }).slice(0, 16);

const byEmail = email => [...entries.values()].find(e => email && e.email === email);
const register = async (d, who) => {
  const { o, pics } = check(d);
  const again = () => [...entries.values()].find(e => e.id === o.id);                     /* sent twice: same number, no second entry */
  if (again()) return { ok: true, ref: again().ref };
  let account = {};
  if (o.category !== 'Toddler') {
    const { user } = await shastrarth('/api/me', who);
    if (!user || !user.username) throw Object.assign(Error('Please confirm your email once more.'), { friendly: true, reverify: true });
    account = { email: user.email, username: user.username };
    if (again()) return { ok: true, ref: again().ref };
    const e = byEmail(user.email);
    if (e) nope(`${user.email} is already registered as ${e.ref}. Use another email for another player.`);
  }
  if (entries.size >= 5000) nope('Registration is full. Please contact the organisers.');
  const ref = `SPL4-${String(last + 1).padStart(3, '0')}`;
  write(picture(ref, 'photo'), pics.photo); write(picture(ref, 'payment'), pics.payment);
  const e = { ref, received: now(), ...o, ...account, status: '', note: '' };
  saveEntry(e); entries.set(ref, e); last++;                                              /* the entry file goes last: it means everything is saved */
  return { ok: true, ref };
};

/* ── limits: generous, because many phones can share one address ── */
const hits = new Map();
const over = (key, max, minutes) => {
  const t = Date.now(), a = (hits.get(key) || []).filter(x => x > t - minutes * 6e4);
  if (a.length >= max) { hits.set(key, a); return true; }
  a.push(t); hits.set(key, a); return false;
};
setInterval(() => { const t = Date.now() - 36e5; for (const [k, a] of hits) if (!a.length || a[a.length - 1] < t) hits.delete(k); for (const [k, s] of tokens) if (s.until < Date.now()) tokens.delete(k); }, 6e5).unref();

/* ── Shastrarth accounts and the 3 quiz questions ── */
const COOKIE = 'spl';
const shastrarth = async (url, who, body, ms = 20000) => {
  let r;
  try {
    r = await fetch(SHASTRARTH + url, { method: body ? 'POST' : 'GET', signal: AbortSignal.timeout(ms), body: body && JSON.stringify(body),
      headers: { 'Content-Type': 'application/json', ...(who.ip ? { 'X-Forwarded-For': who.ip } : {}), ...(who.token ? { Cookie: `sqr=${who.token}` } : {}) } });
  } catch (e) { console.error('Shastrarth did not answer:', url, e.name); nope('This isn’t working right now. Please try again in a minute.'); }
  const j = await r.json().catch(() => null);
  if (r.status === 401) throw Object.assign(Error('Please confirm your email once more.'), { friendly: true, reverify: true });
  if (r.status === 404 && url.startsWith('/api/spl/')) return { away: true };
  if (!j || (!r.ok && !j.error)) { console.error('Shastrarth answered', r.status, 'to', url); nope('This isn’t working right now. Please try again in a minute.'); }
  if (!r.ok) nope(text(j.error, 200));
  const t = /(?:^|[\s,;])sqr=([0-9a-f]{64})/.exec(r.headers.get('set-cookie') || '');
  if (t) who.fresh = who.token = t[1];
  return j;
};
const known = u => { const e = byEmail(u.email); return { hasPassword: !!u.hasPassword, username: u.username || '', registered: e ? { ref: e.ref, name: e.name } : null }; };
const PLAYER = {
  email: async (d, who) => {
    const email = text(d.email, 200).toLowerCase();
    /* already a Shastrarth player: ask for their password instead of sending a code. Limited, so it can't be used to test lists of emails */
    if (!d.code && !over(`known ${who.ip}`, 40, 10) && (await shastrarth('/api/spl/known', { ip: '' }, { email })).known) return { ok: true, known: true };
    try { await shastrarth('/api/auth/request', who, { email }); } catch (e) { if (/wait a minute/i.test(e.message)) return { ok: true, wait: true }; throw e; }
    return { ok: true };
  },
  code: async (d, who) => {
    const email = text(d.email, 200).toLowerCase(); who.token = '';
    const { user } = await shastrarth('/api/auth/verify', who, { email, code: text(d.code, 12).replace(/\D/g, '') });
    return { ok: true, ...known({ ...user, email }) };
  },
  'sign-in': async (d, who) => {
    const email = text(d.email, 200).toLowerCase(); who.token = '';
    try { const { user } = await shastrarth('/api/auth/login', who, { email, password: String(d.password || '').slice(0, 201) }); return { ok: true, ...known({ ...user, email }) }; }
    catch (e) { if (/^wrong email or password/i.test(e.message)) nope('That password isn’t right. Try again, or get a code by email.'); throw e; }
  },
  password: async (d, who) => { await shastrarth('/api/auth/password', who, { password: String(d.password || '').slice(0, 201) }); return { ok: true }; },
  'username-free': async (d, who) => { const r = await shastrarth(`/api/username/${encodeURIComponent(text(d.username, 30).toLowerCase() || '-')}`, who); return { ok: true, free: !!r.ok, reason: text(r.reason, 80) }; },
  username: async (d, who) => {
    const { user } = await shastrarth('/api/onboard', who, { username: text(d.username, 30).toLowerCase(), displayName: text(d.name, 40), level: 'beginner' });
    return { ok: true, username: user.username };
  },
  me: async (d, who) => { const { user } = await shastrarth('/api/me', who); return user ? { ok: true, email: user.email, ...known(user) } : { ok: true, email: '' }; },
  leave: async (d, who) => { if (who.token) await shastrarth('/api/auth/logout', who, {}).catch(() => {}); who.fresh = ''; return { ok: true }; },
  question: async (d, who) => ({ ok: true, ...await shastrarth('/api/spl/next', who) }),
  answer: async (d, who) => ({ ok: true, ...await shastrarth('/api/spl/answer', who, { questionId: Number(d.questionId), answer: text(d.answer, 400) }, 45000) })
};

/* ── admin ── */
const tokens = new Map(), STATUS = ['', 'Verified', 'Problem'];
const admin = async (d, ip) => {
  if (d.action === 'login') {
    if (!secret()) nope('Admin sign-in isn’t set up yet.');
    if (over(`login ${ip}`, 10, 15)) nope('Too many tries. Wait 15 minutes.');
    if (!await passwordOk(d.password)) nope('That password isn’t right.');
    hits.delete(`login ${ip}`);
    const token = crypto.randomBytes(32).toString('hex');
    tokens.set(token, { until: Date.now() + 6 * 36e5, salt: secret().salt });
    return { ok: true, token };
  }
  const s = tokens.get(String(d.token || '')), k = secret();
  if (!s || s.until < Date.now() || !k || s.salt !== k.salt) return { ok: false, signin: true, error: 'Please sign in again.' };
  if (d.action === 'logout') { tokens.delete(d.token); return { ok: true }; }
  if (d.action === 'list') return { ok: true, rows: [...entries.values()].sort((a, b) => number(`${a.ref}.json`) - number(`${b.ref}.json`)).map(({ id, ...e }) => e) };

  const ref = String(d.ref || '');
  if (!/^SPL4-\d{3,6}$/.test(ref)) nope('Unknown registration.');
  if (d.action === 'restore') {
    const from = path.join(DIR.deleted, `${ref}.json`);
    if (!fs.existsSync(from)) nope('Nothing to put back.');
    const e = JSON.parse(fs.readFileSync(from, 'utf8'));
    saveEntry(e); fs.unlinkSync(from); entries.set(ref, e);
    return { ok: true };
  }
  const e = entries.get(ref);
  if (!e) nope('That registration no longer exists. Refresh the list.');
  if (d.action === 'pictures') {
    const pic = async kind => { try { return `data:image/jpeg;base64,${(await fs.promises.readFile(picture(ref, kind))).toString('base64')}`; } catch { return ''; } };
    return { ok: true, photo: await pic('photo'), payment: await pic('payment') };
  }
  if (d.action === 'status') {
    if (!STATUS.includes(d.status)) nope('Unknown status.');
    const next = { ...e, status: d.status, note: text(d.note, 300) };
    saveEntry(next); entries.set(ref, next);
    return { ok: true };
  }
  if (d.action === 'delete') {
    fs.renameSync(path.join(DIR.entries, `${ref}.json`), path.join(DIR.deleted, `${ref}.json`)); entries.delete(ref);
    return { ok: true };
  }
  return nope('Unknown request.');
};

/* ── web ── */
const SAFE = {
  'X-Content-Type-Options': 'nosniff', 'Referrer-Policy': 'no-referrer', 'X-Frame-Options': 'DENY', 'Permissions-Policy': 'camera=(), microphone=(), geolocation=()',
  'Content-Security-Policy': "default-src 'none'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; img-src 'self' data: blob: https:; font-src data:; connect-src 'self'; form-action 'self'; base-uri 'none'; frame-ancestors 'none'"
};
const LIMIT = 13e6;
const body = req => new Promise((done, fail) => {
  const a = []; let n = 0;
  req.on('data', c => { n += c.length; if (n > LIMIT) { fail(Object.assign(Error('Those pictures are too big. Please choose smaller ones.'), { friendly: true, code: 413 })); req.pause(); } else a.push(c); });
  req.on('end', () => done(Buffer.concat(a).toString('utf8'))); req.on('error', fail);
});
const server = http.createServer(async (req, res) => {
  let cookie = {};
  const send = (code, o) => { res.writeHead(code, { ...SAFE, ...cookie, 'Content-Type': 'application/json; charset=utf-8', 'Cache-Control': 'no-store', ...(code === 413 ? { Connection: 'close' } : {}) }); res.end(JSON.stringify(o)); };
  try {
    const url = req.url.split('?')[0].replace(/(.)\/$/, '$1');
    if (req.method === 'POST' && url === '/api') {
      /* the web server in front adds the visitor's address last */
      const ip = String(req.headers['x-forwarded-for'] || '').split(',').pop().trim() || req.socket.remoteAddress;
      if (over(`all ${ip}`, 1500, 15)) return send(429, { ok: false, error: 'Too many requests. Wait a few minutes.' });
      let d; const raw = await body(req);
      try { d = JSON.parse(raw); } catch { nope('Something was missing. Check your answers and send again.'); }
      if (!d || typeof d !== 'object') nope('Something was missing. Check your answers and send again.');
      /* the player's sign-in lives in a cookie that the page itself can't read */
      const who = { ip, token: (/(?:^|;\s*)spl=([0-9a-f]{64})/.exec(req.headers.cookie || '') || [])[1] || '' };
      const local = /^(127\.0\.0\.1|localhost)(:|$)/.test(req.headers.host || '');
      const stamp = () => { if (who.fresh !== undefined) cookie = { 'Set-Cookie': `${COOKIE}=${who.fresh}; Path=/api; HttpOnly; SameSite=Strict; Max-Age=${who.fresh ? 172800 : 0}${local ? '' : '; Secure'}` }; };
      if (d.action && Object.hasOwn(PLAYER, d.action)) { const out = await PLAYER[d.action](d, who); stamp(); return send(200, out); }
      if (d.action) return send(200, await admin(d, ip));
      if (over(`new ${ip}`, 120, 60)) nope('Too many registrations from this connection. Try again in an hour.');
      return send(200, await register(d, who));
    }
    if (req.method !== 'GET' && req.method !== 'HEAD') return send(405, { ok: false });
    if (url === '/health') return send(200, { ok: true });
    const p = PAGES[url === '/index.html' ? '/' : url === '/admin.html' ? '/admin' : url];
    if (!p) { res.writeHead(404, { ...SAFE, 'Content-Type': 'text/plain; charset=utf-8' }); return res.end('Page not found'); }
    const head = { ...SAFE, 'Content-Type': 'text/html; charset=utf-8', 'Cache-Control': 'no-cache', ETag: p.tag, Vary: 'Accept-Encoding', ...(p === PAGES['/admin'] ? { 'X-Robots-Tag': 'noindex, nofollow' } : {}) };
    if ((req.headers['if-none-match'] || '').includes(p.tag)) { res.writeHead(304, head); return res.end(); }
    const gz = /\bgzip\b/.test(req.headers['accept-encoding'] || ''), out = gz ? p.gz : p.body;
    res.writeHead(200, { ...head, 'Content-Length': out.length, ...(gz ? { 'Content-Encoding': 'gzip' } : {}) });
    res.end(req.method === 'HEAD' ? undefined : out);
  } catch (e) {
    if (!e.friendly) console.error(e);
    if (!res.headersSent) send(e.code === 413 ? 413 : 200, { ok: false, ...(e.reverify ? { reverify: true } : {}), error: e.friendly ? e.message : 'We couldn’t save it just now. Please send again in a minute.' });
  }
});
server.requestTimeout = 180000;
server.listen(PORT, HOST, () => console.log(`SPL registration is running on http://${HOST}:${PORT} with ${entries.size} registrations`));
for (const s of ['SIGTERM', 'SIGINT']) process.on(s, () => { server.close(() => process.exit(0)); setTimeout(() => process.exit(0), 4000).unref(); });
