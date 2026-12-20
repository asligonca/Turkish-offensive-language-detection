// Admin > Toplu analiz: CSV/TXT dosyasını tarayıcıda ayrıştırır, metinleri 64'lük parçalar halinde
// POST /admin/analysis/batch ucuna gönderir. Sonuçlar veritabanına yazılmaz; CSV olarak indirilir.
const BATCH_CHUNK = 64;          // moderation/app.py /predict/batch üst sınırı
const BATCH_MAX_ROWS = 10000;

const batch = { header: [], rows: [], delimiter: ',', fileName: '', results: [], running: false, cancel: false, filter: 'all' };

document.addEventListener('DOMContentLoaded', () => {
    const zone = document.getElementById('batch-dropzone');
    const file = document.getElementById('batch-file');
    if (!zone) return;
    file.addEventListener('change', () => file.files[0] && readBatchFile(file.files[0]));
    ['dragenter', 'dragover'].forEach(ev => zone.addEventListener(ev, e => { e.preventDefault(); zone.classList.add('over'); }));
    ['dragleave', 'drop'].forEach(ev => zone.addEventListener(ev, e => { e.preventDefault(); zone.classList.remove('over'); }));
    zone.addEventListener('drop', e => e.dataTransfer.files[0] && readBatchFile(e.dataTransfer.files[0]));
    document.getElementById('batch-column').addEventListener('change', renderBatchPreview);
});

// ---------- Ayrıştırma (RFC 4180: tırnaklı alan, kaçışlı "" ve alan içi satır sonu) ----------
function detectDelimiter(text) {
    const firstLine = text.slice(0, text.search(/\r?\n/) === -1 ? text.length : text.search(/\r?\n/));
    const counts = { ',': 0, ';': 0, '\t': 0 };
    let q = false;
    for (const ch of firstLine) {
        if (ch === '"') q = !q;
        else if (!q && ch in counts) counts[ch]++;
    }
    return Object.entries(counts).sort((a, b) => b[1] - a[1])[0][1] > 0
        ? Object.entries(counts).sort((a, b) => b[1] - a[1])[0][0] : ',';
}

function parseCsv(text, d) {
    const rows = [];
    let row = [], field = '', q = false;
    for (let i = 0; i < text.length; i++) {
        const ch = text[i];
        if (q) {
            if (ch === '"') {
                if (text[i + 1] === '"') { field += '"'; i++; } else q = false;
            } else field += ch;
        } else if (ch === '"') q = true;
        else if (ch === d) { row.push(field); field = ''; }
        else if (ch === '\n' || ch === '\r') {
            if (ch === '\r' && text[i + 1] === '\n') i++;
            row.push(field); rows.push(row); row = []; field = '';
        } else field += ch;
    }
    if (field !== '' || row.length) { row.push(field); rows.push(row); }
    return rows.filter(r => r.some(c => c.trim() !== ''));
}

function readBatchFile(f) {
    hideBatchError();
    if (f.size > 20 * 1024 * 1024) return showBatchError('Dosya 20 MB\'tan büyük. Daha küçük parçalara bölün.');
    const reader = new FileReader();
    reader.onerror = () => showBatchError('Dosya okunamadı.');
    reader.onload = () => {
        const text = String(reader.result).replace(/^\uFEFF/, '');
        const isTxt = /\.txt$/i.test(f.name);
        if (isTxt) {
            batch.delimiter = ',';
            batch.header = ['metin'];
            batch.rows = text.split(/\r?\n/).filter(l => l.trim()).map(l => [l]);
        } else {
            batch.delimiter = /\.tsv$/i.test(f.name) ? '\t' : detectDelimiter(text);
            const all = parseCsv(text, batch.delimiter);
            if (all.length < 2) return showBatchError('Dosyada başlık satırından sonra veri bulunamadı.');
            batch.header = all[0].map((h, i) => h.trim() || `sütun_${i + 1}`);
            batch.rows = all.slice(1);
        }
        if (!batch.rows.length) return showBatchError('Dosyada analiz edilecek satır yok.');
        if (batch.rows.length > BATCH_MAX_ROWS) {
            showToast(`İlk ${BATCH_MAX_ROWS.toLocaleString('tr-TR')} satır alındı (dosyada ${batch.rows.length.toLocaleString('tr-TR')} satır var).`);
            batch.rows = batch.rows.slice(0, BATCH_MAX_ROWS);
        }
        batch.fileName = f.name;
        batch.results = [];
        document.getElementById('batch-results').style.display = 'none';
        document.getElementById('batch-progress').style.display = 'none';

        // metin sütununu tahmin et: adı uyan ya da ortalaması en uzun olan
        const byName = batch.header.findIndex(h => /^(text|metin|tweet|content|i̇?çerik|icerik|sentence|cümle)$/i.test(h.trim()));
        let guess = byName;
        if (guess < 0) {
            const avg = batch.header.map((_, i) => batch.rows.slice(0, 200).reduce((s, r) => s + (r[i] || '').length, 0));
            guess = avg.indexOf(Math.max(...avg));
        }
        document.getElementById('batch-column').innerHTML = batch.header
            .map((h, i) => `<option value="${i}" ${i === guess ? 'selected' : ''}>${escapeHtml(h)}</option>`).join('');
        document.getElementById('batch-file-info').textContent =
            `${f.name} · ${batch.rows.length.toLocaleString('tr-TR')} satır · ${batch.header.length} sütun`;
        document.getElementById('batch-config').style.display = 'block';
        renderBatchPreview();
    };
    reader.readAsText(f, 'utf-8');
}

