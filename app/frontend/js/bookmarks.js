let currentUser = null;

document.addEventListener('DOMContentLoaded', async () => {
    currentUser = await loadUser();
    if (!currentUser) {
        window.location.href = 'index.html';
        return;
    }

    loadBookmarks();
    updateNotificationBadge();
});

async function loadBookmarks() {
    const bookmarks = await apiCall('/posts/bookmarked');

    const container = document.getElementById('bookmarks-feed');

    if (!bookmarks || bookmarks.length === 0) {
        container.innerHTML = `
            <div style="text-align: center; padding: 60px 20px; color: var(--text-2);">
                <span class="material-icons">bookmark_border</span>
                <h3>Yer işareti yok</h3>
                <p>Bir tweet'teki yer işareti simgesine dokunun; burada yalnızca siz görürsünüz.</p>
            </div>
        `;
        return;
    }

    container.innerHTML = bookmarks.map(post => `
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
                    <button class="action-btn bookmarked" onclick="event.stopPropagation(); toggleBookmark(${post.id}, this)"><span class="material-icons" style="font-size:18px">bookmark</span></button>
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
        const spans = btn.querySelectorAll("span");
        const count = spans[1];
        btn.classList.toggle('retweeted');
        count.textContent = res.retweetCount;
    }
}

async function toggleBookmark(postId, btn) {
    const res = await apiCall(`/posts/${postId}/bookmark`, 'POST');
    if(res) {
        // Remove from bookmarks feed
        const tweetElement = btn.closest('.tweet');
        if (tweetElement) {
            tweetElement.style.opacity = '0';
            setTimeout(() => {
                tweetElement.remove();
                // Check if no more bookmarks
                const container = document.getElementById('bookmarks-feed');
                if (container.children.length === 0) {
                    loadBookmarks();
                }
            }, 300);
        }
    }
}

function loadMyProfile() {
    if (currentUser && currentUser.username) {
        window.location.href = `profile.html?username=${encodeURIComponent(currentUser.username)}`;
    }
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
