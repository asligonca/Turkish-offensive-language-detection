const API_URL = 'http://localhost:8080';

document.addEventListener('DOMContentLoaded', () => {
    initDateSelectors();
});

function initDateSelectors() {
    const yearSelect = document.getElementById('signup-year');
    const monthSelect = document.getElementById('signup-month');
    const daySelect = document.getElementById('signup-day');

    if (!yearSelect) return;

    const currentYear = new Date().getFullYear();
    for (let year = currentYear - 18; year >= currentYear - 120; year--) {
        yearSelect.innerHTML += `<option value="${year}">${year}</option>`;
    }

    const months = ['Ocak', 'Şubat', 'Mart', 'Nisan', 'Mayıs', 'Haziran',
        'Temmuz', 'Ağustos', 'Eylül', 'Ekim', 'Kasım', 'Aralık'];
    months.forEach((month, index) => {
        const value = String(index + 1).padStart(2, '0');
        monthSelect.innerHTML += `<option value="${value}">${month}</option>`;
    });

    for (let day = 1; day <= 31; day++) {
        const value = String(day).padStart(2, '0');
        daySelect.innerHTML += `<option value="${value}">${day}</option>`;
    }
}

function openSignupModal() {
    document.getElementById('signup-modal').classList.add('active');
}

function closeSignupModal() {
    document.getElementById('signup-modal').classList.remove('active');
}

function openLoginModal() {
    document.getElementById('login-modal').classList.add('active');
}

function closeLoginModal() {
    document.getElementById('login-modal').classList.remove('active');
}

// Google OAuth
function loginWithGoogle() {
    window.location.href = `${API_URL}/oauth2/authorization/google`;
}

