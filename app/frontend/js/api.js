const API_URL = 'http://localhost:8080';

const formatTime = (dateString) => {
    const date = new Date(dateString);
    const now = new Date();
    const diff = Math.max(0, Math.floor((now - date) / 1000));
    if (diff < 60) return `${diff} sn`;
    if (diff < 3600) return `${Math.floor(diff/60)} dk`;
    if (diff < 86400) return `${Math.floor(diff/3600)} sa`;
    return date.toLocaleDateString('tr-TR', { day: 'numeric', month: 'short' });
};

// HTML Escape Function (XSS Protection)
const escapeHtml = (text) => {
    if (!text) return '';
    const div = document.createElement('div');
    div.textContent = text;
    return div.innerHTML;
};


async function apiCall(endpoint, method = 'GET', body = null, isMultipart = false) {
    const options = {
        method,
        credentials: 'include', // session için gerekiyor
    };

    if (body) {
        if (isMultipart) {
            options.body = body;
        } else {
            options.headers = { 'Content-Type': 'application/json' };
            options.body = JSON.stringify(body);
        }
    }

    try {
        const res = await fetch(`${API_URL}${endpoint}`, options);
        if (res.status === 401) {
            window.location.href = 'index.html';
        }
        if (res.status === 403) {
            const msg = await res.clone().text();
            if (msg.includes('askıya')) { window.location.href = 'index.html?reason=suspended'; return null; }
        }
        if (!res.ok) throw new Error(await res.text());
        return await res.json().catch(() => ({}));
    } catch (err) {
        console.error("API Error:", err);
        return null;
    }
}

// Tweet/yanıt medyası: başarısızsa sunucunun mesajını gösterir ve null döner (tweet gönderilmez)
async function uploadMedia(formData) {
    const res = await fetch(`${API_URL}/media`, { method: 'POST', credentials: 'include', body: formData }).catch(() => null);
    if (!res) { showToast('Sunucuya ulaşılamadı.'); return null; }
    if (res.status === 401) { window.location.href = 'index.html'; return null; }
    if (!res.ok) { showToast((await res.text()) || 'Dosya yüklenemedi.'); return null; }
    return res.json();
}

async function loadUser() {
    const user = await apiCall('/users/me');
    if (user && user.id) {
        window.ME = user;
        // Sidebar güncelle
        document.querySelectorAll('.my-avatar').forEach(img => img.src = user.profileImageUrl || DEFAULT_AVATAR);
        document.querySelectorAll('.my-name').forEach(el => el.textContent = user.displayName || user.username);
        document.querySelectorAll('.my-username').forEach(el => el.textContent = `@${user.username}`);
        const adminLink = document.getElementById('admin-nav-link');
        if (adminLink && (user.isAdmin || user.admin)) adminLink.style.display = 'flex';
        return user;
    }
    return null;
}

document.addEventListener('DOMContentLoaded', () => {
    const searchInputs = document.querySelectorAll('.search-input');
    searchInputs.forEach(input => {
        input.addEventListener('keypress', (e) => {
            if (e.key === 'Enter') {
                const query = e.target.value.trim();
                if (query) window.location.href = `search.html?q=${encodeURIComponent(query)}`;
            }
        });
    });
});
// ===================== MODERASYON =====================
// Model sınıfları: moderation/app.py (ELECTRA)
const MODERATION_LABELS = {
    yok:              { name: 'Uygun',                     cls: 'mod-ok' },
    hedefsiz_kufur:   { name: 'Hedefsiz küfür',            cls: 'mod-warn' },
    tck125_sovme:     { name: 'Hakaret / sövme (TCK 125)', cls: 'mod-bad' },
    tck106_tehdit:    { name: 'Tehdit (TCK 106)',          cls: 'mod-bad' },
    tck216_asagilama: { name: 'Aşağılama (TCK 216)',       cls: 'mod-bad' },
};
const MODERATION_DISCLAIMER = 'Yapay zekâ modelinin tahminidir, hukuki bir değerlendirme değildir.';

