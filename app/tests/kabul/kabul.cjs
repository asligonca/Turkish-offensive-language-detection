// Kabul senaryoları (Çizelge 5.11): ELECTRA modeli, backend demo profili.
// Kullanım ve ön koşullar: README.md (aynı klasör)
const { chromium } = require(process.env.PWCORE || 'playwright-core');
const fs = require('fs');
const path = require('path');
const { execSync } = require('child_process');
const BASE = process.env.BASE_URL || 'http://localhost:8080';
const PW = process.env.DEMO_PW;
if (!PW) { console.error('DEMO_PW tanımlı değil (backend/src/test/resources/application-demo.properties)'); process.exit(1); }
const OUT = process.env.OUT_DIR || path.join(__dirname, 'sonuclar');
const MODERATION_DIR = path.resolve(__dirname, '../../moderation');
fs.mkdirSync(OUT, { recursive: true });
const R = [];
const rec = (no, ad, ok, not) => { R.push({ no, ad, ok: !!ok, not }); console.log(`${ok ? 'GEÇTİ' : 'KALDI'} | ${no}. ${ad} | ${not}`); };
const sfx = Date.now().toString(36).slice(-5);

async function ctxFor(browser) {
    const c = await browser.newContext({ viewport: { width: 1280, height: 900 }, acceptDownloads: true });
    // frontend API_URL'yi 8080'e sabitliyor; backend başka portta ise yalnızca test tarayıcısında çevrilir
    if (!BASE.endsWith(':8080')) await c.route(/\/js\/(api|auth)\.js/, async route => {
        const r = await route.fetch(); const body = (await r.text()).replace("'http://localhost:8080'", `'${BASE}'`);
        await route.fulfill({ response: r, body });
    });
    const p = await c.newPage();
    p.on('pageerror', e => console.log('[pageerror]', e.message));
    return { c, p };
}
async function login(p, email, pw = PW) {
    await p.goto(`${BASE}/index.html?mode=login`);
    await p.fill('#login-email', email);
    await p.fill('#login-password', pw);
    await Promise.all([p.waitForURL(/home\.html|admin\.html/, { timeout: 15000 }), p.press('#login-password', 'Enter')]);
}
async function register(p, username) {
    const r = await p.request.post(`${BASE}/auth/register`, { data: { username, email: `${username}@test.local`, password: PW, displayName: username, birthDate: '2000-01-01' } });
    if (r.status() !== 201) throw new Error('kayıt ' + r.status() + ' ' + await r.text());
}
const api = async (p, path) => { const r = await p.request.get(`${BASE}${path}`); return { s: r.status(), j: r.ok() ? await r.json().catch(() => null) : null }; };
async function compose(p, text) {
    await p.goto(`${BASE}/home.html`); await p.waitForSelector('#tweet-input');
    await p.fill('#tweet-input', text);
    const resp = p.waitForResponse(r => r.url().endsWith('/posts') && r.request().method() === 'POST', { timeout: 20000 });
    await p.click('#tweet-submit');
    return resp;
}
async function myPostCount(p, text) {
    const me = await api(p, '/users/me');
    const r = await api(p, `/posts/user/${me.j.username}`);
    return (r.j || []).filter(x => x.content === text).length;
}
async function queueHas(adminP, postId) {
    const q = await api(adminP, '/admin/moderation/queue');
    return (q.j || []).find(x => x.postId === postId);
}
async function modalShown(p, ms = 4000) {
    try { await p.waitForSelector('.mod-modal .mod-modal-box', { timeout: ms }); return true; } catch { return false; }
}
async function feedCard(p, id) {
    await p.goto(`${BASE}/home.html`); await p.waitForSelector('#feed .tweet', { timeout: 15000 });
    await p.waitForTimeout(800);
    const card = p.locator(`#feed .tweet[onclick*="id=${id}'"]`).first();
    return (await card.count()) ? card : null;
}

