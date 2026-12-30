/**
 * SPL Season 4 registrations: saves each entry to a Google Sheet and
 * its pictures to a private Drive folder. Setup steps are in README.md.
 */
const HEAD = ['Reg. no.', 'Received', 'Name', 'Date of birth', 'Age at cut-off', 'Address', 'Category', 'Student?',
  'Class / qualification', 'WhatsApp', 'Phone', 'Specialisation', 'Lunch', 'Fee due (₹)', 'Photo', 'Payment proof', 'Payment checked', 'Admin note', 'Entry id'];
// Keep these the same as ageRules in index.html. on: null = cut-off not decided, so a year either side is let through.
const AGE_RULES = { General: { min: 13, max: 22, on: [2026, 8, 1] }, Toddler: { min: 0, max: 12, on: null } };
const ONE_DAY = 100;
const FEES = { Domestic: { noFood: 300, twoDays: 450 }, Toddler: { noFood: 200, twoDays: 350 }, Overseas: { twoDays: 500 } };
const LUNCH = { two: '2 days', one: '1 day', none: 'No food', '': 'Not answered' };

/** Run this once from the editor. It makes the Sheet and folder and logs their links. */
function setup() {
  const p = PropertiesService.getScriptProperties();
  if (!p.getProperty('sheet')) {
    const ss = SpreadsheetApp.create('SPL Season 4 registrations');
    const sh = ss.getSheets()[0].setName('Registrations');
    sh.getRange(1, 1, sh.getMaxRows(), HEAD.length).setNumberFormat('@');
    sh.appendRow(HEAD);
    sh.setFrozenRows(1);
    sh.getRange(1, 1, 1, HEAD.length).setFontWeight('bold').setBackground('#0b4f14').setFontColor('#ffffff');
    p.setProperty('sheet', ss.getId());
  }
  if (!p.getProperty('folder')) p.setProperty('folder', DriveApp.createFolder('SPL Season 4 uploads').getId());
  addNoteColumn();
  Logger.log('Sheet: ' + SpreadsheetApp.openById(p.getProperty('sheet')).getUrl());
  Logger.log('Folder: ' + DriveApp.getFolderById(p.getProperty('folder')).getUrl());
  if (!p.getProperty('adminHash')) newAdminPassword();
}

/** Run this any time to get a new admin password. The old one stops working and everyone is signed out. */
function newAdminPassword() {
  const abc = 'abcdefghjkmnpqrstuvwxyz23456789', p = PropertiesService.getScriptProperties();
  const bytes = Utilities.computeDigest(Utilities.DigestAlgorithm.SHA_512, Utilities.getUuid() + Utilities.getUuid() + Utilities.getUuid());
  const pass = bytes.slice(0, 20).map(function (b, i) { return (i && i % 5 === 0 ? '-' : '') + abc[(b + 256) % abc.length]; }).join('');
  const salt = Utilities.getUuid();
  p.setProperties({ adminSalt: salt, adminHash: hash(pass, salt), adminRound: Utilities.getUuid() });
  Logger.log('Admin password (shown only now, keep it safe): ' + pass);
}

/** Sheets made before the admin page existed get the extra column. */
function addNoteColumn() {
  const sh = sheet(), h = sh.getRange(1, 1, 1, sh.getLastColumn()).getDisplayValues()[0], at = h.indexOf('Entry id') + 1;
  if (h.indexOf('Admin note') >= 0 || !at) return;
  sh.insertColumnBefore(at);
  sh.getRange(1, at).setValue('Admin note');
}

function sheet() {
  return SpreadsheetApp.openById(PropertiesService.getScriptProperties().getProperty('sheet')).getSheetByName('Registrations');
}

function doGet() { return reply({ ok: true, about: 'SPL Season 4 registration is connected.' }); }

