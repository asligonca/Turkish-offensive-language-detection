const urlParams = new URLSearchParams(window.location.search);
const tweetId = urlParams.get('id');
let replyMediaFile = null;

document.addEventListener('DOMContentLoaded', async () => {
    await loadUser();
    updateNotificationBadge();
    if(tweetId) {
        loadTweetDetails();
        loadReplies();
    }


    document.getElementById('reply-file-upload').addEventListener('change', (e) => {
        const file = e.target.files[0];
        if(file) {
            replyMediaFile = file;
            const reader = new FileReader();
            reader.onload = (ev) => {
                document.getElementById('reply-media-preview').innerHTML =
                    `<div class="media-preview-container">
                        <img src="${ev.target.result}">
                        <button class="remove-media-btn" onclick="removeReplyMedia()">
                            <span class="material-icons" style="font-size: 18px;">close</span>
                        </button>
                    </div>`;
            }
            reader.readAsDataURL(file);
        }
    });

    const replyInput = document.getElementById('reply-input');
    const replyBtn = document.getElementById('reply-submit');

    replyInput.addEventListener('input', () => {
        if(replyInput.value.trim().length > 0 || replyMediaFile) {
            replyBtn.classList.add('active');
        } else {
            replyBtn.classList.remove('active');
        }
    });

    document.getElementById('reply-submit').addEventListener('click', async () => {
        const content = document.getElementById('reply-input').value;
        if(!content.trim() && !replyMediaFile) return;

        let mediaIds = [];

        if (replyMediaFile) {
            const formData = new FormData();
            formData.append('file', replyMediaFile);
            
            const mediaRes = await uploadMedia(formData);
            if (!mediaRes) return;
            mediaIds.push(mediaRes.id);
        }

        const res = await postWithModeration(`/posts/${tweetId}/reply`, {
            content: content,
            mediaIds: mediaIds
        });

        if(res) {
            document.getElementById('reply-input').value = '';
            document.getElementById('reply-media-preview').innerHTML = '';
            replyMediaFile = null;
            loadReplies();
            loadTweetDetails();
        }
    });
});

function removeReplyMedia() {
    replyMediaFile = null;
    document.getElementById('reply-media-preview').innerHTML = '';
    document.getElementById('reply-file-upload').value = '';
}

async function loadTweetDetails() {
    const post = await apiCall(`/posts/${tweetId}`);
    if(!post) return;

    const container = document.getElementById('tweet-detail');
    container.innerHTML = `
        <div class="tweet-detail-lg">
            <div class="td-user" onclick="window.location.href='profile.html?username=${encodeURIComponent(post.user.username)}'">
                <img src="${post.user.profileImageUrl || DEFAULT_AVATAR}" class="user-avatar-sm" style="width:48px; height:48px">
                <div>
                    <div style="font-weight:600">${escapeHtml(post.user.displayName || post.user.username)}${nameBadge(post.user)}</div>
                    <div style="color:var(--text-2); font-size: 15px;">@${escapeHtml(post.user.username)}</div>
                </div>
            </div>
            ${tweetTextHtml(post, 'td-text')}
            ${post.media && post.media.length > 0 ?
        `<div class="tweet-media" style="margin-bottom:16px">
                     ${post.media[0].type === 'IMAGE' ? `<img src="${API_URL}${post.media[0].url}">` : `<video controls src="${API_URL}${post.media[0].url}"></video>`}
                </div>` : ''}

            <div class="td-date">${formatDateTime(post.createdAt)}</div>

            <div class="td-stats">
                <div class="stat-box"><strong>${post.replyCount || 0}</strong> yanıt</div>
                <div class="stat-box"><strong id="stat-rt">${post.retweetCount || 0}</strong> retweet</div>
                <button class="stat-box stat-link" onclick="showQuotes()" ${post.quoteCount ? '' : 'disabled'}><strong id="stat-quote">${post.quoteCount || 0}</strong> alıntı</button>
                <div class="stat-box"><strong id="stat-like">${post.likeCount || 0}</strong> beğeni</div>
            </div>

            <div class="td-actions">
                <button class="action-btn" title="Yanıtla" onclick="const r = document.getElementById('reply-input'); r.scrollIntoView({ block: 'center' }); r.focus();">
                    <span class="material-icons">chat_bubble_outline</span>
                </button>
                <button class="action-btn rt ${post.retweeted ? 'retweeted' : ''}" onclick="openRetweetMenu(${post.id}, this)">
                    <span class="material-icons">autorenew</span>
                </button>
                <button class="action-btn like ${post.liked ? 'liked' : ''}" onclick="toggleLike(${post.id}, this)">
                    <span class="material-icons">${post.liked ? 'favorite' : 'favorite_border'}</span>
                </button>
                <button class="action-btn ${post.bookmarked ? 'bookmarked' : ''}" onclick="toggleBookmark(${post.id}, this)">
                    <span class="material-icons">${post.bookmarked ? 'bookmark' : 'bookmark_border'}</span>
                </button>
                ${reportButton(post)}
            </div>
        </div>
    `;
}