// Tweet'in sınıf rozeti (+ onay bekliyor / kaldırıldı etiketi)
function moderationBadge(post) {
    let html = '';
    const info = MODERATION_LABELS[post.moderationLabel];
    if (info) {
        const pct = post.moderationScore != null ? ` · %${Math.round(post.moderationScore * 100)}` : '';
        html += `<span class="mod-badge ${info.cls}" data-label="${post.moderationLabel}" title="${MODERATION_DISCLAIMER}">${info.name}${pct}</span>`;
    }
    if (post.moderationStatus === 'PENDING') {
        html += `<span class="mod-badge mod-status" title="Yalnızca siz görüyorsunuz">Admin onayı bekliyor</span>`;
    } else if (post.moderationStatus === 'HIDDEN') {
        html += `<span class="mod-badge mod-status" title="Yalnızca siz görüyorsunuz">Kaldırıldı</span>`;
    }
    return html ? `<div class="mod-badges">${html}</div>` : '';
}

// Tweet metni: HTML kaçışlı, hassas içerik bulanık, altında sınıf rozeti
function tweetTextHtml(post, cls = 'tweet-text') {
    const text = escapeHtml(post.content);
    const body = post.sensitive
        ? `<div class="${cls} sensitive-blur" title="Hassas içerik: görmek için tıklayın"
                onclick="if (this.classList.contains('sensitive-blur')) { event.stopPropagation(); this.classList.remove('sensitive-blur'); }">${text}</div>`
        : `<div class="${cls}">${text}</div>`;
    // Tweet detayında Hakem'ın yanıtı zaten yanıtlar listesinde; kartı tekrar gösterme
    const badge = post.user && post.user.bot ? '' : moderationBadge(post);   // Hakem'ın kendi yanıtına sınıf rozeti koyma
    return body + badge + quotedCardHtml(post) + (cls === 'td-text' ? '' : botReplyHtml(post));
}

// ===================== Retweet / Alıntı =====================

// Alıntı tweet: alıntılanan tweet'in küçük kartı (tıklayınca o tweete gider)
function quotedCardHtml(post) {
    if (!post) return '';
    if (post.quoteUnavailable) {
        return '<div class="quote-card unavailable">Bu tweet artık mevcut değil.</div>';
    }
    const q = post.quotedPost;
    if (!q || !q.user) return '';
    const img = q.media && q.media.length && q.media[0].type === 'IMAGE'
        ? `<img class="quote-media" src="${API_URL}${q.media[0].url}" alt="">` : '';
    return `
        <div class="quote-card" onclick="event.stopPropagation(); window.location.href='tweet.html?id=${q.id}'">
            <div class="quote-head">
                <img src="${q.user.profileImageUrl || DEFAULT_AVATAR}" alt="">
                <strong>${escapeHtml(q.user.displayName || q.user.username)}</strong>${nameBadge(q.user)}
                <span>@${escapeHtml(q.user.username)} · ${formatTime(q.createdAt)}</span>
            </div>
            <div class="quote-text${q.sensitive ? ' sensitive-blur' : ''}">${escapeHtml(q.content)}</div>
            ${img}
        </div>`;
}

// Retweet edilmiş kart üstündeki "X retweetledi" satırı (kendi retweet'in ise "Retweetledin")
function retweetHeaderHtml(post) {
    const by = post && post.retweetedBy;
    if (!by) return '';
    const mine = window.ME && by.id === window.ME.id;
    return `<div class="retweet-header" onclick="event.stopPropagation(); window.location.href='profile.html?username=${encodeURIComponent(by.username)}'">
                <span class="material-icons">autorenew</span>
                <span>${mine ? 'Retweetledin' : escapeHtml(by.displayName || by.username) + ' retweetledi'}</span>
            </div>`;
}

function closeRetweetMenu() {
    document.querySelectorAll('.rt-menu').forEach(m => m.remove());
    document.removeEventListener('click', closeRetweetMenu, true);
}