function doPost(e) {
  let d;
  try {
    d = JSON.parse(e.postData.contents);
    if (d && d.action) return reply(admin(d));
    d = check(d);
  }
  catch (err) { return reply({ ok: false, error: err.friendly || 'Something was missing. Check your answers and send again.' }); }

  const lock = LockService.getScriptLock();
  try {
    lock.waitLock(30000);
    const p = PropertiesService.getScriptProperties();
    const sh = sheet();
    const rows = sh.getLastRow() - 1;

    // Pressing send twice, or a retry after a weak connection, must not add a second entry.
    const old = rows > 0 ? sh.getRange(2, 1, rows, HEAD.length).getDisplayValues() : [];
    const same = old.filter(function (r) { return r[HEAD.length - 1] === d.id; })[0];
    if (same) return reply({ ok: true, ref: same[0] });

    const last = old.reduce(function (m, r) { return Math.max(m, Number(String(r[0]).replace('SPL4-', '')) || 0); }, 0);
    const ref = 'SPL4-' + String(last + 1).padStart(3, '0');
    const folder = DriveApp.getFolderById(p.getProperty('folder'));
    const save = function (pic, kind) {
      return folder.createFile(Utilities.newBlob(Utilities.base64Decode(pic), 'image/jpeg', ref + ' ' + kind + ' ' + d.name.replace(/[\\\/:*?"<>|]/g, '') + '.jpg')).getUrl();
    };
    const row = [ref, Utilities.formatDate(new Date(), 'Asia/Kolkata', 'yyyy-MM-dd HH:mm'), d.name, d.dob, String(d.age), d.address, d.category,
      d.student ? 'Yes' : 'No', d.education, d.whatsapp, d.phone, d.specialisation, LUNCH[d.food], String(d.fee),
      save(d.photo, 'photo'), save(d.payment, 'payment'), '', '', d.id];
    sh.getRange(sh.getLastRow() + 1, 1, 1, HEAD.length).setNumberFormat('@').setValues([row.map(plain)]);
    SpreadsheetApp.flush();
    return reply({ ok: true, ref: ref });
  } catch (err) {
    console.error(err);
    return reply({ ok: false, error: 'We couldn’t save it just now. Please send again in a minute.' });
  } finally { lock.releaseLock(); }
}

/* ── Admin page: every request except sign-in needs a token that only the password gives ── */
const STATUS = ['', 'Verified', 'Problem'];

function hash(text, salt) {
  return Utilities.base64Encode(Utilities.computeDigest(Utilities.DigestAlgorithm.SHA_256, salt + '|' + text));
}

function admin(d) {
  try {
    const p = PropertiesService.getScriptProperties(), cache = CacheService.getScriptCache(), round = p.getProperty('adminRound');
    if (d.action === 'login') {
      const want = p.getProperty('adminHash');
      if (!want || hash(String(d.password || '').trim().slice(0, 100), p.getProperty('adminSalt')) !== want) {
        Utilities.sleep(1500);
        return { ok: false, error: want ? 'That password isn’t right.' : 'Run setup in Apps Script first.' };
      }
      const token = Utilities.getUuid() + Utilities.getUuid();
      cache.put('admin:' + token, round, 21600); // six hours
      return { ok: true, token: token };
    }
    const token = String(d.token || '');
    if (!/^[\w-]{60,80}$/.test(token) || !round || cache.get('admin:' + token) !== round) return { ok: false, signin: true, error: 'Please sign in again.' };
    if (d.action === 'logout') { cache.remove('admin:' + token); return { ok: true }; }

    const col = function (n) { return HEAD.indexOf(n); }, sh = sheet(), count = sh.getLastRow() - 1;
    const rows = count > 0 ? sh.getRange(2, 1, count, HEAD.length).getDisplayValues() : [];
    if (d.action === 'list') {
      return { ok: true, sheet: SpreadsheetApp.openById(p.getProperty('sheet')).getUrl(), rows: rows.filter(function (r) { return r[0]; }).map(function (r) {
        return { ref: r[0], received: r[1], name: r[2], dob: r[3], age: r[4], address: r[5], category: r[6], student: r[7] === 'Yes', education: r[8],
          whatsapp: r[9], phone: r[10], specialisation: r[11], lunch: r[12], fee: Number(r[13]) || 0, status: r[col('Payment checked')], note: r[col('Admin note')] };
      }) };
    }

    const i = rows.map(function (r) { return r[0]; }).indexOf(String(d.ref || ''));
    if (i < 0 || !d.ref) return { ok: false, error: 'That registration is no longer in the Sheet. Press Refresh.' };
    if (d.action === 'pictures') {
      const pic = function (name) {
        const id = /[-\w]{25,}/.exec(rows[i][col(name)]);
        try { return id ? 'data:image/jpeg;base64,' + Utilities.base64Encode(DriveApp.getFileById(id[0]).getBlob().getBytes()) : ''; } catch (err) { return ''; }
      };
      return { ok: true, photo: pic('Photo'), payment: pic('Payment proof') };
    }
    if (d.action === 'status') {
      if (STATUS.indexOf(d.status) < 0) return { ok: false, error: 'Unknown status.' };
      const lock = LockService.getScriptLock();
      lock.waitLock(20000);
      try {
        // Look the row up again: someone may have sorted the Sheet since.
        const refs = sh.getRange(2, 1, sh.getLastRow() - 1, 1).getDisplayValues().map(function (r) { return r[0]; }), at = refs.indexOf(String(d.ref));
        if (at < 0) return { ok: false, error: 'That registration is no longer in the Sheet. Press Refresh.' };
        sh.getRange(at + 2, col('Payment checked') + 1, 1, 2).setValues([[d.status, plain(String(d.note || '').trim().slice(0, 300))]]);
        SpreadsheetApp.flush();
      } finally { lock.releaseLock(); }
      return { ok: true };
    }
    return { ok: false, error: 'Unknown request.' };
  } catch (err) {
    console.error(err);
    return { ok: false, error: 'Google didn’t answer. Try again in a minute.' };
  }
}

/** Checks everything again here, since a web page can be bypassed. */
function check(d) {
  const no = function (m) { const x = new Error(m); x.friendly = m; throw x; };
  const text = function (v, max) { return String(v == null ? '' : v).trim().slice(0, max); };
  const o = { id: text(d.id, 60), name: text(d.name, 80), address: text(d.address, 300), student: !!d.student, education: text(d.education, 80),
    whatsapp: text(d.whatsapp, 10), phone: text(d.phone, 10), category: text(d.category, 20), food: LUNCH.hasOwnProperty(d.food) ? d.food : '',
    specialisation: (Array.isArray(d.specialisation) ? d.specialisation : []).slice(0, 40).map(function (t) { return text(t, 80); }).filter(String).join(', ') };
  if (!o.id) no('Please reload the page and try again.');
  if (o.name.length < 2) no('Please add your name.');
  if (o.address.length < 5) no('Please add your address.');
  if (!FEES.hasOwnProperty(o.category)) no('Please pick your category.');
  const f = FEES[o.category];
  if (!f.noFood) o.food = 'two'; // lunch is always included here
  o.fee = o.food === 'two' ? f.twoDays : f.noFood + (o.food === 'one' ? ONE_DAY : 0);
  if (!o.education) no('Please add your class or qualification.');
  if (!/^[6-9]\d{9}$/.test(o.whatsapp) || !/^[6-9]\d{9}$/.test(o.phone)) no('Please check your phone numbers.');
  if (!o.specialisation) no('Please add a specialisation.');
  const m = /^(\d{4})-(\d\d)-(\d\d)$/.exec(d.dob || '');
  if (!m || new Date(Date.UTC(+m[1], m[2] - 1, +m[3])).getUTCMonth() !== m[2] - 1) no('Please check your date of birth.');
  o.dob = m[0];
  if (o.dob > new Date().toISOString().slice(0, 10)) no('Please check your date of birth.');
  const rule = AGE_RULES[o.category === 'Toddler' ? 'Toddler' : 'General'], on = rule.on || AGE_RULES.General.on, slack = rule.on ? 0 : 1;
  const age = on[0] - m[1] - (on[1] < +m[2] || (on[1] === +m[2] && on[2] < +m[3]) ? 1 : 0);
  if (age < rule.min - slack || age > rule.max + slack) no('This date of birth is outside the age limit for this category.');
  o.age = rule.on ? age : '';
  ['photo', 'payment'].forEach(function (k) {
    const g = /^data:image\/jpeg;base64,([A-Za-z0-9+\/=]+)$/.exec(d[k] || '');
    if (!g || g[1].length > 6000000) no(k === 'photo' ? 'Please add your photo again.' : 'Please add your payment screenshot again.');
    o[k] = g[1];
  });
  return o;
}

/** Keeps typed text from running as a spreadsheet formula. */
function plain(v) { return /^[=+\-@\t\r]/.test(v) ? "'" + v : v; }

function reply(o) { return ContentService.createTextOutput(JSON.stringify(o)).setMimeType(ContentService.MimeType.JSON); }
