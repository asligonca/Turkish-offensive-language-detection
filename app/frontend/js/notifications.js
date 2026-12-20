let currentUser = null;
let allNotifications = [];
let currentTab = 'all';

async function init() {
    currentUser = await loadUser();
    if (!currentUser) {
        window.location.href = 'index.html';
        return;
    }

    await loadNotifications();
    markAllAsRead();
}

async function loadNotifications() {
    const container = document.getElementById('notifications-container');
    container.innerHTML = '<div class="skeleton"><i class="sk-a"></i><div style="flex:1"><i class="sk-l" style="width:50%"></i><i class="sk-l" style="width:80%"></i></div></div>';

    // Sunucu tüm olayları (takip, beğeni, retweet, yanıt, alıntı, bahsetme) kendi zamanlarıyla döner
    const items = await apiCall('/notifications');
    allNotifications = (items || []).map(n => ({
        type: n.type,
        user: n.actor,
        post: n.postId ? { id: n.postId, content: n.postContent } : null,
        target: n.targetPostId ? { id: n.targetPostId, content: n.targetContent } : null,
        timestamp: n.createdAt,
        read: !n.unread,
    }));
    displayNotifications();
}

function displayNotifications() {
    const container = document.getElementById('notifications-container');

    let notificationsToShow = allNotifications;

    if (currentTab === 'mentions') {
        notificationsToShow = allNotifications.filter(n => n.type === 'mention' || n.type === 'reply' || n.type === 'quote');
    }

    if (notificationsToShow.length === 0) {
        container.innerHTML = `
            <div class="empty-state">
                <span class="material-icons">notifications_none</span>
                <h3>Henüz bildirim yok</h3>
                <p>Beğeniler, retweetler, yanıtlar, alıntılar ve yeni takipçiler burada görünür.</p>
            </div>
        `;
        return;
    }

    container.innerHTML = notificationsToShow.map(notification => {
        return createNotificationHTML(notification);
    }).join('');
}

const NOTIF_KINDS = {
    follow:  { icon: 'person_add',          cls: 'follow',  text: 'seni takip etti' },
    like:    { icon: 'favorite',            cls: 'like',    text: 'tweetini beğendi' },
    retweet: { icon: 'autorenew',           cls: 'retweet', text: 'tweetini retweetledi' },
    reply:   { icon: 'chat_bubble',         cls: 'reply',   text: 'tweetine yanıt verdi' },
    quote:   { icon: 'edit_note',           cls: 'retweet', text: 'tweetini alıntıladı' },
    mention: { icon: 'alternate_email',     cls: 'reply',   text: 'senden bahsetti' },
    hakem:   { icon: 'gavel',               cls: 'hakem',   text: 'tweetine bir uyarı yazdı' },
};

function createNotificationHTML(n) {
    const user = n.user;
    const kind = NOTIF_KINDS[n.type] || NOTIF_KINDS.mention;
    const name = escapeHtml(user.displayName || user.username);
    const profileLink = `profile.html?username=${encodeURIComponent(user.username)}`;
    // Tıklayınca: yanıt/alıntı/bahsetme → o tweet; beğeni/retweet → benim tweetim; takip → profil
    const openId = (n.post && n.post.id) || (n.target && n.target.id);
    const link = openId ? `tweet.html?id=${openId}` : profileLink;
    const quoteOf = n.target && n.target.content
        ? `<div class="notification-post-preview">${escapeHtml(n.target.content)}</div>` : '';
    const own = n.post && n.post.content
        ? `<div class="notification-text-body">${escapeHtml(n.post.content)}</div>` : '';
    return `
        <div class="notification-item ${n.read ? '' : 'unread'}" onclick="handleNotificationClick('${link}')">
            <div class="notification-icon ${kind.cls}">
                <span class="material-icons" style="font-size: 20px;">${kind.icon}</span>
            </div>
            <div class="notification-content">
                <img src="${user.profileImageUrl || DEFAULT_AVATAR}" class="notification-avatar" alt=""
                     onclick="event.stopPropagation(); window.location.href='${profileLink}'">
                <div class="notification-text"><span class="username">${name}</span>${nameBadge(user)} ${kind.text}</div>
                <div class="notification-time">${formatTime(n.timestamp)}</div>
                ${own}${n.type === 'reply' || n.type === 'quote' || n.type === 'hakem' ? '' : quoteOf}
            </div>
            ${n.read ? '' : '<span class="unread-badge"></span>'}
        </div>
    `;
}

function handleNotificationClick(link) {
    window.location.href = link;
}

function switchNotificationTab(tab, element) {
    currentTab = tab;

    // Tab görünümünü güncelle
    document.querySelectorAll('.notification-tab').forEach(t => t.classList.remove('active'));
    element.classList.add('active');

    displayNotifications();
}

// Sayfa açılınca hepsi okundu sayılır (sunucuda); bu ziyarette "yeni" işaretleri görünür kalır
async function markAllAsRead() {
    await fetch(`${API_URL}/notifications/seen`, { method: 'POST', credentials: 'include' }).catch(() => null);
    const badge = document.getElementById('notification-badge');
    if (badge) badge.style.display = 'none';
}

function loadMyProfile() {
    if (currentUser) {
        window.location.href = `profile.html?username=${encodeURIComponent(currentUser.username)}`;
    }
}

init();