// Retweet düğmesi: Twitter'daki gibi küçük menü (Retweetle / Retweeti geri al + Alıntıla)
function openRetweetMenu(postId, btn) {
    const wasOpen = btn.dataset.menuOpen === '1';
    closeRetweetMenu();
    document.querySelectorAll('[data-menu-open]').forEach(b => delete b.dataset.menuOpen);
    if (wasOpen) return;
    const retweeted = btn.classList.contains('retweeted');
    const menu = document.createElement('div');
    menu.className = 'rt-menu';
    menu.setAttribute('role', 'menu');
    menu.innerHTML = `
        <button role="menuitem" data-act="rt"><span class="material-icons">autorenew</span>${retweeted ? 'Retweeti geri al' : 'Retweetle'}</button>
        <button role="menuitem" data-act="quote"><span class="material-icons">edit_note</span>Alıntıla</button>`;
    document.body.appendChild(menu);
    const r = btn.getBoundingClientRect();
    const top = r.bottom + window.scrollY + 4;
    const left = Math.min(r.left + window.scrollX, window.scrollX + document.documentElement.clientWidth - menu.offsetWidth - 8);
    menu.style.top = `${top}px`;
    menu.style.left = `${Math.max(8, left)}px`;
    btn.dataset.menuOpen = '1';
    menu.addEventListener('click', async (e) => {
        e.stopPropagation();
        const act = e.target.closest('button')?.dataset.act;
        closeRetweetMenu();
        delete btn.dataset.menuOpen;
        if (act === 'rt') await doRetweet(postId);
        if (act === 'quote') openQuoteComposer(postId);
    });
    setTimeout(() => document.addEventListener('click', function outside(ev) {
        if (!menu.contains(ev.target)) { closeRetweetMenu(); delete btn.dataset.menuOpen; document.removeEventListener('click', outside, true); }
    }, true), 0);
    menu.querySelector('button').focus();
    menu.addEventListener('keydown', e => { if (e.key === 'Escape') { closeRetweetMenu(); delete btn.dataset.menuOpen; btn.focus(); } });
}

// Retweet aç/kapat; sayfadaki aynı tweet'in tüm kopyalarını günceller (akışta hem tweet hem retweet olabilir)
async function doRetweet(postId) {
    const res = await fetch(`${API_URL}/posts/${postId}/retweet`, { method: 'POST', credentials: 'include' }).catch(() => null);
    if (!res) { showToast('Sunucuya ulaşılamadı.'); return null; }
    if (res.status === 401) { window.location.href = 'index.html'; return null; }
    if (!res.ok) { showToast((await res.text()) || 'Retweet yapılamadı'); return null; }
    const data = await res.json();
    document.querySelectorAll(`.action-btn.rt[onclick*="openRetweetMenu(${postId},"]`).forEach(b => {
        b.classList.toggle('retweeted', !!data.retweeted);
        const spans = [...b.querySelectorAll('span')].filter(x => !x.classList.contains('material-icons'));
        if (spans.length) spans[spans.length - 1].textContent = data.retweetCount || 0;
    });
    showToast(data.retweeted ? 'Retweetlendi' : 'Retweet geri alındı');
    if (typeof window.onRetweetChanged === 'function') window.onRetweetChanged(postId, data);
    return data;
}

// Alıntı tweet penceresi
async function openQuoteComposer(postId) {
    const post = await apiCall(`/posts/${postId}`);
    if (!post) { showToast('Tweet bulunamadı'); return; }
    document.getElementById('quote-modal')?.remove();
    const wrap = document.createElement('div');
    wrap.id = 'quote-modal';
    wrap.className = 'mod-modal';
    wrap.innerHTML = `
        <div class="mod-modal-box quote-box" role="dialog" aria-modal="true" aria-labelledby="quote-title">
            <div class="quote-box-head">
                <button class="quote-close" aria-label="Kapat"><span class="material-icons">close</span></button>
                <h3 id="quote-title">Alıntıla</h3>
            </div>
            <div class="quote-compose">
                <img src="${(window.ME && window.ME.profileImageUrl) || DEFAULT_AVATAR}" class="user-avatar-sm" alt="">
                <div style="flex:1; min-width:0">
                    <textarea id="quote-input" maxlength="280" placeholder="Yorum ekle" rows="3"></textarea>
                    ${quotedCardHtml({ quotedPost: post })}
                </div>
            </div>
            <div class="quote-foot">
                <span id="quote-count" class="quote-count">0 / 280</span>
                <button class="post-btn-sm" id="quote-send" disabled>Paylaş</button>
            </div>
        </div>`;
    document.body.appendChild(wrap);
    const input = wrap.querySelector('#quote-input');
    const send = wrap.querySelector('#quote-send');
    const count = wrap.querySelector('#quote-count');
    const close = () => wrap.remove();
    wrap.querySelector('.quote-close').onclick = close;
    wrap.addEventListener('click', e => { if (e.target === wrap) close(); });
    wrap.addEventListener('keydown', e => { if (e.key === 'Escape') close(); });
    wrap.querySelector('.quote-card').onclick = null;   // pencere içinde gezinme olmasın
    input.addEventListener('input', () => {
        const n = input.value.length;
        count.textContent = `${n} / 280`;
        count.classList.toggle('over', n > 260);
        send.disabled = !input.value.trim() || n > 280;
        send.classList.toggle('active', !send.disabled);   // eski kural: .post-btn-sm yalnızca .active iken tıklanır
    });
    send.onclick = async () => {
        send.disabled = true;
        const data = await postWithModeration('/posts', { content: input.value.trim(), quotedPostId: postId });
        if (!data) { send.disabled = false; return; }
        close();
        showToast('Alıntı paylaşıldı');
        if (typeof window.onQuotePosted === 'function') window.onQuotePosted(data);
    };
    input.focus();
}