async function loadReplies() {
    const replies = await apiCall(`/posts/${tweetId}/replies`);
    if (replies && replies.length > 0) {
        renderTweets(replies, 'replies');
    } else {
        document.getElementById('replies').innerHTML = '<div class="empty-state"><p>Henüz yanıt yok. İlk yanıtı sen yaz.</p></div>';
    }
}

function renderTweets(posts, containerId) {
    const container = document.getElementById(containerId);
    if (!posts || posts.length === 0) {
        container.innerHTML = '<div style="padding:20px; text-align:center; color:var(--text-2);">Henüz yanıt yok. İlk yanıtı siz yazın.</div>';
        return;
    }

    // Hakaretli yanıtlar katlanır: "Göster"e basınca açılır
    container.innerHTML = posts.map(post => `
        ${post.collapsed ? `<div class="collapsed-reply" onclick="this.nextElementSibling.classList.remove('hidden-reply'); this.remove();">
            Bu yanıt hakaret içerebileceği için gizlendi · <b>Göster</b></div>` : ''}
        <div class="tweet ${post.collapsed ? 'hidden-reply' : ''} ${post.user.bot ? 'bot-tweet' : ''}" onclick="window.location.href='tweet.html?id=${post.id}'">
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
                    <button class="action-btn" onclick="event.stopPropagation(); toggleBookmark(${post.id}, this)"><span class="material-icons" style="font-size:18px">bookmark_border</span></button>
                    ${reportButton(post)}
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

        if (btn.classList.contains('liked')) {
            btn.classList.remove('liked');
            if (icon) icon.textContent = 'favorite_border';
        } else {
            btn.classList.add('liked');
            if (icon) icon.textContent = 'favorite';
        }

        if (countSpan) {
            countSpan.textContent = res.likeCount;
        }
        loadTweetDetails();
    }
}

async function toggleRetweet(postId, btn) {
    const res = await apiCall(`/posts/${postId}/retweet`, 'POST');
    if(res) {
        const spans = btn.querySelectorAll("span");
        const count = spans[1];
        btn.classList.toggle('retweeted');
        if (count) count.textContent = res.retweetCount;
        loadTweetDetails();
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


function formatDateTime(dateString) {
    const date = new Date(dateString);
    const time = date.toLocaleTimeString('tr-TR', { hour: '2-digit', minute: '2-digit' });
    const dateStr = date.toLocaleDateString('tr-TR', { day: 'numeric', month: 'long', year: 'numeric' });
    return `${time} · ${dateStr}`;
}

function loadMyProfile() {
    loadUser().then(user => {
        if (user && user.username) {
            window.location.href = `profile.html?username=${encodeURIComponent(user.username)}`;
        }
    });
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
// Retweet / alıntı sonrası detay sayılarını güncelle
window.onRetweetChanged = (id, data) => {
    if (String(id) === String(tweetId)) document.getElementById('stat-rt').textContent = data.retweetCount || 0;
};
window.onQuotePosted = () => loadTweetDetails();

// "N alıntı": bu tweet'i alıntılayanlar, yanıtların yerine listelenir
async function showQuotes() {
    const quotes = await apiCall(`/posts/${tweetId}/quotes`);
    const box = document.getElementById('replies');
    box.innerHTML = '';
    const head = document.createElement('div');
    head.className = 'list-subhead';
    head.innerHTML = '<strong>Alıntılar</strong><button class="link-btn" onclick="loadReplies()">Yanıtlara dön</button>';
    const list = document.createElement('div');
    list.id = 'quotes-list';
    box.append(head, list);
    if (quotes && quotes.length) renderTweets(quotes, 'quotes-list');
    else list.innerHTML = '<div class="empty-state"><p>Henüz alıntı yok.</p></div>';
    head.scrollIntoView({ block: 'start', behavior: 'smooth' });
}
