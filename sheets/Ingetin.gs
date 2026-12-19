/**
 * Ingetin: read-only JSON feed of this spreadsheet's monthly expense sheets.
 *
 * Setup (once):
 *   1. Extensions > Apps Script, paste this file, save.
 *   2. Run `buatKunci` once (allow the permission prompt). Copy the key from the log.
 *   3. Deploy > New deployment > Web app. Execute as: Me. Who has access: Anyone.
 *      Copy the /exec URL.
 *   4. In Ingetin > Keuangan, paste the URL and the key.
 *
 * Without the right key the feed answers only {"error":"unauthorized"}. To revoke access,
 * run `buatKunci` again: the old key stops working at once.
 */

const SKIP_SHEETS = ['Base'];
const MONTHS = { jan: 1, feb: 2, mar: 3, apr: 4, mei: 5, may: 5, jun: 6, jul: 7, aug: 8, agu: 8, ags: 8,
  sep: 9, okt: 10, oct: 10, nov: 11, des: 12, dec: 12 };

function buatKunci() {
  const key = Utilities.getUuid().replace(/-/g, '');
  PropertiesService.getScriptProperties().setProperty('KEY', key);
  Logger.log('Kunci Ingetin: ' + key);
}

function doGet(e) {
  const key = PropertiesService.getScriptProperties().getProperty('KEY');
  if (!key || !e || !e.parameter || e.parameter.key !== key) return json({ error: 'unauthorized' });
  const ss = SpreadsheetApp.getActiveSpreadsheet();
  const tz = ss.getSpreadsheetTimeZone();
  const months = [];
  ss.getSheets().forEach(function (sh) {
    if (SKIP_SHEETS.indexOf(sh.getName()) >= 0) return;
    const m = readSheet(sh, tz);
    if (m) months.push(m);
  });
  return json({ v: 1, name: ss.getName(), generatedAt: new Date().toISOString(), months: months });
}

function readSheet(sh, tz) {
  const values = sh.getDataRange().getValues();
  if (values.length < 2) return null;
  const head = values[0].map(function (h) { return String(h).trim().toLowerCase(); });
  const col = function (name) { return head.indexOf(name); };
  const c = { name: col('nama'), qty: col('jumlah'), price: col('harga'), disc: col('discount'),
    sub: col('subtotal harga'), type: col('type'), date: col('tanggal') };
  if (c.name < 0 || (c.price < 0 && c.sub < 0)) return null;

  const rows = [];
  const monthVotes = {};
  for (let r = 1; r < values.length; r++) {
    const v = values[r];
    const name = String(v[c.name] || '').trim();
    if (!name) continue;
    const qty = num(v[c.qty], 1), price = num(v[c.price], 0), disc = num(v[c.disc], 0);
    const sub = c.sub >= 0 && typeof v[c.sub] === 'number' ? v[c.sub] : qty * price - disc;
    let date = '';
    if (c.date >= 0 && v[c.date] instanceof Date) {
      date = Utilities.formatDate(v[c.date], tz, 'yyyy-MM-dd');
      const ym = date.substring(0, 7);
      monthVotes[ym] = (monthVotes[ym] || 0) + 1;
    }
    rows.push([name, qty, price, disc, Math.round(sub), c.type >= 0 ? String(v[c.type] || '').trim() : '', date]);
  }
  if (!rows.length) return null;

  let ym = monthFromTitle(sh.getName());
  if (!ym) {
    const best = Object.keys(monthVotes).sort(function (a, b) { return monthVotes[b] - monthVotes[a]; })[0];
    if (!best) return null;
    ym = best;
  }
  return { sheet: sh.getName(), ym: ym, limits: readLimits(values), rows: rows };
}

/** "Okt 2026", "Febuary 2025", "Desember 2024" -> "2026-10" etc. */
function monthFromTitle(title) {
  const m = String(title).toLowerCase().match(/([a-z]+)\D*(\d{4})/);
  if (!m) return null;
  const month = MONTHS[m[1].substring(0, 3)];
  return month ? m[2] + '-' + (month < 10 ? '0' : '') + month : null;
}

/** The "Max | Current | Type | Status" block: max in the "Max" column, type two columns right. */
function readLimits(values) {
  for (let r = 0; r < values.length; r++) {
    for (let k = 0; k < values[r].length; k++) {
      if (String(values[r][k]).trim() !== 'Max') continue;
      const out = [];
      for (let i = r + 1; i < values.length; i++) {
        const max = values[i][k], type = String(values[i][k + 2] || '').trim();
        if (typeof max !== 'number' || !type) break;
        out.push([type, Math.round(max)]);
      }
      return out;
    }
  }
  return [];
}

function num(x, fallback) { return typeof x === 'number' ? x : fallback; }

function json(obj) {
  return ContentService.createTextOutput(JSON.stringify(obj)).setMimeType(ContentService.MimeType.JSON);
}