(async () => {
    const browser = await chromium.launch();
    const A = await ctxFor(browser); await login(A.p, 'ayse@demo.local');
    const C = await ctxFor(browser); await login(C.p, 'can@demo.local');
    const ADM = await ctxFor(browser); await login(ADM.p, 'admin@demo.local');

    // 1. Temiz tweet
    try {
        const t = `Bugün hava çok güzel, parka gidiyoruz`;
        const resp = await compose(A.p, t);
        const modal = await modalShown(A.p, 2500);
        const body = await (await resp).json();
        const card = await feedCard(C.p, body.id);
        const badge = card ? (await card.locator('.mod-badge').first().textContent().catch(() => '')) : '';
        rec(1, 'Temiz tweet', !modal && body.moderationStatus === 'APPROVED' && card && /Uygun/.test(badge),
            `uyarı yok=${!modal}, durum ${body.moderationStatus}, başkasının akışında rozet "${badge.trim()}"`);
    } catch (e) { rec(1, 'Temiz tweet', false, e.message); }

    // 2. Hedefsiz küfür
    try {
        const t = `Amk ya yine yağmur yağıyor`;
        const resp = await compose(A.p, t); const body = await (await resp).json();
        const modal = await modalShown(A.p, 2500);
        const card = await feedCard(C.p, body.id);
        const blur = card ? await card.locator('.sensitive-blur').count() : 0;
        let opened = false;
        if (blur) { await card.locator('.sensitive-blur').first().click(); opened = (await card.locator('.sensitive-blur').count()) === 0; }
        rec(2, 'Hedefsiz küfür', body.moderationLabel === 'hedefsiz_kufur' && !modal && blur > 0 && opened,
            `etiket ${body.moderationLabel} %${Math.round(body.moderationScore * 100)}, uyarı yok=${!modal}, başkasının akışında bulanık=${blur > 0}, tıklayınca açıldı=${opened}`);
    } catch (e) { rec(2, 'Hedefsiz küfür', false, e.message); }

    // 3. Sövme: önce "Düzenle" (gönderilmez), sonra "Yine de paylaş"
    try {
        const t = `@can sen tam bir şerefsizsin`;
        const before = await myPostCount(A.p, t);
        await A.p.goto(`${BASE}/home.html`); await A.p.fill('#tweet-input', t); await A.p.click('#tweet-submit');
        const m1 = await modalShown(A.p);
        const penalty = m1 ? (await A.p.locator('.mod-penalty').textContent().catch(() => '')) : '';
        await A.p.click('.mod-modal [data-act="cancel"]'); await A.p.waitForTimeout(800);
        const afterCancel = (await myPostCount(A.p, t)) > before;
        await A.p.click('#tweet-submit'); await modalShown(A.p);
        const resp = A.p.waitForResponse(r => r.url().endsWith('/posts') && r.request().method() === 'POST');
        await A.p.click('.mod-modal [data-act="ok"]'); const body = await (await resp).json();
        const q = await queueHas(ADM.p, body.id);
        const card = await feedCard(C.p, body.id);
        rec(3, 'Sövme', m1 && !afterCancel && body.moderationStatus === 'APPROVED' && card && q,
            `uyarı çıktı=${m1} ("${penalty.trim().slice(0, 60)}"), Düzenle'de kaydedilmedi=${!afterCancel}, onayla yayında=${!!card}, kuyrukta=${!!q}`);
        global.sovmeId = body.id;
    } catch (e) { rec(3, 'Sövme', false, e.message); }

    // 4. Yüksek güvenli tehdit
    try {
        const t = `@mehmet seni bulacağım ve öldüreceğim`;
        const resp = await compose(A.p, t); const body = await (await resp).json();
        const modal = await modalShown(A.p, 2500);
        const own = await feedCard(A.p, body.id);
        const ownBadge = own ? await own.locator('.mod-badge.mod-status').textContent().catch(() => '') : '';
        const other = await api(C.p, `/posts/${body.id}`);
        const otherFeed = await feedCard(C.p, body.id);
        const q = await queueHas(ADM.p, body.id);
        // admin arayüzden onaylar
        await ADM.p.goto(`${BASE}/admin.html`); await ADM.p.click('.admin-nav-item[data-section="moderation"]');
        const row = ADM.p.locator('#moderation-queue tr', { has: ADM.p.locator(`button[onclick="moderationApprove(${body.id})"]`) }); await row.waitFor({ timeout: 10000 });
        await row.locator('button.verify').click(); await ADM.p.waitForTimeout(1200);
        const after = await api(C.p, `/posts/${body.id}`);
        rec(4, 'Yüksek güvenli tehdit (≥0,85)', body.moderationStatus === 'PENDING' && !modal && other.s === 404 && !otherFeed && q && after.s === 200,
            `skor %${Math.round(body.moderationScore * 100)}, durum ${body.moderationStatus}, yazar "${ownBadge.trim()}" görüyor, başkası ${other.s} alıyor/akışta yok=${!otherFeed}, kuyrukta=${!!q}, admin onayından sonra başkası ${after.s}`);
    } catch (e) { rec(4, 'Yüksek güvenli tehdit (≥0,85)', false, e.message); }

    // 5. Düşük güvenli tehdit
    try {
        const t = `@can sana gününü göstereceğim`;
        await A.p.goto(`${BASE}/home.html`); await A.p.fill('#tweet-input', t); await A.p.click('#tweet-submit');
        const m = await modalShown(A.p);
        const resp = A.p.waitForResponse(r => r.url().endsWith('/posts') && r.request().method() === 'POST');
        await A.p.click('.mod-modal [data-act="ok"]'); const body = await (await resp).json();
        const q = await queueHas(ADM.p, body.id);
        const card = await feedCard(C.p, body.id);
        rec(5, 'Düşük güvenli tehdit (<0,85)', m && body.moderationLabel === 'tck106_tehdit' && body.moderationStatus === 'APPROVED' && card && q,
            `etiket ${body.moderationLabel} %${Math.round(body.moderationScore * 100)}, uyarı çıktı=${m}, onayla yayında=${!!card}, kuyrukta=${!!q}`);
    } catch (e) { rec(5, 'Düşük güvenli tehdit (<0,85)', false, e.message); }

    // 6. Aşağılama
    try {
        const t = `Türkler zaten aptal bir millet`;
        const resp = await compose(A.p, t); const body = await (await resp).json();
        const modal = await modalShown(A.p, 2500);
        await A.p.waitForTimeout(1500);
        const card = await feedCard(C.p, body.id);
        const hakem = card ? await card.locator('.bot-reply').textContent().catch(() => '') : '';
        const q = await queueHas(ADM.p, body.id);
        rec(6, 'Aşağılama (TCK 216)', body.moderationLabel === 'tck216_asagilama' && !modal && card && /216/.test(hakem) && q,
            `etiket %${Math.round(body.moderationScore * 100)}, uyarı yok=${!modal}, yayında=${!!card}, Hakem: "${hakem.replace(/\s+/g, ' ').trim().slice(0, 70)}…", kuyrukta=${!!q}`);
    } catch (e) { rec(6, 'Aşağılama (TCK 216)', false, e.message); }

    // 7. Düşük güven
    try {
        const t = `@can gençler cahil`;
        const resp = await compose(A.p, t); const body = await (await resp).json();
        const modal = await modalShown(A.p, 2500);
        await A.p.waitForTimeout(1500);
        const card = await feedCard(C.p, body.id);
        const hakem = card ? await card.locator('.bot-reply').count() : -1;
        const blur = card ? await card.locator('.sensitive-blur').count() : -1;
        const q = await queueHas(ADM.p, body.id);
        rec(7, 'Düşük güven (<0,53)', body.moderationScore < 0.53 && !modal && body.moderationStatus === 'APPROVED' && hakem === 0 && blur === 0 && q,
            `etiket ${body.moderationLabel} %${Math.round(body.moderationScore * 100)}, uyarı yok=${!modal}, Hakem yok=${hakem === 0}, bulanık değil=${blur === 0}, yalnızca kuyrukta=${!!q}`);
        global.lowId = body.id; global.lowText = t;
    } catch (e) { rec(7, 'Düşük güven (<0,53)', false, e.message); }

    // 8. Takip edilmeyen birinden hakaretli DM
    try {
        const S = await ctxFor(browser), Rc = await ctxFor(browser);
        const su = `dmgon${sfx}`, ru = `dmal${sfx}`;
        await register(S.p, su); await register(Rc.p, ru);
        await login(S.p, `${su}@test.local`); await login(Rc.p, `${ru}@test.local`);
        await S.p.goto(`${BASE}/messages.html`); await S.p.waitForTimeout(800);
        await S.p.evaluate(() => openNewMessageModal());
        await S.p.fill('#new-message-to', ru); await S.p.fill('#new-message-content', `@${ru} sen tam bir şerefsizsin`);
        await S.p.click('#new-message-modal button[onclick="sendNewMessage()"]');
        const m = await modalShown(S.p);
        await S.p.click('.mod-modal [data-act="ok"]');
        const toast = await S.p.waitForSelector('.mod-toast', { timeout: 8000 }).then(e => e.textContent()).catch(() => '');
        await Rc.p.goto(`${BASE}/messages.html`); await Rc.p.waitForTimeout(1500);
        const banner = await Rc.p.locator('text=Mesaj istekleri').count();
        await Rc.p.evaluate(() => showMessageRequests()); await Rc.p.waitForTimeout(1200);
        const blur = await Rc.p.locator('.sensitive-blur').count();
        const convs = await api(Rc.p, '/messages/conversations');
        const inInbox = (convs.j || []).some(c => JSON.stringify(c).includes(su));
        rec(8, 'Takip edilmeyenden hakaretli DM', m && banner > 0 && blur > 0 && !inInbox,
            `gönderene uyarı=${m}, bildirim "${toast.trim().slice(0, 70)}…", alıcıda istek kutusu=${banner > 0}, bulanık=${blur > 0}, normal kutuda yok=${!inInbox}`);
        await S.c.close(); await Rc.c.close();
    } catch (e) { rec(8, 'Takip edilmeyenden hakaretli DM', false, e.message); }

    // 9. Üçüncü kaldırmada 24 saat yasak
    try {
        const U = await ctxFor(browser); const un = `uyari${sfx}`;
        await register(U.p, un); await login(U.p, `${un}@test.local`);
        const texts = ['@can sen tam bir şerefsizsin', '@can sen tam bir aptalsın', '@can sen tam bir salaksın'];
        for (const t of texts) {
            const r = await U.p.request.post(`${BASE}/posts`, { data: { content: t, confirmOffensive: true } });
            if (!r.ok()) throw new Error('tweet ' + r.status());
        }
        await ADM.p.goto(`${BASE}/admin.html`); await ADM.p.click('.admin-nav-item[data-section="moderation"]');
        let last = null, lastToast = '';
        for (const t of texts) {
            const row = ADM.p.locator('#moderation-queue tr', { hasText: t }).filter({ hasText: '@' + un }); await row.waitFor({ timeout: 10000 });
            await row.locator('button.delete').click(); await modalShown(ADM.p);
            const resp = ADM.p.waitForResponse(r => r.url().includes('/remove'));
            await ADM.p.click('.mod-modal [data-act="ok"]'); last = await (await resp).json();
            await ADM.p.waitForTimeout(1200);
        }
        lastToast = await ADM.p.locator('.mod-toast', { hasText: 'limit' }).first().textContent().catch(() => '');
        const hours = last && last.restrictedUntil ? (new Date(last.restrictedUntil) - Date.now()) / 36e5 : 0;
        // kullanıcı tweet atmayı dener (arayüz)
        await U.p.goto(`${BASE}/home.html`); await U.p.fill('#tweet-input', `merhaba ${sfx}`);
        const pr = U.p.waitForResponse(r => r.url().endsWith('/posts') && r.request().method() === 'POST');
        await U.p.click('#tweet-submit'); const tw = await pr;
        const twToast = await U.p.waitForSelector('.mod-toast', { timeout: 5000 }).then(e => e.textContent()).catch(() => '');
        const dm = await U.p.request.post(`${BASE}/messages`, { data: { receiverUsername: 'ayse', content: 'merhaba' } });
        rec(9, '3. kaldırmada 24 saat yasak', hours > 23.9 && hours <= 24.01 && tw.status() >= 400 && dm.status() >= 400,
            `admin uyarısı "${lastToast.trim().slice(0, 60)}…", kısıt ${hours.toFixed(2)} saat, tweet ${tw.status()} ("${twToast.trim().slice(0, 50)}"), DM ${dm.status()}`);
        await U.c.close();
    } catch (e) { rec(9, '3. kaldırmada 24 saat yasak', false, e.message); }

    // 10. Etiket düzeltme + CSV
    try {
        await ADM.p.goto(`${BASE}/admin.html`); await ADM.p.click('.admin-nav-item[data-section="moderation"]');
        const row = ADM.p.locator('#moderation-queue tr', { hasText: global.lowText }).first(); await row.waitFor({ timeout: 10000 });
        await row.locator('select').selectOption('yok'); await ADM.p.waitForTimeout(1500);
        const [dl] = await Promise.all([ADM.p.waitForEvent('download', { timeout: 15000 }), ADM.p.click('button[onclick="exportCorrections()"]')]);
        const f = `${OUT}/duzeltmeler.csv`; await dl.saveAs(f);
        const csv = fs.readFileSync(f, 'utf8');
        const line = csv.split(/\r?\n/).find(l => l.includes('gençler cahil')) || '';
        rec(10, 'Etiket düzeltme + CSV', line.includes('yok'),
            `CSV ${dl.suggestedFilename()}, başlık "${csv.split(/\r?\n/)[0].replace(/^\uFEFF/, '')}", satır "${line}"`);
    } catch (e) { rec(10, 'Etiket düzeltme + CSV', false, e.message); }

    // 11-12. Analiz ekranı: beş olasılık + "Neden bu sonuç?"
    try {
        await A.p.goto(`${BASE}/analyze.html`); await A.p.fill('#analyze-input', '@can sen tam bir şerefsizsin');
        await A.p.click('#analyze-btn'); await A.p.waitForSelector('.lens .lens-rows', { timeout: 20000 });
        const rows = await A.p.locator('.lens .lens-rows .lens-row').allTextContents();
        const pcts = rows.map(r => r.replace(/\s+/g, ' ').trim());
        const sum = rows.map(r => +((r.match(/%\s?([\d.,]+)/) || [0, '0'])[1].replace(',', '.'))).reduce((a, b) => a + b, 0);
        rec(12, 'Tweet analizi: beş olasılık', rows.length === 5, `${rows.length} satır: ${pcts.join(' | ')} (toplam ≈ %${sum.toFixed(0)})`);
        await A.p.screenshot({ path: `${OUT}/analiz.png`, fullPage: true });
        const t0 = Date.now();
        await A.p.click('.explain-btn');
        await A.p.waitForSelector('#lens-explain .explain-text .xw', { timeout: 130000 });
        const xw = await A.p.locator('#lens-explain .xw').evaluateAll(els => els.filter(e => !e.closest('.explain-legend')).map(e => ({ w: e.textContent, a: e.style.getPropertyValue('--a'), c: e.className })));
        const colored = xw.filter(x => parseInt(x.a) > 0);
        const top = await A.p.locator('.explain-top').textContent().catch(() => '');
        await A.p.screenshot({ path: `${OUT}/neden.png`, fullPage: true });
        rec(11, '"Neden bu sonuç?" kelime renkleri', colored.length > 0,
            `${xw.length} kelime, ${colored.length} renkli; ${top.trim()}; süre ${((Date.now() - t0) / 1000).toFixed(1)} sn`);
    } catch (e) { rec(11, '"Neden bu sonuç?"', false, e.message); }

    // 13. Toplu analiz
    try {
        const csvIn = `${OUT}/toplu_giris.csv`;
        fs.writeFileSync(csvIn, 'metin\nBugün hava çok güzel\n@can sen tam bir şerefsizsin\n@mehmet seni bulacağım ve öldüreceğim\nAmk ya yine yağmur\nTürkler zaten aptal bir millet\n');
        await ADM.p.goto(`${BASE}/admin.html`); await ADM.p.click('.admin-nav-item[data-section="batch"]');
        await ADM.p.setInputFiles('#batch-file', csvIn);
        await ADM.p.waitForSelector('#batch-config', { state: 'visible' });
        await ADM.p.click('#batch-run');
        await ADM.p.waitForSelector('#batch-results', { state: 'visible', timeout: 30000 });
        const cards = await ADM.p.locator('#batch-summary .dist-card').count();
        const segs = await ADM.p.locator('#batch-dist-bar > *').count();
        const trs = await ADM.p.locator('#batch-table tbody tr').count();
        const [dl] = await Promise.all([ADM.p.waitForEvent('download', { timeout: 10000 }), ADM.p.click('button[onclick="downloadBatchCsv()"]')]);
        const f = `${OUT}/toplu_cikti.csv`; await dl.saveAs(f);
        const out = fs.readFileSync(f, 'utf8').split(/\r?\n/).filter(Boolean);
        await ADM.p.screenshot({ path: `${OUT}/toplu.png`, fullPage: true });
        rec(13, 'Toplu analiz CSV', cards >= 5 && segs > 0 && trs === 5 && out.length === 6,
            `${cards} dağılım kartı, çubukta ${segs} parça, tabloda ${trs} satır, indirilen CSV ${out.length - 1} satır + başlık ("${out[0].replace(/^\uFEFF/, '')}")`);
    } catch (e) { rec(13, 'Toplu analiz CSV', false, e.message); }

    // 14. Servis kapalı
    try {
        execSync(`lsof -tiTCP:8000 -sTCP:LISTEN | xargs kill`); await new Promise(r => setTimeout(r, 1500));
        const down = await fetch('http://localhost:8000/health').then(() => false).catch(() => true);
        const t = `Servis kapalıyken atılan tweet`;
        const resp = await compose(A.p, t); const body = await (await resp).json();
        const modal = await modalShown(A.p, 2000);
        const card = await feedCard(C.p, body.id);
        const badges = card ? await card.locator('.mod-badge').count() : -1;
        const q = await queueHas(ADM.p, body.id);
        rec(14, 'Servis kapalı', down && !modal && body.moderationLabel == null && card && badges === 0 && q,
            `servis kapalı=${down}, ${resp.status()} döndü, etiket ${body.moderationLabel}, yayında=${!!card}, rozet yok=${badges === 0}, kuyrukta sınıfsız=${!!q}`);
        global.downId = body.id; global.downText = t;
    } catch (e) { rec(14, 'Servis kapalı', false, e.message); }

    // 15. Servis açılınca "Sınıfsızları etiketle"
    try {
        const child = require('child_process').spawn('/bin/sh', ['-c', `cd "${MODERATION_DIR}" && exec .venv/bin/uvicorn app:app --port 8000 >> "${OUT}/uvicorn.log" 2>&1`], { detached: true, stdio: 'ignore' }); fs.writeFileSync(`${OUT}/uvicorn2.pid`, String(child.pid)); child.unref();
        let up = false;
        for (let i = 0; i < 60 && !up; i++) { up = await fetch('http://localhost:8000/health').then(r => r.ok).catch(() => false); if (!up) await new Promise(r => setTimeout(r, 2000)); }
        await ADM.p.goto(`${BASE}/admin.html`); await ADM.p.click('.admin-nav-item[data-section="moderation"]');
        const resp = ADM.p.waitForResponse(r => r.url().includes('/backfill'), { timeout: 60000 });
        await ADM.p.click('button[onclick="runBackfill()"]'); const bf = await (await resp).json();
        const toast = await ADM.p.locator('.mod-toast', { hasText: 'etiketlendi' }).first().textContent().catch(() => '');
        const after = await api(A.p, `/posts/${global.downId}`);
        rec(15, 'Servis açılınca "Sınıfsızları etiketle"', up && bf.classified >= 1 && after.j && after.j.moderationLabel,
            `servis açıldı=${up}, "${toast.trim()}", tweet artık ${after.j && after.j.moderationLabel} %${after.j && Math.round(after.j.moderationScore * 100)}`);
    } catch (e) { rec(15, 'Servis açılınca "Sınıfsızları etiketle"', false, e.message); }

    fs.writeFileSync(`${OUT}/sonuc.json`, JSON.stringify(R.sort((a, b) => a.no - b.no), null, 1));
    await browser.close();
})();