function renderBatchPreview() {
    const col = +document.getElementById('batch-column').value;
    const samples = batch.rows.slice(0, 3).map(r => (r[col] || '').trim()).filter(Boolean);
    document.getElementById('batch-preview').innerHTML = samples.length
        ? 'Önizleme: ' + samples.map(s => `“${escapeHtml(s.length > 90 ? s.slice(0, 90) + '…' : s)}”`).join(' · ')
        : 'Seçilen sütunun ilk satırları boş. Başka bir sütun seçin.';
}

// ---------- Çalıştırma ----------
async function runBatch() {
    if (batch.running || !batch.rows.length) return;
    const col = +document.getElementById('batch-column').value;
    const texts = batch.rows.map(r => (r[col] || '').trim());
    batch.running = true; batch.cancel = false; batch.results = [];
    hideBatchError();
    document.getElementById('batch-run').disabled = true;
    document.getElementById('batch-cancel').style.display = '';
    document.getElementById('batch-progress').style.display = 'block';
    document.getElementById('batch-results').style.display = 'none';

    const started = performance.now();
    try {
        for (let i = 0; i < texts.length && !batch.cancel; i += BATCH_CHUNK) {
            const chunk = texts.slice(i, i + BATCH_CHUNK);
            const res = await analysisRequest('/admin/analysis/batch', { texts: chunk });
            res.forEach((r, j) => batch.results.push({ ...r, row: i + j }));
            const done = batch.results.length;
            const secs = (performance.now() - started) / 1000;
            const eta = done ? Math.round(secs / done * (texts.length - done)) : 0;
            document.getElementById('batch-progress-bar').style.width = (done / texts.length * 100) + '%';
            document.getElementById('batch-progress-text').textContent =
                `${done.toLocaleString('tr-TR')} / ${texts.length.toLocaleString('tr-TR')} satır · ${secs.toFixed(1).replace('.', ',')} sn` +
                (done < texts.length ? ` · kalan ~${eta} sn` : ' · tamamlandı');
        }
        if (batch.cancel) document.getElementById('batch-progress-text').textContent += ' · durduruldu';
    } catch (e) {
        showBatchError(`${e.message} ${batch.results.length ? `İlk ${batch.results.length} satırın sonucu aşağıda.` : ''}`);
    } finally {
        batch.running = false;
        document.getElementById('batch-run').disabled = false;
        document.getElementById('batch-cancel').style.display = 'none';
        if (batch.results.length) renderBatchResults();
    }
}

function cancelBatch() { batch.cancel = true; }

// ---------- Sonuçlar ----------
const BATCH_FILTERS = [
    ['all', 'Tümü', () => true],
    ['offensive', 'Hakaret', r => r.offensive],
    ['hedefsiz_kufur', 'Küfür', r => r.label === 'hedefsiz_kufur'],
    ['yok', 'Uygun', r => r.label === 'yok'],
    ['low', 'Düşük güven', r => r.score != null && r.score < MIN_CONFIDENCE],
];

