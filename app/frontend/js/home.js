let selectedMediaFile = null;
let modalSelectedMediaFile = null;
let currentFeedTab = 'foryou';

document.addEventListener('DOMContentLoaded', async () => {
    const currentUser = await loadUser();

    // home.js arama sayfasında da yükleniyor (ortak tweet fonksiyonları için); akış yoksa burada dur
    if (!document.getElementById('feed')) return;

    // Show admin panel link if user is admin
    if (currentUser && (currentUser.isAdmin || currentUser.admin)) {
        const adminLink = document.getElementById('admin-nav-link');
        if (adminLink) {
            adminLink.style.display = 'flex';
        }
    }

    loadFeed();
    loadWhoToFollow();
    updateNotificationBadge();

    const input = document.getElementById('tweet-input');
    const btn = document.getElementById('tweet-submit');
    const charCounter = document.getElementById('char-counter');
    const maxChars = 280;

    input.addEventListener('input', () => {
        const length = input.value.length;
        charCounter.textContent = `${length}/${maxChars}`;

        if (length > maxChars) {
            charCounter.style.color = 'var(--red)';
            btn.disabled = true;
            btn.classList.remove('active');
        } else if (length > maxChars - 20) {
            charCounter.style.color = 'var(--orange)';
            if(input.value.trim().length > 0 || selectedMediaFile) {
                btn.disabled = false;
                btn.classList.add('active');
            }
        } else {
            charCounter.style.color = 'var(--text-2)';
            if(input.value.trim().length > 0 || selectedMediaFile) {
                btn.disabled = false;
                btn.classList.add('active');
            } else {
                btn.disabled = true;
                btn.classList.remove('active');
            }
        }
    });

    document.getElementById('file-upload').addEventListener('change', (e) => {
        const file = e.target.files[0];
        if(file) {
            selectedMediaFile = file;
            const reader = new FileReader();
            reader.onload = (ev) => {
                document.getElementById('media-preview').innerHTML =
                    `<div class="media-preview-container">
                        <img src="${ev.target.result}">
                        <button class="remove-media-btn" onclick="removeMedia()">
                            <span class="material-icons" style="font-size: 18px;">close</span>
                        </button>
                    </div>`;
                btn.classList.add('active');
            }
            reader.readAsDataURL(file);
        }
    });


    btn.addEventListener('click', async () => {
        await sendTweet(input, 'media-preview', selectedMediaFile, () => {
            selectedMediaFile = null;
            loadFeed();
        });
    });


    document.getElementById('modal-file-upload').addEventListener('change', (e) => {
        const file = e.target.files[0];
        if(file) {
            modalSelectedMediaFile = file;
            const reader = new FileReader();
            reader.onload = (ev) => {
                document.getElementById('modal-media-preview').innerHTML =
                    `<div class="media-preview-container">
                        <img src="${ev.target.result}">
                        <button class="remove-media-btn" onclick="removeModalMedia()">
                            <span class="material-icons" style="font-size: 18px;">close</span>
                        </button>
                    </div>`;
            }
            reader.readAsDataURL(file);
        }
    });


    document.getElementById('modal-tweet-submit').addEventListener('click', async () => {
        const modalInput = document.getElementById('modal-tweet-input');
        await sendTweet(modalInput, 'modal-media-preview', modalSelectedMediaFile, () => {
            modalSelectedMediaFile = null;
            closeTweetModal();
            loadFeed();
        });
    });
});

async function sendTweet(inputElement, previewElementId, mediaFile, callback) {
    const content = inputElement.value;
    let mediaIds = [];

    if (!content.trim() && !mediaFile) {
        return;
    }


    if (mediaFile) {
        const formData = new FormData();
        formData.append('file', mediaFile);
        
        const mediaRes = await uploadMedia(formData);
        if (!mediaRes) return;
        mediaIds.push(mediaRes.id);
    }

    // Moderasyon: hakaret içerebilecek tweet'te kullanıcıya sorulur (bkz. api.js postWithModeration)
    const postRes = await postWithModeration('/posts', {
        content: content,
        mediaIds: mediaIds
    });

    if(postRes) {
        inputElement.value = '';
        document.getElementById(previewElementId).innerHTML = '';
        // Reset character counter
        const charCounter = document.getElementById('char-counter');
        if (charCounter) {
            charCounter.textContent = '0/280';
            charCounter.style.color = 'var(--text-2)';
        }
        if (callback) callback();
    }
}

function removeMedia() {
    selectedMediaFile = null;
    document.getElementById('media-preview').innerHTML = '';
    document.getElementById('file-upload').value = '';
}

function removeModalMedia() {
    modalSelectedMediaFile = null;
    document.getElementById('modal-media-preview').innerHTML = '';
    document.getElementById('modal-file-upload').value = '';
}

function openTweetModal() {
    document.getElementById('tweet-modal').style.display = 'flex';
}

function closeTweetModal() {
    document.getElementById('tweet-modal').style.display = 'none';
    document.getElementById('modal-tweet-input').value = '';
    document.getElementById('modal-media-preview').innerHTML = '';
    modalSelectedMediaFile = null;
}

async function switchFeedTab(tabName, element) {
    currentFeedTab = tabName;


    document.querySelectorAll('.profile-tabs .tab').forEach(t => t.classList.remove('active'));
    element.classList.add('active');


    if (tabName === 'foryou') {
        loadFeed();
    } else {
        loadFollowingFeed();
    }
}

