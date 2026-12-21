// Tweet analiz sayfası: metin veya x.com linki -> model sınıfı, olasılıklar, kullanıcıya özel geçmiş.
const TWEET_URL_RE = /^(?:https?:\/\/)?(?:www\.|mobile\.)?(?:x|twitter)\.com\/[A-Za-z0-9_]{1,15}\/status(?:es)?\/\d+/i;
let historyItems = [];
const explainCache = new Map();   // analiz id -> /explain yanıtı (aynı metin her seferinde aynı sonucu verir)

document.addEventListener('DOMContentLoaded', async () => {
    const user = await loadUser();
    if (!user) { window.location.href = 'index.html'; return; }

    const input = document.getElementById('analyze-input');
    const btn = document.getElementById('analyze-btn');
    const kind = document.getElementById('input-kind');

    const sync = () => {
        const v = input.value.trim();
        btn.disabled = v.length === 0;
        const isLink = TWEET_URL_RE.test(v);
        kind.innerHTML = isLink
            ? '<span class="material-icons">link</span>x.com linki · metin X\'ten alınacak'
            : `<span class="material-icons">notes</span>Metin${v ? ` · ${v.length}/2000` : ''}`;
    };
    input.addEventListener('input', sync);
    input.addEventListener('keydown', (e) => {
        if (e.key === 'Enter' && (e.metaKey || e.ctrlKey)) { e.preventDefault(); runAnalysis(); }
    });
    document.querySelectorAll('[data-example]').forEach(chip => chip.addEventListener('click', () => {
        input.value = chip.dataset.example; sync(); runAnalysis();
    }));

    document.getElementById('class-legend').innerHTML = LABEL_ORDER.map(l => `
        <div class="lens-row"><span class="dot" style="background:var(--c-${l})"></span>
            <span class="name">${MODERATION_LABELS[l].name}</span>
            <span class="val">${l.startsWith('tck') ? 'hakaret' : ''}</span></div>`).join('');

    // ?q= ile gelindiyse doğrudan analiz et
    const q = new URLSearchParams(location.search).get('q');
    if (q) { input.value = q; sync(); runAnalysis(); }
    sync();
    input.focus();
    loadHistory();
});

async function runAnalysis() {
    const input = document.getElementById('analyze-input');
    const btn = document.getElementById('analyze-btn');
    const err = document.getElementById('analyze-error');
    const out = document.getElementById('analysis-result');
    const value = input.value.trim();
    if (!value) return;

    err.style.display = 'none';
    btn.disabled = true;
    btn.textContent = TWEET_URL_RE.test(value) ? 'Tweet alınıyor…' : 'Analiz ediliyor…';
    out.innerHTML = `<div class="lens"><div class="skeleton" style="border:0;padding:0"><div style="flex:1">
        <i class="sk-l" style="width:45%;height:22px"></i><i class="sk-l" style="width:70%"></i><i class="sk-l" style="width:100%;height:12px;margin-top:16px"></i></div></div></div>`;

    try {
        const r = await analysisRequest('/analysis', { input: value });
        renderLens(r);
        loadHistory();
    } catch (e) {
        out.innerHTML = '';
        err.innerHTML = `<span class="material-icons">error</span><span>${escapeHtml(e.message)}</span>`;
        err.style.display = 'flex';
    } finally {
        btn.disabled = false;
        btn.textContent = 'Analiz et';
    }
}

function verdictLine(r) {
    if (r.offensive) return 'Hakaret içeriyor: ' + (r.label === 'tck106_tehdit' ? 'bir kişiye yönelik tehdit.' :
        r.label === 'tck216_asagilama' ? 'bir grubu aşağılıyor.' : 'bir kişiye sövüyor.');
    if (r.label === 'hedefsiz_kufur') return 'Küfür var ama bir kişiyi hedeflemiyor; hakaret sayılmaz.';
    return 'Hakaret ya da küfür bulunmadı.';
}

function renderLens(r) {
    const out = document.getElementById('analysis-result');
    const rows = LABEL_ORDER.slice().sort((a, b) => (r.probs[b] || 0) - (r.probs[a] || 0));
    const lowConf = r.score != null && r.score < MIN_CONFIDENCE;
    const source = r.sourceUrl
        ? `<span>${r.authorName ? escapeHtml(r.authorName) + ' · ' : ''}x.com</span><a href="${escapeHtml(r.sourceUrl)}" target="_blank" rel="noopener">Tweet'i aç</a>`
        : `<span>Yapıştırılan metin</span>`;

    out.innerHTML = `
        <article class="lens" data-label="${r.label}">
            <div class="lens-head">
                <div>
                    <div class="lens-verdict">${escapeHtml(r.labelName)}</div>
                    <div class="lens-sub">${verdictLine(r)}</div>
                </div>
                <div class="lens-pct">${pct(r.score)}<small>güven</small></div>
            </div>
            <div class="lens-quote">${escapeHtml(r.text)}<div class="src">${source}</div></div>
            <div class="lens-bar" role="img" aria-label="Sınıf olasılıkları">${lensBarHtml(r.probs)}</div>
            <div class="lens-rows">
                ${rows.map((l, i) => `
                    <div class="lens-row${i === 0 ? ' top' : ''}">
                        <span class="dot" style="background:var(--c-${l})"></span>
                        <span class="name">${MODERATION_LABELS[l].name}</span>
                        <span class="val">${pct(r.probs[l])}</span>
                    </div>`).join('')}
            </div>
            ${lowConf ? `<div class="lens-note" style="color:var(--orange)"><span class="material-icons">help</span><span>Model bu metinde emin değil (güven %${Math.round(MIN_CONFIDENCE * 100)} altında). Platformda bu tweet uyarı vermeden yayınlanırdı.</span></div>` : ''}
            ${r.label === 'tck216_asagilama' ? `<div class="lens-note"><span class="material-icons">info</span><span>Aşağılama sınıfında modelin başarısı daha düşüktür (F1 0,46).</span></div>` : ''}
            ${r.id != null ? `<div class="lens-explain" id="lens-explain">${explainButtonHtml(r.id)}</div>` : ''}
            <div class="lens-note"><span class="material-icons">gavel</span><span>${MODERATION_DISCLAIMER}</span></div>
        </article>`;
    fillLensBars(out);
    if (r.id != null && explainCache.has(r.id)) renderExplanation(explainCache.get(r.id));
}