function renderBatchResults() {
    const res = batch.results.filter(r => r.label);
    const total = res.length;
    const counts = Object.fromEntries(LABEL_ORDER.map(l => [l, res.filter(r => r.label === l).length]));
    const offensive = res.filter(r => r.offensive).length;
    const empty = batch.results.length - total;

    document.getElementById('batch-summary').innerHTML = `
        <div class="dist-card"><div class="n">${offensive.toLocaleString('tr-TR')}</div>
            <div class="p">Hakaret (TCK) · ${pct(total ? offensive / total : 0)}</div></div>` +
        LABEL_ORDER.map(l => `
        <div class="dist-card">
            <span class="mod-badge" data-label="${l}">${MODERATION_LABELS[l].name}</span>
            <div class="n" style="margin-top:6px">${counts[l].toLocaleString('tr-TR')}</div>
            <div class="p">${pct(total ? counts[l] / total : 0)}</div>
        </div>`).join('') +
        (empty ? `<div class="dist-card"><div class="n">${empty}</div><div class="p">Boş satır (atlandı)</div></div>` : '');

    const dist = Object.fromEntries(LABEL_ORDER.map(l => [l, total ? counts[l] / total : 0]));
    const bar = document.getElementById('batch-dist-bar');
    bar.innerHTML = lensBarHtml(dist);
    fillLensBars(bar.parentElement);

    document.getElementById('batch-filter').innerHTML = BATCH_FILTERS.map(([k, name, fn]) =>
        `<button class="${batch.filter === k ? 'active' : ''}" onclick="setBatchFilter('${k}')">${name} <span class="muted tabular">${batch.results.filter(r => r.label && fn(r)).length}</span></button>`).join('');

    const fn = BATCH_FILTERS.find(f => f[0] === batch.filter)[2];
    const shown = batch.results.filter(r => r.label && fn(r));
    const limit = 500;
    document.getElementById('batch-table').innerHTML = shown.length ? `
        <table>
            <thead><tr><th>Satır</th><th>Metin</th><th>Sınıf</th><th style="text-align:right">Güven</th></tr></thead>
            <tbody>${shown.slice(0, limit).map(r => `
                <tr>
                    <td class="muted">${r.row + 2}</td>
                    <td style="max-width:560px; white-space:pre-wrap; overflow-wrap:anywhere">${escapeHtml(r.text)}</td>
                    <td>${moderationBadge({ moderationLabel: r.label })}</td>
                    <td style="text-align:right">${pct(r.score)}</td>
                </tr>`).join('')}
            </tbody>
        </table>
        ${shown.length > limit ? `<p class="loading">İlk ${limit} satır gösteriliyor; tamamı (${shown.length.toLocaleString('tr-TR')}) CSV dosyasında.</p>` : ''}`
        : `<div class="loading">Bu filtrede satır yok.</div>`;

    document.getElementById('batch-disclaimer').textContent = MODERATION_DISCLAIMER;
    document.getElementById('batch-results').style.display = 'block';
}

function setBatchFilter(k) { batch.filter = k; renderBatchResults(); }

function downloadBatchCsv() {
    const d = batch.delimiter === '\t' ? '\t' : batch.delimiter;
    // Excel formül enjeksiyonuna karşı: = + - @ ile başlayan hücrelerin başına ' eklenir
    const cell = (v) => {
        let s = v == null ? '' : String(v);
        if (/^[=+\-@\t\r]/.test(s)) s = "'" + s;
        return /["\n\r]/.test(s) || s.includes(d) ? `"${s.replace(/"/g, '""')}"` : s;
    };
    const num = (v) => v == null ? '' : (d === ';' ? v.toFixed(4).replace('.', ',') : v.toFixed(4));
    const head = [...batch.header, 'model_sinif', 'model_sinif_adi', 'guven', 'hakaret', ...LABEL_ORDER.map(l => 'p_' + l)];
    const byRow = new Map(batch.results.map(r => [r.row, r]));
    const lines = [head.map(cell).join(d)];
    batch.rows.forEach((row, i) => {
        const r = byRow.get(i);
        if (!r) return;   // durdurulan analizde işlenmemiş satırlar yazılmaz
        const base = batch.header.map((_, c) => row[c] ?? '');
        lines.push([...base, r.label || '', r.label ? r.labelName : 'Boş', num(r.score),
            r.label ? (r.offensive ? 1 : 0) : '', ...LABEL_ORDER.map(l => num(r.probs && r.probs[l]))].map(cell).join(d));
    });
    const blob = new Blob(['\uFEFF' + lines.join('\r\n')], { type: 'text/csv;charset=utf-8' });
    const a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = batch.fileName.replace(/\.(csv|tsv|txt)$/i, '') + '_analiz.csv';
    a.click();
    setTimeout(() => URL.revokeObjectURL(a.href), 1000);
}

function showBatchError(msg) {
    const el = document.getElementById('batch-error');
    el.innerHTML = `<span class="material-icons">error</span><span>${escapeHtml(msg)}</span>`;
    el.style.display = 'flex';
}
function hideBatchError() { document.getElementById('batch-error').style.display = 'none'; }