async function loadFeed() {
    const posts = await apiCall('/posts/random?limit=50');
    renderTweets(posts, 'feed');
}

async function loadFollowingFeed() {
    const posts = await apiCall('/posts/following');
    if (posts) {
        renderTweets(posts, 'feed');
    } else {
        const container = document.getElementById('feed');
        container.innerHTML = '<div style="padding:40px; text-align:center; color:var(--text-2);"><p>Bu özellik henüz backend\'de eklenmedi.</p><p style="font-size:14px; margin-top:8px;">GET /posts/following endpoint\'i gerekiyor.</p></div>';
    }
}

function renderTweets(posts, containerId) {
    const container = document.getElementById(containerId);
    if (!posts || posts.length === 0) {
        container.innerHTML = '<div class="empty-state"><span class="material-icons">forum</span><h3>Henüz tweet yok</h3><p>İlk tweet\'i siz atın; model her tweet\'i sınıflar.</p></div>';
        return;
    }

    container.innerHTML = posts.map(post => `
        <div class="tweet-wrapper">
            ${retweetHeaderHtml(post)}
            <div class="tweet" onclick="window.location.href='tweet.html?id=${post.id}'">
                <img src="${post.user.profileImageUrl || DEFAULT_AVATAR}" class="user-avatar-sm" onclick="event.stopPropagation(); window.location.href='profile.html?username=${encodeURIComponent(post.user.username)}'">
                <div class="tweet-content">
                <div class="tweet-header">
                    <span class="user-name">${escapeHtml(post.user.displayName || post.user.username)}</span>${nameBadge(post.user)}
                    <span>@${escapeHtml(post.user.username)}</span>
                    <span>· ${formatTime(post.createdAt)}</span>
                </div>
                ${tweetTextHtml(post)}
                ${post.media && post.media.length > 0 ?
        `<div class="tweet-media">
                        ${post.media[0].type === 'IMAGE' ? `<img src="${API_URL}${post.media[0].url}">` : `<video controls src="${API_URL}${post.media[0].url}"></video>`}
                    </div>` : ''}
                
                <div class="tweet-actions">
                    <button class="action-btn" onclick="event.stopPropagation(); window.location.href='tweet.html?id=${post.id}';"><span class="material-icons" style="font-size:18px">chat_bubble_outline</span> <span>${post.replyCount || 0}</span></button>
                    <button class="action-btn rt ${post.retweeted ? 'retweeted' : ''}" onclick="event.stopPropagation(); openRetweetMenu(${post.id}, this)">
                        <span class="material-icons" style="font-size:18px">autorenew</span> <span>${post.retweetCount || 0}</span>
                    </button>
                    <button class="action-btn like ${post.liked ? 'liked' : ''}" onclick="event.stopPropagation(); toggleLike(${post.id}, this)">
                        <span class="material-icons" style="font-size:18px">${post.liked ? 'favorite' : 'favorite_border'}</span> <span class="count">${post.likeCount || 0}</span>
                    </button>
                    <button class="action-btn ${post.bookmarked ? 'bookmarked' : ''}" onclick="event.stopPropagation(); toggleBookmark(${post.id}, this)"><span class="material-icons" style="font-size:18px">${post.bookmarked ? 'bookmark' : 'bookmark_border'}</span></button>
                    ${reportButton(post)}
                </div>
            </div>
            </div>
        </div>
    `).join('');
}


async function toggleLike(postId, btn) {
    const res = await apiCall(`/posts/${postId}/like`, 'POST');

    if(res) {
        const icon = btn.querySelector('.material-icons');
        const countSpan = btn.querySelector('.count');

        if (res.liked) {
            btn.classList.add('liked');
            icon.textContent = 'favorite';
        } else {
            btn.classList.remove('liked');
            icon.textContent = 'favorite_border';
        }

        if (countSpan) {
            countSpan.textContent = res.likeCount;
        }
    }
}

async function toggleRetweet(postId, btn) {
    const res = await apiCall(`/posts/${postId}/retweet`, 'POST');
    if(res) {
        const count = btn.querySelector('span:last-child');
        btn.classList.toggle('retweeted');
        count.textContent = res.retweetCount;
    }
}

async function toggleBookmark(postId, btn) {
    const res = await apiCall(`/posts/${postId}/bookmark`, 'POST');
    if(res) {
        const icon = btn.querySelector('.material-icons');
        if (btn.classList.contains('bookmarked')) {
            btn.classList.remove('bookmarked');
            icon.textContent = 'bookmark_border';
        } else {
            btn.classList.add('bookmarked');
            icon.textContent = 'bookmark';
        }
    }
}


function loadMyProfile() {
    loadUser().then(user => {
        if (user && user.username) {
            window.location.href = `profile.html?username=${encodeURIComponent(user.username)}`;
        }
    });
}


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
// Retweet / alıntı sonrası akışı yenile (retweet en üste çıkar)
window.onRetweetChanged = (id, data) => { if (data.retweeted) (currentFeedTab === 'following' ? loadFollowingFeed() : loadFeed()); };
window.onQuotePosted = () => (currentFeedTab === 'following' ? loadFollowingFeed() : loadFeed());
