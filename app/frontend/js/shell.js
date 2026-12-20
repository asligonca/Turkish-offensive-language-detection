// Ortak pencere iskeleti: yüzen cam kenar çubuğu.
// Her sayfada <aside class="sidebar" id="app-sidebar" data-active="..."></aside> bulunur;
// bu betik sayfa betiklerinden ÖNCE yüklenir ki ID'ler (notification-badge, admin-nav-link,
// .my-avatar, #sidebar-name ...) sayfa kodu çalışmadan önce DOM'da olsun.
const DEFAULT_AVATAR = 'img/avatar.svg';
const BRAND_MARK = `<svg viewBox="0 0 24 24" fill="currentColor" width="30" height="30" aria-hidden="true">
    <path d="M18.244 2.25h3.308l-7.227 8.26 8.502 11.24H16.17l-5.214-6.817L4.99 21.75H1.68l7.73-8.835L1.254 2.25H8.08l4.713 6.231zm-1.161 17.52h1.833L7.084 4.126H5.117z"/></svg>`;

(function renderShell() {
    const aside = document.getElementById('app-sidebar');
    if (!aside) return;
    const active = aside.dataset.active || '';
    const item = (key, href, icon, label, extra = '') =>
        `<a href="${href}" class="nav-item${active === key ? ' active' : ''}" ${active === key ? 'aria-current="page"' : ''} ${extra}>
            <span class="material-icons">${icon}</span><span>${label}</span>
        </a>`;

    aside.innerHTML = `
        <div class="sidebar-inner">
            <div>
                <a href="home.html" class="logo" aria-label="Ana sayfa">${BRAND_MARK}</a>
                ${item('home', 'home.html', 'home', 'Ana sayfa')}
                ${item('search', 'search.html', 'search', 'Keşfet')}
                <a href="notifications.html" class="nav-item${active === 'notifications' ? ' active' : ''}">
                    <span class="material-icons">notifications</span><span>Bildirimler</span>
                    <span id="notification-badge" class="notification-badge" style="display: none;"></span>
                </a>
                ${item('messages', 'messages.html', 'mail_outline', 'Mesajlar')}
                ${item('bookmarks', 'bookmarks.html', 'bookmark_border', 'Yer işaretleri', 'data-optional')}
                ${item('profile', '#', 'person', 'Profil', 'data-optional onclick="event.preventDefault(); shellOpenProfile()"')}
                ${item('analyze', 'analyze.html', 'policy', 'Tweet analiz', 'data-feature')}
                <a href="admin.html" class="nav-item nav-optional${active === 'admin' ? ' active' : ''}" id="admin-nav-link" style="display: none;">
                    <span class="material-icons">admin_panel_settings</span><span>Admin paneli</span>
                </a>
                <button class="post-btn-main" onclick="shellCompose()" aria-label="Paylaş">Paylaş</button>
            </div>
            <div class="user-profile-widget" onclick="shellOpenProfile()" title="Profilim">
                <img src="${DEFAULT_AVATAR}" class="user-avatar-sm my-avatar" id="sidebar-avatar" alt="">
                <div>
                    <div class="my-name" id="sidebar-name">Yükleniyor…</div>
                    <div class="my-username" id="sidebar-username">@…</div>
                </div>
                <button class="logout-btn" onclick="event.stopPropagation(); shellLogout()" title="Çıkış yap" aria-label="Çıkış yap">
                    <span class="material-icons" style="font-size:20px">logout</span>
                </button>
            </div>
        </div>`;
    aside.querySelector('[data-feature]')?.classList.add('nav-feature');
    aside.querySelectorAll('[data-optional]').forEach(a => a.classList.add('nav-optional'));

    // okunmamış bildirim sayısı sunucudan (api.js yüklendikten sonra)
    setTimeout(() => typeof updateNotificationBadge === 'function' && updateNotificationBadge(), 0);
})();

function shellOpenProfile() {
    if (typeof loadMyProfile === 'function') return loadMyProfile();
    loadUser().then(u => { if (u) window.location.href = `profile.html?username=${encodeURIComponent(u.username)}`; });
}

function shellCompose() {
    if (typeof openTweetModal === 'function' && document.getElementById('tweet-modal')) return openTweetModal();
    window.location.href = 'home.html?compose=1';
}

function shellLogout() {
    apiCall('/auth/logout', 'POST').finally(() => window.location.href = 'index.html');
}

document.addEventListener('DOMContentLoaded', () => {
    if (new URLSearchParams(location.search).get('compose') === '1' && typeof openTweetModal === 'function' && document.getElementById('tweet-modal')) {
        openTweetModal();
    }
});