// ===== Kayıt doğrulaması (sunucudaki AccountRules ile aynı kurallar; asıl karar sunucuda) =====
const RULES = {
    username: v => {
        v = v.replace(/^@/, '');
        if (!v) return 'Kullanıcı adı gerekli.';
        if (v.length < 3 || v.length > 20) return 'Kullanıcı adı 3-20 karakter olmalı.';
        if (!/^[A-Za-z0-9_]+$/.test(v)) return 'Yalnızca harf (Türkçe karakter olmadan), rakam ve _ kullanın.';
        if (/^\d+$/.test(v)) return 'Kullanıcı adı yalnızca rakamdan oluşamaz.';
        return '';
    },
    displayname: v => !v.trim() ? 'Görünen ad gerekli.' : (v.trim().length > 50 ? 'En fazla 50 karakter.' : ''),
    email: v => {
        v = v.trim();
        if (!v) return 'E-posta adresi gerekli.';
        if (v.length > 254 || v.includes('..') || !/^[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?(?:\.[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)*\.[A-Za-z]{2,24}$/.test(v))
            return 'Geçerli bir e-posta adresi girin (ör. ad@ornek.com).';
        return '';
    },
};

function passwordChecks(pw) {
    return { len: pw.length >= 8 && pw.length <= 64, lower: /\p{Ll}/u.test(pw), upper: /\p{Lu}/u.test(pw), digit: /\d/.test(pw) };
}

function passwordError(pw, username, email) {
    const c = passwordChecks(pw);
    if (!pw) return 'Şifre gerekli.';
    if (pw.length > 64) return 'Şifre en fazla 64 karakter olabilir.';
    if (!c.len) return 'Şifre en az 8 karakter olmalı.';
    if (pw !== pw.trim()) return 'Şifre boşlukla başlayamaz ya da bitemez.';
    if (!c.lower) return 'Şifrede en az bir küçük harf olmalı.';
    if (!c.upper) return 'Şifrede en az bir büyük harf olmalı.';
    if (!c.digit) return 'Şifrede en az bir rakam olmalı.';
    const low = pw.toLowerCase();
    if (username && username.length >= 3 && low.includes(username.toLowerCase())) return 'Şifre kullanıcı adını içeremez.';
    const local = (email || '').split('@')[0].toLowerCase();
    if (local.length >= 3 && low.includes(local)) return 'Şifre e-posta adresinizi içeremez.';
    return '';
}

function birthDateError() {
    const y = +document.getElementById('signup-year').value, m = +document.getElementById('signup-month').value, d = +document.getElementById('signup-day').value;
    if (!y || !m || !d) return 'Doğum tarihinizi seçin.';
    const date = new Date(y, m - 1, d);
    if (date.getMonth() !== m - 1) return 'Bu ayda o gün yok.';
    const now = new Date();
    let age = now.getFullYear() - y;
    if (now.getMonth() < m - 1 || (now.getMonth() === m - 1 && now.getDate() < d)) age--;
    if (date > now) return 'Doğum tarihi gelecekte olamaz.';
    if (age < 18) return 'Kaydolmak için en az 18 yaşında olmalısınız.';
    return '';
}

function setHint(field, msg, input) {
    const hint = document.getElementById('hint-' + field);
    if (hint) hint.textContent = msg;
    if (input) { input.classList.toggle('invalid', !!msg); input.classList.toggle('valid', !msg && !!input.value); }
}

function showFormError(id, msg, success = false) {
    const el = document.getElementById(id);
    if (!el) return;
    el.textContent = msg || '';
    el.className = msg ? (success ? 'form-success' : 'form-error show') : 'form-error';
}

function togglePassword(id, btn) {
    const input = document.getElementById(id);
    const show = input.type === 'password';
    input.type = show ? 'text' : 'password';
    btn.textContent = show ? 'Gizle' : 'Göster';
    btn.setAttribute('aria-label', show ? 'Şifreyi gizle' : 'Şifreyi göster');
}

document.addEventListener('DOMContentLoaded', () => {
    const touched = new Set();
    const check = (field) => {
        const input = document.getElementById('signup-' + field);
        if (!input || !touched.has(field)) return;
        setHint(field, RULES[field](input.value), input);
    };
    ['username', 'displayname', 'email'].forEach(f => {
        const input = document.getElementById('signup-' + f);
        if (!input) return;
        input.addEventListener('blur', () => { touched.add(f); check(f); });
        input.addEventListener('input', () => check(f));
    });
    const pw = document.getElementById('signup-password');
    if (pw) pw.addEventListener('input', () => {
        const c = passwordChecks(pw.value);
        document.querySelectorAll('#pw-rules li').forEach(li => li.classList.toggle('ok', !!c[li.dataset.rule]));
    });
    ['signup-year', 'signup-month', 'signup-day'].forEach(id => {
        const el = document.getElementById(id);
        if (el) el.addEventListener('change', () => {
            const all = ['signup-year', 'signup-month', 'signup-day'].every(x => document.getElementById(x).value);
            if (all) setHint('birthdate', birthDateError());
        });
    });
    // Oturum düşürülerek yönlendirildiyse nedenini göster
    const reason = new URLSearchParams(location.search).get('reason');
    if (reason === 'suspended') { openLoginModal(); showFormError('login-error', 'Hesabınız askıya alındı.'); }
    // Tanıtım sayfasından gelen eylem: index.html?mode=signup | login
    const mode = new URLSearchParams(location.search).get('mode');
    if (mode === 'signup') openSignupModal();
    if (mode === 'login') openLoginModal();
});

async function handleSignup(event) {
    event.preventDefault();
    const val = id => document.getElementById(id).value;
    const username = val('signup-username').trim().replace(/^@/, '');
    const displayName = val('signup-displayname').trim();
    const email = val('signup-email').trim().toLowerCase();
    const password = val('signup-password');

    const errors = {
        username: RULES.username(username),
        displayname: RULES.displayname(displayName),
        email: RULES.email(email),
    };
    Object.entries(errors).forEach(([f, m]) => setHint(f, m, document.getElementById('signup-' + f)));
    const pwErr = passwordError(password, username, email);
    const bdErr = birthDateError();
    setHint('birthdate', bdErr);
    const first = Object.values(errors).find(Boolean) || pwErr || bdErr;
    if (first) { showFormError('signup-error', first); return; }
    showFormError('signup-error', '');

    const birthDate = `${val('signup-year')}-${val('signup-month')}-${val('signup-day')}`;
    const btn = event.target.querySelector('button[type="submit"]');
    btn.disabled = true; btn.textContent = 'Kaydediliyor…';
    try {
        const response = await fetch(`${API_URL}/auth/register`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ username, displayName, email, password, birthDate }),
        });
        if (response.ok) {
            closeSignupModal();
            openLoginModal();
            document.getElementById('login-email').value = email;
            showFormError('login-error', 'Hesabınız oluşturuldu. Şimdi giriş yapabilirsiniz.', true);
            document.getElementById('login-password').focus();
        } else {
            showFormError('signup-error', (await response.text()) || 'Kayıt yapılamadı.');
        }
    } catch (error) {
        showFormError('signup-error', 'Sunucuya ulaşılamadı. Bağlantınızı kontrol edin.');
    } finally {
        btn.disabled = false; btn.textContent = 'Kaydol';
    }
}

async function handleLogin(event) {
    event.preventDefault();
    const email = document.getElementById('login-email').value.trim().toLowerCase();
    const password = document.getElementById('login-password').value;
    if (!email || !password) { showFormError('login-error', 'E-posta ve şifre gerekli.'); return; }
    if (RULES.email(email)) { showFormError('login-error', 'Geçerli bir e-posta adresi girin.'); return; }

    const btn = event.target.querySelector('button[type="submit"]');
    btn.disabled = true; btn.textContent = 'Giriş yapılıyor…';
    try {
        const response = await fetch(`${API_URL}/auth/login`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            credentials: 'include',
            body: JSON.stringify({ email, password }),
        });
        if (response.ok) {
            window.location.href = 'home.html';
            return;
        }
        showFormError('login-error', (await response.text()) || 'Giriş yapılamadı.');
        document.getElementById('login-password').value = '';
    } catch (error) {
        showFormError('login-error', 'Sunucuya ulaşılamadı. Bağlantınızı kontrol edin.');
    } finally {
        btn.disabled = false; btn.textContent = 'Giriş yap';
    }
}

window.onclick = function(event) {
    const signupModal = document.getElementById('signup-modal');
    const loginModal = document.getElementById('login-modal');

    if (event.target === signupModal) {
        closeSignupModal();
    }
    if (event.target === loginModal) {
        closeLoginModal();
    }
}