// --- Kelime katkıları (SHAP, moderation/app.py /explain) ---
function explainButtonHtml(id) {
    return `<button type="button" class="chip explain-btn" onclick="explainAnalysis(${id})">
        <span class="material-icons">psychology</span>Neden bu sonuç?</button>`;
}

async function explainAnalysis(id) {
    const box = document.getElementById('lens-explain');
    if (!box) return;
    box.innerHTML = `<div class="explain-wait"><span class="explain-spin" aria-hidden="true"></span>
        <span>Kelime katkıları hesaplanıyor. Model metni yüzlerce kez maskeleyerek dener, 10–60 sn sürebilir.</span></div>`;
    try {
        const e = await analysisRequest(`/analysis/${id}/explain`, {});
        explainCache.set(id, e);
        if (document.getElementById('lens-explain') === box) renderExplanation(e);
    } catch (err) {
        box.innerHTML = `<div class="form-error" style="margin:0"><span class="material-icons">error</span><span>${escapeHtml(err.message)}</span></div>
            ${explainButtonHtml(id)}`;
    }
}

function renderExplanation(e) {
    const box = document.getElementById('lens-explain');
    if (!box) return;
    const words = e.words || [];
    const max = Math.max(...words.map(w => Math.abs(w.value)), 1e-6);
    const sign = (v) => (v >= 0 ? '+' : '−') + Math.abs(v).toFixed(3).replace('.', ',');
    const top = words.filter(w => w.value > 0).sort((a, b) => b.value - a.value).slice(0, 3);
    const label = e.explained_label_name || e.explained_label;
    box.innerHTML = `
        <div class="explain-head"><span class="material-icons">psychology</span>Kelime katkıları · ${escapeHtml(label)}</div>
        <div class="explain-text">${words.map(w => {
            const a = Math.round(Math.min(Math.abs(w.value) / max, 1) * 70);
            const cls = w.value >= 0 ? 'pos' : 'neg';
            return `<span class="xw ${cls}" style="--a:${a}%" title="${escapeHtml(w.word)}: ${sign(w.value)}">${escapeHtml(w.word)}</span>`;
        }).join(' ')}</div>
        ${top.length ? `<div class="explain-top">En etkili: ${top.map(w => `<b>${escapeHtml(w.word)}</b> ${sign(w.value)}`).join(' · ')}</div>` : ''}
        <div class="explain-legend">
            <span><i class="xw pos" style="--a:60%"></i>“${escapeHtml(label)}” olasılığını artırır</span>
            <span><i class="xw neg" style="--a:60%"></i>azaltır</span>
        </div>
        <div class="lens-note" style="margin-top:8px"><span class="material-icons">info</span><span>SHAP (Partition). Model metni temizlenmiş hâliyle görür: küçük harf, @username, emojiler yazıya çevrilmiş. Değerlerin toplamı başlangıç değeriyle (${pct(e.base_value)}) birlikte güveni (${pct(e.score)}) verir.</span></div>`;
}

async function loadHistory() {
    const list = document.getElementById('analysis-history');
    const items = await apiCall('/analysis/history?limit=50');
    historyItems = items || [];
    document.getElementById('history-count').textContent = historyItems.length ? `${historyItems.length} analiz` : '';
    if (!historyItems.length) {
        list.innerHTML = `<div class="empty-state" style="padding:32px 24px 48px">
            <span class="material-icons">history</span>
            <p>Henüz analiz yok. Yukarıya bir tweet yapıştırın ya da bir örneğe dokunun; sonuçlar burada yalnızca size görünür.</p></div>`;
        return;
    }
    list.innerHTML = historyItems.map((h, i) => `
        <div class="history-item" onclick="showHistory(${i})">
            <div class="h-body">
                <div class="h-text">${escapeHtml(h.text)}</div>
                <div class="h-meta">
                    ${moderationBadge({ moderationLabel: h.label, moderationScore: h.score }).replace('mod-badges', 'mod-badges h-badge')}
                    <span>${formatTime(h.createdAt)}</span>
                    ${h.sourceUrl ? `<span class="material-icons" style="font-size:14px" title="x.com linkinden">link</span>` : ''}
                </div>
            </div>
            <button class="icon-btn" title="Geçmişten sil" aria-label="Geçmişten sil" onclick="event.stopPropagation(); deleteHistory(${h.id})">
                <span class="material-icons" style="font-size:18px">delete</span>
            </button>
        </div>`).join('');
}

function showHistory(i) {
    renderLens(historyItems[i]);
    document.getElementById('analysis-result').scrollIntoView({ behavior: 'smooth', block: 'nearest' });
}

async function deleteHistory(id) {
    const res = await fetch(`${API_URL}/analysis/${id}`, { method: 'DELETE', credentials: 'include' }).catch(() => null);
    if (res && res.ok) { showToast('Analiz geçmişten silindi'); loadHistory(); }
    else showToast('Silinemedi, tekrar deneyin');
}
