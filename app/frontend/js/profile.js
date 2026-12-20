let currentUser = null;
let profileUser = null;
let isOwnProfile = false;

document.addEventListener('DOMContentLoaded', async () => {
    await loadCurrentUser();
    updateNotificationBadge();

    const params = new URLSearchParams(window.location.search);
    const username = params.get('username') || params.get('u');

    if (username) {
        await loadProfile(username);
    } else if (currentUser) {
        await loadProfile(currentUser.username);
    }

    loadWhoToFollow();
});

async function loadCurrentUser() {
    console.log('[Profile] Loading current user...');
    currentUser = await loadUser();
    console.log('[Profile] Current user:', currentUser);

    if (!currentUser) {
        console.error('[Profile] No current user, redirecting to login');
        window.location.href = 'index.html';
        return;
    }

    const sidebarName = document.getElementById('sidebar-name');
    const sidebarUsername = document.getElementById('sidebar-username');
    const sidebarAvatar = document.getElementById('sidebar-avatar');

    if (sidebarName) sidebarName.textContent = currentUser.displayName || currentUser.username;
    if (sidebarUsername) sidebarUsername.textContent = '@' + currentUser.username;
    if (sidebarAvatar && currentUser.profileImageUrl) {
        sidebarAvatar.src = currentUser.profileImageUrl;
    }

    // Show admin panel link if user is admin
    if (currentUser.isAdmin || currentUser.admin) {
        const adminLink = document.getElementById('admin-nav-link');
        if (adminLink) {
            adminLink.style.display = 'flex';
        }
    }
}


// Olmayan / askıya alınmış hesap: Twitter'daki gibi sayfa içinde söyle
function showProfileNotFound(username) {
    document.getElementById('header-name').textContent = 'Profil';
    const sub = document.getElementById('header-tweets'); if (sub) sub.textContent = '';
    document.getElementById('profile-name').textContent = '@' + username;
    ['profile-username', 'profile-bio'].forEach(id => { const el = document.getElementById(id); if (el) el.textContent = ''; });
    const meta = document.querySelector('.profile-meta'); if (meta) meta.style.display = 'none';
    const stats = document.querySelector('.profile-stats'); if (stats) stats.style.display = 'none';
    const tabs = document.querySelector('.profile-tabs, .tabs'); if (tabs) tabs.style.display = 'none';
    document.getElementById('action-btn').style.display = 'none';
    document.getElementById('profile-content').innerHTML = `
        <div class="empty-state"><span class="material-icons">person_off</span>
        <h3>Bu hesap mevcut değil</h3><p>Başka bir arama yapmayı deneyin.</p></div>`;
}

async function loadProfile(username) {
    console.log('[Profile] Loading profile for username:', username);
    try {
        profileUser = await apiCall(`/users/${encodeURIComponent(username)}`);
        console.log('[Profile] Profile data received:', profileUser);

        if (!profileUser || !profileUser.username) {
            showProfileNotFound(username);
            return;
        }

        isOwnProfile = currentUser && currentUser.username === profileUser.username;
        console.log('[Profile] Is own profile:', isOwnProfile);

        updateProfileUI();
        await switchTab('posts');
    } catch (e) {
        console.error('[Profile] Load profile error:', e);
        showToast('Profil yüklenemedi: ' + e.message);
    }
}