// Bildirim rozeti: okunmamış sayısı sunucudan
async function updateNotificationBadge() {
    const badge = document.getElementById('notification-badge');
    if (!badge) return;
    const res = await fetch(`${API_URL}/notifications/unread-count`, { credentials: 'include' }).catch(() => null);
    const n = res && res.ok ? (await res.json()).count : 0;
    badge.textContent = n > 99 ? '99+' : n;
    badge.style.display = n > 0 ? 'block' : 'none';
}

// İsim yanında rozet: Hakem (yapay zekâ hesabı) ya da doğrulanmış hesap
function nameBadge(user) {
    if (!user) return '';
    if (user.bot) return '<span class="bot-badge" title="Yapay zekâ hesabı: hukuki tavsiye vermez">YZ</span>';
    if (user.verified) return '<span class="material-icons verified-badge" title="Doğrulanmış hesap">verified</span>';
    return '';
}

// TCK etiketli tweet'in altında Hakem'ın uyarısı (Grok tarzı yanıt kartı)
function botReplyHtml(post) {
    const r = post && post.botReply;
    if (!r || !r.user) return '';
    return `
        <div class="bot-reply" onclick="event.stopPropagation(); window.location.href='tweet.html?id=${post.id}'">
            <img src="${r.user.profileImageUrl || DEFAULT_AVATAR}" alt="" class="bot-reply-avatar"
                 onclick="event.stopPropagation(); window.location.href='profile.html?username=${encodeURIComponent(r.user.username)}'">
            <div class="bot-reply-body">
                <div class="bot-reply-head">
                    <b>${escapeHtml(r.user.displayName || r.user.username)}</b>${nameBadge(r.user)}
                    <span>@${escapeHtml(r.user.username)} · ${formatTime(r.createdAt)}</span>
                </div>
                <div class="bot-reply-text">${escapeHtml(r.content)}</div>
            </div>
        </div>`;
}

// Kullanıcıyı takip et / bırak. Buton varsa durumunu günceller.
async function followUser(username, btn) {
    const following = btn && btn.dataset.following === '1';
    if (btn) btn.disabled = true;
    const res = await fetch(`${API_URL}/${following ? 'unfollow' : 'follow'}/${encodeURIComponent(username)}`, {
        method: following ? 'DELETE' : 'POST', credentials: 'include',
    }).catch(() => null);
    if (btn) btn.disabled = false;
    if (!res) { showToast('Sunucuya ulaşılamadı.'); return false; }
    if (res.status === 401) { window.location.href = 'index.html'; return false; }
    if (!res.ok) { showToast((await res.text()) || 'İşlem yapılamadı'); return false; }
    if (btn) {
        btn.dataset.following = following ? '0' : '1';
        if (btn.id !== 'action-btn') btn.textContent = following ? 'Takip et' : 'Takip ediliyor';
        btn.classList.toggle('following', !following);
    }
    showToast(following ? `@${username} takipten çıkarıldı` : `@${username} takip ediliyor`);
    return true;
}

function reportButton(post) {
    if (window.ME && post.user && post.user.id === window.ME.id) {
        return `<button class="action-btn delete" title="Sil" onclick="event.stopPropagation(); deleteOwnPost(${post.id}, this)">
                <span class="material-icons" style="font-size:18px">delete_outline</span>
            </button>`;
    }
    return `<button class="action-btn report" title="Şikayet et" onclick="event.stopPropagation(); openReportModal(${post.id})">
                <span class="material-icons" style="font-size:18px">outlined_flag</span>
            </button>`;
}

function showToast(message) {
    const toast = document.createElement('div');
    toast.className = 'mod-toast';
    toast.textContent = message;
    document.body.appendChild(toast);
    setTimeout(() => toast.remove(), 4500);
}

