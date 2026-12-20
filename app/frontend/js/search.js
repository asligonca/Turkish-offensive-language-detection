document.addEventListener('DOMContentLoaded', async () => {
    await loadUser();
    updateNotificationBadge();
});

let currentSearchType = 'tweets';
const q = new URLSearchParams(window.location.search).get('q');
const mainInput = document.getElementById('main-search-input');

if(q) {
    mainInput.value = q;
    performSearch(q, 'tweets');
}

mainInput.addEventListener('keypress', (e) => {
    if(e.key === 'Enter' && e.target.value.trim()) {
        performSearch(e.target.value, currentSearchType);
    }
});

function searchTab(type, element) {
    currentSearchType = type;
    document.querySelectorAll('.tab').forEach(t => t.classList.remove('active'));
    element.classList.add('active');

    const query = mainInput.value.trim();
    if (query) {
        performSearch(query, type);
    }
}

async function performSearch(query, type) {
    document.getElementById('search-results').innerHTML = '<div style="padding:40px; text-align:center; color:var(--text-2);">Searching...</div>';

    if(type === 'tweets') {
        const posts = await apiCall(`/search/tweets?q=${encodeURIComponent(query)}`);
        if (posts && posts.length > 0) {
            renderTweets(posts, 'search-results');
        } else {
            document.getElementById('search-results').innerHTML = '<div style="padding:40px; text-align:center; color:var(--text-2);">No posts found for "' + query + '"</div>';
        }
    } else {
        const users = await apiCall(`/search/users?query=${encodeURIComponent(query)}`);
        const container = document.getElementById('search-results');

        if (users && users.length > 0) {
            container.innerHTML = users.map(user => `
                <div class="tweet" onclick="window.location.href='profile.html?username=${encodeURIComponent(user.username)}'" style="cursor: pointer;">
                    <img src="${user.profileImageUrl || DEFAULT_AVATAR}" class="user-avatar-sm">
                    <div class="tweet-content">
                        <div style="font-weight:700; color: var(--text-1);">${escapeHtml(user.displayName || user.username)}</div>
                        <div style="color:var(--text-2); font-size: 15px;">@${escapeHtml(user.username)}</div>
                        ${user.bio ? `<div style="margin-top:8px; color: var(--text-1); font-size: 15px;">${escapeHtml(user.bio)}</div>` : ''}
                    </div>
                </div>
            `).join('');
        } else {
            container.innerHTML = '<div class="empty-state"><span class="material-icons">person_search</span><p>“' + escapeHtml(query) + '” için kişi bulunamadı.</p></div>';
        }
    }
}

// Profile'e git
function loadMyProfile() {
    loadUser().then(user => {
        if (user && user.username) {
            window.location.href = `profile.html?username=${encodeURIComponent(user.username)}`;
        }
    });
}

// Like/Retweet/Bookmark functions (if not already defined from home.js)
if (typeof toggleLike === 'undefined') {
    async function toggleLike(postId, btn) {
        const res = await apiCall(`/posts/${postId}/like`, 'POST');
        if(res) {
            const icon = btn.querySelector('.material-icons');
            const countSpan = btn.querySelector('.count');

            if (btn.classList.contains('liked')) {
                btn.classList.remove('liked');
                icon.textContent = 'favorite_border';
            } else {
                btn.classList.add('liked');
                icon.textContent = 'favorite';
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