function updateProfileUI() {
    document.getElementById('header-name').textContent = profileUser.displayName || profileUser.username;
    document.getElementById('profile-name').textContent = profileUser.displayName || profileUser.username;
    document.getElementById('profile-name').insertAdjacentHTML('beforeend', nameBadge(profileUser));
    document.getElementById('profile-username').textContent = '@' + profileUser.username;

    // Show admin badge if user is admin
    if (profileUser.isAdmin || profileUser.admin) {
        const adminBadge = document.getElementById('admin-badge');
        if (adminBadge) {
            adminBadge.style.display = 'inline-block';
        }
    }

    if (profileUser.bio) {
        document.getElementById('profile-bio').textContent = profileUser.bio;
        document.getElementById('profile-bio').style.display = 'block';
    } else {
        document.getElementById('profile-bio').style.display = 'none';
    }

    // Konum ve web sitesi (yalnızca http/https bağlantı olarak)
    const locItem = document.getElementById('profile-location-item');
    if (locItem) {
        locItem.style.display = profileUser.location ? 'flex' : 'none';
        document.getElementById('profile-location').textContent = profileUser.location || '';
    }
    const webItem = document.getElementById('profile-website-item');
    if (webItem) {
        const w = profileUser.website || '';
        const safe = /^https?:\/\//i.test(w);
        webItem.style.display = safe ? 'flex' : 'none';
        const a = document.getElementById('profile-website');
        if (safe) { a.href = w; a.textContent = w.replace(/^https?:\/\//i, '').replace(/\/$/, ''); }
    }

    if (profileUser.createdAt) {
        const date = new Date(profileUser.createdAt);
        document.getElementById('profile-joined').textContent =
            date.toLocaleDateString('tr-TR', { month: 'long', year: 'numeric' }) + ' tarihinde katıldı';
    }

    document.getElementById('following-count').textContent = profileUser.followingCount || 0;
    document.getElementById('followers-count').textContent = profileUser.followersCount || 0;

    // Profile photo
    if (profileUser.profileImageUrl) {
        document.getElementById('profile-avatar').src = API_URL + profileUser.profileImageUrl;
    }

    // Banner photo
    const bannerEl = document.getElementById('profile-banner');
    if (profileUser.bannerImageUrl) {
        bannerEl.style.backgroundImage = `url(${API_URL}${profileUser.bannerImageUrl})`;
    }

    // Show/hide edit buttons for own profile
    if (isOwnProfile) {
        document.getElementById('edit-banner-btn').style.display = 'flex';
        document.getElementById('edit-avatar-btn').style.display = 'flex';
    }

    // Action button
    const actionBtn = document.getElementById('action-btn');
    if (isOwnProfile) {
        actionBtn.textContent = 'Profili düzenle';
        actionBtn.style.display = 'block';
    } else {
        actionBtn.style.display = 'block';
        renderFollowButton();
    }
    const fy = document.getElementById('follows-you');
    if (fy) fy.remove();
    if (!isOwnProfile && profileUser.followsYou) {
        document.getElementById('profile-username').insertAdjacentHTML('afterend', '<span id="follows-you" class="follows-you">Seni takip ediyor</span>');
    }
}


async function switchTab(tabName, element) {

    document.querySelectorAll('.tab').forEach(t => t.classList.remove('active'));
    if (element) element.classList.add('active');
    else document.querySelector(`.tab:nth-child(${tabName === 'posts' ? 1 : tabName === 'replies' ? 2 : tabName === 'media' ? 3 : 4})`).classList.add('active');

    const content = document.getElementById('profile-content');
    content.innerHTML = '<div class="skeleton"><i class="sk-a"></i><div style="flex:1"><i class="sk-l" style="width:40%"></i><i class="sk-l" style="width:85%"></i></div></div>';

    try {
        let posts = [];

        switch(tabName) {
            case 'posts':
                posts = await apiCall(`/posts/user/${encodeURIComponent(profileUser.username)}/timeline`);
                if (!posts) posts = [];
                document.getElementById('header-count').textContent = posts.filter(p => !p.retweetedBy).length + ' tweet';
                break;

            case 'replies':
                posts = await apiCall(`/posts/user/${encodeURIComponent(profileUser.username)}/replies`);
                if (!posts) posts = [];
                break;

            case 'media':
                posts = await apiCall(`/posts/user/${encodeURIComponent(profileUser.username)}/media`);
                if (!posts) posts = [];
                break;

            case 'likes':
                if (!isOwnProfile) {
                    content.innerHTML = '<div class="empty-state"><span class="material-icons">lock</span><p>Beğeniler gizli.</p></div>';
                    return;
                }
                posts = await apiCall(`/posts/liked`);
                if (!posts) posts = [];
                break;
        }

        renderPosts(posts);
    } catch (e) {
        console.error('Switch tab error:', e);
        content.innerHTML = '<div class="empty-state"><span class="material-icons">error</span><p>İçerik yüklenemedi. Sayfayı yenileyin.</p></div>';
    }
}

// Render posts
function renderPosts(posts) {
    const content = document.getElementById('profile-content');

    if (posts.length === 0) {
        content.innerHTML = '<div class="empty-state"><span class="material-icons">forum</span><p>Henüz tweet yok.</p></div>';
        return;
    }

    content.innerHTML = posts.map(createTweetHTML).join('');
}

// Create tweet HTML
function createTweetHTML(post) {
    const time = formatTime(post.createdAt);
    const avatar = post.user.profileImageUrl || DEFAULT_AVATAR;

    let media = '';
    if (post.media?.length) {
        media = '<div class="tweet-media">';
        post.media.forEach(m => {
            if (m.type === 'IMAGE') {
                media += `<img src="${API_URL}${m.url}" alt="media">`;
            } else {
                media += `<video src="${API_URL}${m.url}" controls></video>`;
            }
        });
        media += '</div>';
    }

    return `${retweetHeaderHtml(post)}
        <div class="tweet" onclick="window.location.href='tweet.html?id=${post.id}'">
            <img src="${avatar}" class="user-avatar-sm" onclick="event.stopPropagation(); window.location.href='profile.html?username=${encodeURIComponent(post.user.username)}'">
            <div class="tweet-content">
                <div class="tweet-header">
                    <span class="user-name">${esc(post.user.displayName || post.user.username)}</span>${nameBadge(post.user)}
                    <span class="username">@${escapeHtml(post.user.username)}</span>
                    <span>· ${time}</span>
                </div>
                ${tweetTextHtml(post)}
                ${media}
                <div class="tweet-actions">
                    <button onclick="event.stopPropagation(); window.location.href='tweet.html?id=${post.id}';" class="action-btn">
                        <span class="material-icons">chat_bubble_outline</span>
                        <span>${post.replyCount || 0}</span>
                    </button>
                    <button onclick="event.stopPropagation(); openRetweetMenu(${post.id}, this)" class="action-btn rt ${post.retweeted ? 'retweeted' : ''}">
                        <span class="material-icons">autorenew</span>
                        <span>${post.retweetCount || 0}</span>
                    </button>
                    <button onclick="event.stopPropagation(); toggleLike(${post.id}, this)" class="action-btn like ${post.liked ? 'liked' : ''}">
                        <span class="material-icons">${post.liked ? 'favorite' : 'favorite_border'}</span>
                        <span class="count">${post.likeCount || 0}</span>
                    </button>
                    <button onclick="event.stopPropagation(); toggleBookmark(${post.id}, this)" class="action-btn ${post.bookmarked ? 'bookmarked' : ''}">
                        <span class="material-icons">${post.bookmarked ? 'bookmark' : 'bookmark_border'}</span>
                    </button>
                    ${reportButton(post)}
                </div>
            </div>
        </div>
    `;
}

// Handle action button
async function handleAction() {
    if (isOwnProfile) {
        // Open edit profile modal
        openEditModal();
    } else {
        // Takip et / takibi bırak (sunucudaki gerçek duruma göre)
        const btn = document.getElementById('action-btn');
        btn.dataset.following = profileUser.following ? '1' : '0';
        const ok = await followUser(profileUser.username, btn);
        if (ok) {
            profileUser.following = !profileUser.following;
            profileUser.followersCount = Math.max(0, (profileUser.followersCount || 0) + (profileUser.following ? 1 : -1));
            document.getElementById('followers-count').textContent = profileUser.followersCount;
        }
        renderFollowButton();
    }
}

function renderFollowButton() {
    const btn = document.getElementById('action-btn');
    btn.classList.toggle('following', !!profileUser.following);
    btn.textContent = profileUser.following ? 'Takip ediliyor' : (profileUser.followsYou ? 'Sen de takip et' : 'Takip et');
    btn.onmouseenter = () => { if (profileUser.following) btn.textContent = 'Takibi bırak'; };
    btn.onmouseleave = () => { btn.textContent = profileUser.following ? 'Takip ediliyor' : (profileUser.followsYou ? 'Sen de takip et' : 'Takip et'); };
}

// Edit Profile Modal Functions
function openEditModal() {
    document.getElementById('edit-displayName').value = profileUser.displayName || '';
    document.getElementById('edit-bio').value = profileUser.bio || '';
    document.getElementById('edit-location').value = profileUser.location || '';
    document.getElementById('edit-website').value = profileUser.website || '';
    document.getElementById('edit-profile-modal').style.display = 'flex';
}

function closeEditModal() {
    document.getElementById('edit-profile-modal').style.display = 'none';
}

async function saveProfile() {
    const updateData = {
        displayName: document.getElementById('edit-displayName').value,
        bio: document.getElementById('edit-bio').value,
        location: document.getElementById('edit-location').value,
        website: document.getElementById('edit-website').value
    };

    const res = await fetch(`${API_URL}/users/profile`, {
        method: 'PUT', credentials: 'include',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(updateData),
    }).catch(() => null);
    if (!res) { showToast('Sunucuya ulaşılamadı.'); return; }
    if (!res.ok) { showToast((await res.text()) || 'Profil kaydedilemedi'); return; }
    closeEditModal();
    showToast('Profil güncellendi');
    await loadProfile(profileUser.username);
}

// Navigate
function loadMyProfile() {
    if (currentUser) {
        window.location.href = `profile.html?username=${encodeURIComponent(currentUser.username)}`;
    }
}

function handleLogout() {
    {
        apiCall('/auth/logout', 'POST')
            .finally(() => window.location.href = 'index.html');
    }
}

// Helpers
// formatTime is already defined in api.js

function esc(str) {
    if (!str) return '';
    const div = document.createElement('div');
    div.textContent = str;
    return div.innerHTML;
}

// Like/Retweet/Bookmark functions
async function toggleLike(postId, btn) {
    const data = await apiCall(`/posts/${postId}/like`, 'POST');
    if (data) {
        const icon = btn.querySelector('.material-icons');
        const countSpan = btn.querySelector('.count');

        // Backend'den gelen gerçek durumu kullan
        if (data.liked) {
            btn.classList.add('liked');
            icon.textContent = 'favorite';
        } else {
            btn.classList.remove('liked');
            icon.textContent = 'favorite_border';
        }

        if (countSpan) {
            countSpan.textContent = data.likeCount;
        }
    }
}

async function toggleRetweet(postId, btn) {
    const data = await apiCall(`/posts/${postId}/retweet`, 'POST');
    if (data) {
        const count = btn.querySelector('span:last-child');
        btn.classList.toggle('retweeted');
        count.textContent = data.retweetCount;
    }
}

async function toggleBookmark(postId, btn) {
    const data = await apiCall(`/posts/${postId}/bookmark`, 'POST');
    if (data) {
        const icon = btn.querySelector('.material-icons');
        // Backend'den gelen gerçek durumu kullan
        if (data.bookmarked) {
            btn.classList.add('bookmarked');
            icon.textContent = 'bookmark';
        } else {
            btn.classList.remove('bookmarked');
            icon.textContent = 'bookmark_border';
        }
    }
}

// Followers/Following Modal Functions
async function openFollowModal(type) {
    const modal = document.getElementById('follow-modal');
    const title = document.getElementById('follow-modal-title');
    const body = document.getElementById('follow-modal-body');

    // Set title
    title.textContent = type === 'followers' ? 'Takipçiler' : 'Takip edilenler';

    // Show modal
    modal.style.display = 'flex';

    // Load data
    body.innerHTML = '<p style="text-align: center; padding: 20px; color: var(--text-2);">Yükleniyor…</p>';

    try {
        const users = await apiCall(`/follow/${profileUser.username}/${type}`);

        if (!users || users.length === 0) {
            body.innerHTML = `
                <div style="text-align: center; padding: 40px 20px; color: var(--text-2);">
                    <span class="material-icons" style="font-size: 48px; color: var(--text-2);">person_outline</span>
                    <p style="margin-top: 16px; font-size: 15px;">${type === 'followers' ? 'Henüz takipçi yok' : 'Henüz kimse takip edilmiyor'}</p>
                </div>
            `;
            return;
        }

        // Render user list
        body.innerHTML = users.map(user => `
            <div style="padding: 12px 16px; border-bottom: 1px solid var(--sep); display: flex; align-items: center; gap: 12px; cursor: pointer; transition: background 0.2s;"
                 onmouseover="this.style.background='var(--hover)'"
                 onmouseout="this.style.background='transparent'"
                 onclick="window.location.href='profile.html?username=${encodeURIComponent(user.username)}'">
                <img src="${user.profileImageUrl || DEFAULT_AVATAR}"
                     style="width: 48px; height: 48px; border-radius: 50%;">
                <div style="flex: 1;">
                    <div style="font-weight: 700; color: var(--text-1);">${escapeHtml(user.displayName || user.username)}</div>
                    <div style="color: var(--text-2); font-size: 15px;">@${escapeHtml(user.username)}</div>
                    ${user.bio ? `<div style="color: var(--text-1); font-size: 15px; margin-top: 4px;">${escapeHtml(user.bio)}</div>` : ''}
                </div>
            </div>
        `).join('');
    } catch (e) {
        console.error('Load follow list error:', e);
        body.innerHTML = '<p style="text-align: center; padding: 20px; color: var(--red);">Liste yüklenemedi</p>';
    }
}

function closeFollowModal() {
    document.getElementById('follow-modal').style.display = 'none';
}

// Upload Profile Photo
async function uploadProfilePhoto(input) {
    const file = input.files[0];
    if (!file) return;

    // Check file size (max 5MB)
    if (file.size > 5 * 1024 * 1024) {
        showToast('Dosya 5 MB\'tan küçük olmalı');
        return;
    }

    // Check file type
    if (!file.type.startsWith('image/')) {
        showToast('Bir görsel dosyası seçin');
        return;
    }

    const formData = new FormData();
    formData.append('file', file);

    try {
        const response = await fetch(`${API_URL}/users/profile-photo`, {
            method: 'POST',
            credentials: 'include',
            body: formData
        });

        if (!response.ok) { showToast((await response.text()) || 'Dosya yüklenemedi'); input.value = ''; return; }

        const updatedUser = await response.json();

        // Update UI immediately
        document.getElementById('profile-avatar').src = API_URL + updatedUser.profileImageUrl;

        // Update sidebar avatar
        document.querySelectorAll('.my-avatar').forEach(img => {
            img.src = API_URL + updatedUser.profileImageUrl;
        });

        showToast('Profil fotoğrafı güncellendi');
    } catch (err) {
        console.error('Upload error:', err);
        showToast('Profil fotoğrafı yüklenemedi');
    }

    // Reset input
    input.value = '';
}

// Upload Banner Photo
async function uploadBannerPhoto(input) {
    const file = input.files[0];
    if (!file) return;

    // Check file size (max 5MB)
    if (file.size > 5 * 1024 * 1024) {
        showToast('Dosya 5 MB\'tan küçük olmalı');
        return;
    }

    // Check file type
    if (!file.type.startsWith('image/')) {
        showToast('Bir görsel dosyası seçin');
        return;
    }

    const formData = new FormData();
    formData.append('file', file);

    try {
        const response = await fetch(`${API_URL}/users/banner-photo`, {
            method: 'POST',
            credentials: 'include',
            body: formData
        });

        if (!response.ok) { showToast((await response.text()) || 'Dosya yüklenemedi'); input.value = ''; return; }

        const updatedUser = await response.json();

        // Update UI immediately
        const bannerEl = document.getElementById('profile-banner');
        bannerEl.style.backgroundImage = `url(${API_URL}${updatedUser.bannerImageUrl})`;

        showToast('Kapak fotoğrafı güncellendi');
    } catch (err) {
        console.error('Upload error:', err);
        showToast('Kapak fotoğrafı yüklenemedi');
    }

    // Reset input
    input.value = '';
}
// Who to follow widget
async function loadWhoToFollow() {
    const users = await apiCall('/users/suggestions?limit=3');
    if (!users || users.length === 0) {
        document.getElementById('who-to-follow').innerHTML =
            '<div style="text-align: center; padding: 20px; color: var(--text-2);">Şimdilik öneri yok</div>';
        return;
    }

    document.getElementById('who-to-follow').innerHTML = users.map(user => `
        <div class="follow-suggestion">
            <div class="follow-user" onclick="window.location.href='profile.html?username=${encodeURIComponent(user.username)}'" style="cursor: pointer;">
                <img src="${user.profileImageUrl ? API_URL + user.profileImageUrl : DEFAULT_AVATAR}" class="avatar-sm">
                <div>
                    <div class="name-sm">${escapeHtml(user.displayName || user.username)}${nameBadge(user)}</div>
                    <div class="username-sm">@${escapeHtml(user.username)}</div>
                </div>
            </div>
            <button class="follow-btn-sm" onclick="event.stopPropagation(); followUser('${user.username}', this)">Takip et</button>
        </div>
    `).join('');
}

function updateNotificationBadgeLegacy() {
    const unreadCount = parseInt(localStorage.getItem('unreadNotificationCount') || '0');
    const badge = document.getElementById('notification-badge');

    if (badge) {
        if (unreadCount > 0) {
            badge.textContent = unreadCount > 99 ? '99+' : unreadCount;
            badge.style.display = 'block';
        } else {
            badge.style.display = 'none';
        }
    }
}

// Retweet / alıntı sonrası "Tweetler" sekmesi güncel kalsın
window.onRetweetChanged = () => { if (isOwnProfile && document.querySelector('.tab.active') === document.querySelector('.tab')) switchTab('posts'); };
window.onQuotePosted = () => { if (isOwnProfile) switchTab('posts'); };