// Basit modal: { title, bodyHtml, confirmText, cancelText } -> Promise<HTMLElement|null>
function openModerationModal({ title, bodyHtml, confirmText = 'Tamam', cancelText = 'Vazgeç' }) {
    return new Promise(resolve => {
        const wrap = document.createElement('div');
        wrap.className = 'mod-modal';
        wrap.innerHTML = `
            <div class="mod-modal-overlay"></div>
            <div class="mod-modal-box" role="dialog" aria-modal="true">
                <h3>${title}</h3>
                <div class="mod-modal-body">${bodyHtml}</div>
                <div class="mod-modal-actions">
                    <button class="mod-btn secondary" data-act="cancel">${cancelText}</button>
                    <button class="mod-btn primary" data-act="ok">${confirmText}</button>
                </div>
            </div>`;
        const close = (ok) => { resolve(ok ? wrap : null); setTimeout(() => wrap.remove(), 0); };
        wrap.querySelector('[data-act="ok"]').onclick = () => close(true);
        wrap.querySelector('[data-act="cancel"]').onclick = () => close(false);
        wrap.querySelector('.mod-modal-overlay').onclick = () => close(false);
        document.body.appendChild(wrap);
    });
}

// Kendi tweetini sil: onay penceresi, sonra kartı kaldır (detay sayfasındaysa ana sayfaya dön)
async function deleteOwnPost(postId, btn) {
    const ok = await openModerationModal({
        title: 'Tweet silinsin mi?',
        bodyHtml: '<p>Bu işlem geri alınamaz. Tweet profilinden, akıştan ve aramalardan kaldırılır.</p>',
        confirmText: 'Sil', cancelText: 'Vazgeç',
    });
    if (!ok) return;
    const res = await fetch(`${API_URL}/posts/${postId}`, { method: 'DELETE', credentials: 'include' }).catch(() => null);
    if (!res || !res.ok) { showToast(res ? (await res.text()) || 'Silinemedi' : 'Sunucuya ulaşılamadı.'); return; }
    showToast('Tweet silindi');
    const onDetail = location.pathname.endsWith('tweet.html') && new URLSearchParams(location.search).get('id') === String(postId);
    if (onDetail) { window.location.href = 'home.html'; return; }
    const card = btn && btn.closest('.tweet');
    if (card) card.remove();
}

// Tweet / yanıt gönderimi. Sunucu 409 dönerse kullanıcıya sorar, onaylarsa confirmOffensive=true ile tekrar yollar.
async function postWithModeration(endpoint, body, texts = {}) {
    const send = async (payload) => {
        const res = await fetch(`${API_URL}${endpoint}`, {
            method: 'POST',
            credentials: 'include',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload),
        });
        if (res.status === 401) { window.location.href = 'index.html'; return null; }
        if (res.status === 409) return { warning: await res.json() };
        if (!res.ok) { showToast((await res.text()) || 'İşlem başarısız'); return null; }
        return { data: await res.json() };
    };

    let result = await send(body);
    if (result && result.warning) {
        const w = result.warning;
        const ok = await openModerationModal({
            title: texts.title || 'Paylaşmadan önce bir düşün',
            bodyHtml: `<p>${escapeHtml(w.message)}</p>
                       ${w.penalty ? `<p class="mod-penalty"><span class="material-icons">gavel</span>${escapeHtml(w.penalty)}</p>` : ''}
                       <p class="mod-muted">${MODERATION_DISCLAIMER}</p>`,
            confirmText: texts.confirmText || 'Yine de paylaş',
            cancelText: 'Düzenle',
        });
        if (!ok) return null;
        result = await send({ ...body, confirmOffensive: true });
    }
    if (result && result.data) {
        if (result.data.moderationStatus === 'PENDING') {
            showToast('Gönderin admin onayına alındı. Onaylanınca herkes görebilecek.');
        }
        return result.data;
    }
    return null;
}

// Şikayet: model kategoriyi önceden seçer, kullanıcı değiştirebilir
async function openReportModal(postId) {
    const suggestion = await apiCall(`/posts/${postId}/report-suggestion`);
    const suggested = suggestion && suggestion.label && suggestion.label !== 'yok' ? suggestion.label : 'diger';
    const options = Object.entries(MODERATION_LABELS)
        .filter(([key]) => key !== 'yok')
        .concat([['diger', { name: 'Diğer' }]])
        .map(([key, info]) => `<option value="${key}" ${key === suggested ? 'selected' : ''}>${info.name}</option>`)
        .join('');
    const hint = suggestion && suggestion.label
        ? `<p class="mod-muted">Model önerisi: <b>${escapeHtml(suggestion.labelName)}</b>${suggestion.score != null ? ` (%${Math.round(suggestion.score * 100)})` : ''}. ${MODERATION_DISCLAIMER}</p>`
        : `<p class="mod-muted">${MODERATION_DISCLAIMER}</p>`;

    const modal = await openModerationModal({
        title: 'Tweet\'i şikayet et',
        bodyHtml: `<label class="mod-label">Kategori</label>
                   <select id="report-category" class="mod-input">${options}</select>
                   ${hint}
                   <label class="mod-label">Açıklama (isteğe bağlı)</label>
                   <textarea id="report-note" class="mod-input" rows="3" maxlength="500"></textarea>`,
        confirmText: 'Şikayet et',
    });
    if (!modal) return;
    const category = modal.querySelector('#report-category').value;
    const note = modal.querySelector('#report-note').value.trim();
    const res = await fetch(`${API_URL}/posts/${postId}/report`, {
        method: 'POST',
        credentials: 'include',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ category, note }),
    });
    showToast(res.ok ? 'Şikayetiniz alındı, admin inceleyecek.' : ((await res.text()) || 'Şikayet gönderilemedi'));
}

// ===================== TWEET ANALİZ (ortak) =====================
const LABEL_ORDER = ['yok', 'hedefsiz_kufur', 'tck125_sovme', 'tck106_tehdit', 'tck216_asagilama'];
const MIN_CONFIDENCE = 0.53;   // application.properties: moderation.policy.min-confidence

// Hata mesajını korumak için apiCall yerine doğrudan fetch
async function analysisRequest(endpoint, body) {
    const res = await fetch(`${API_URL}${endpoint}`, {
        method: 'POST', credentials: 'include',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(body),
    }).catch(() => null);
    if (!res) throw new Error('Sunucuya ulaşılamadı. Uygulama çalışıyor mu?');
    if (res.status === 401) { window.location.href = 'index.html'; throw new Error('Giriş yapmanız gerekiyor'); }
    const data = await res.json().catch(() => ({}));
    if (!res.ok) throw new Error(data.error || data.message || `İstek başarısız (${res.status})`);
    return data;
}

const pct = (v) => v == null ? '–' : `%${(v * 100).toFixed(v >= 0.995 || v < 0.005 ? 0 : 1).replace('.', ',')}`;

// Beş sınıfın olasılığını sınıf renklerinde dolan çubuk olarak çizer (genişlikler bir kare sonra dolar)
function lensBarHtml(probs) {
    return LABEL_ORDER.map(l =>
        `<i data-w="${((probs && probs[l]) || 0) * 100}" style="background:var(--c-${l})" title="${MODERATION_LABELS[l].name} ${pct(probs && probs[l])}"></i>`
    ).join('');
}
function fillLensBars(root = document) {
    requestAnimationFrame(() => requestAnimationFrame(() => {
        root.querySelectorAll('.lens-bar i[data-w]').forEach(i => { i.style.width = i.dataset.w + '%'; });
    }));
}

// Sağ sütundaki "Modeli dene" kutusu
async function miniAnalyze() {
    const input = document.getElementById('mini-analyze-input');
    const out = document.getElementById('mini-analyze-result');
    const btn = document.getElementById('mini-analyze-btn');
    if (!input || !input.value.trim()) { if (input) input.focus(); showToast('Önce bir tweet metni ya da x.com linki yapıştırın.'); return; }
    btn.disabled = true; btn.textContent = 'Analiz ediliyor…';
    try {
        const r = await analysisRequest('/analysis', { input: input.value.trim() });
        out.innerHTML = `
            <div class="mod-badges" style="margin-top:0">${moderationBadge({ moderationLabel: r.label, moderationScore: r.score })}</div>
            <div class="lens-bar">${lensBarHtml(r.probs)}</div>
            <p class="mod-muted" style="margin-top:8px">${r.sourceUrl ? 'x.com tweet\'i alındı. ' : ''}<a href="analyze.html">Geçmişte gör</a></p>`;
        fillLensBars(out);
    } catch (e) {
        out.innerHTML = `<div class="form-error"><span class="material-icons">error</span><span>${escapeHtml(e.message)}</span></div>`;
    } finally {
        btn.disabled = false; btn.textContent = 'Analiz et';
    }
}
