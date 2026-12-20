let currentUser = null;
let currentConversationUsername = null;

document.addEventListener('DOMContentLoaded', async () => {
    currentUser = await loadUser();
    if (!currentUser) {
        window.location.href = 'index.html';
        return;
    }

    // Update sidebar
    const myNameElements = document.querySelectorAll('.my-name');
    const myUsernameElements = document.querySelectorAll('.my-username');
    const myAvatarElements = document.querySelectorAll('.my-avatar');

    myNameElements.forEach(el => el.textContent = currentUser.displayName || currentUser.username);
    myUsernameElements.forEach(el => el.textContent = '@' + currentUser.username);
    myAvatarElements.forEach(el => {
        if (currentUser.profileImageUrl) {
            el.src = currentUser.profileImageUrl;
        }
    });

    loadConversations();
    updateNotificationBadge();
});

async function loadConversations() {
    const [conversations, requests] = await Promise.all([
        apiCall('/messages/conversations'),
        apiCall('/messages/requests'),
    ]);

    const container = document.getElementById('conversations-list');
    const requestsBanner = renderRequestsBanner(requests);

    if (!conversations || conversations.length === 0) {
        container.innerHTML = requestsBanner + `
            <div class="empty-state">
                <span class="material-icons">chat_bubble_outline</span>
                <h3>Gelen kutunuz boş</h3>
                <p>Bir kişiye özel mesaj gönderin. Takip etmediğiniz birinden gelen hakaretli mesajlar ayrı bir istek kutusunda bekler.</p>
                <button onclick="openNewMessageModal()" class="post-btn-sm" style="margin-top: 8px;">Mesaj yaz</button>
            </div>
        `;
        return;
    }

    container.innerHTML = requestsBanner + conversations.map(conv => `
        <div class="conversation-item${conv.otherUser.username === currentConversationUsername ? ' selected' : ''}" onclick="openConversation('${escapeHtml(conv.otherUser.username)}')">
            <img src="${conv.otherUser.profileImageUrl || DEFAULT_AVATAR}" class="user-avatar-sm" style="width:44px;height:44px" alt="">
            <div style="flex: 1; min-width: 0;">
                <div class="conv-top">
                    <div class="conv-name">${escapeHtml(conv.otherUser.displayName || conv.otherUser.username)} <span class="conv-handle">@${escapeHtml(conv.otherUser.username)}</span></div>
                    <div class="conv-time">${formatTime(conv.lastMessageTime)}</div>
                </div>
                <div class="conv-last">${escapeHtml(conv.lastMessage)}</div>
                ${conv.unreadCount > 0 ? `<span class="unread-pill">${conv.unreadCount} yeni</span>` : ''}
            </div>
        </div>
    `).join('');
}

// ===================== Mesaj istekleri =====================
// Takip etmediğiniz birinden gelen ve model tarafından hakaretli bulunan mesajlar burada bekler.
function renderRequestsBanner(requests) {
    if (!requests || requests.length === 0) return '';
    const senders = new Set(requests.map(r => r.senderId)).size;
    return `
        <div class="dm-requests-banner" onclick="showMessageRequests()">
            <span class="material-icons" style="color:var(--red)">shield</span>
            <div style="flex:1">
                <div style="font-weight:600">Mesaj istekleri</div>
                <div class="muted" style="font-size:13px">${senders} kişiden ${requests.length} filtrelenmiş mesaj</div>
            </div>
            <span class="material-icons muted">chevron_right</span>
        </div>`;
}

async function showMessageRequests() {
    const requests = await apiCall('/messages/requests');
    const container = document.getElementById('conversations-list');
    if (!requests || requests.length === 0) {
        loadConversations();
        return;
    }
    container.innerHTML = `
        <div class="dm-requests-banner" onclick="loadConversations()">
            <span class="material-icons">arrow_back</span>
            <div style="font-weight:600">Mesaj istekleri</div>
        </div>
        <div class="mod-muted" style="padding:4px 16px 12px">
            Takip etmediğiniz kişilerden gelen ve hakaret içerebileceği için filtrelenen mesajlar. ${MODERATION_DISCLAIMER}
        </div>` + requests.map(r => `
        <div class="conversation-item" style="cursor:default">
            <img src="${r.sender && r.sender.profileImageUrl || DEFAULT_AVATAR}" class="user-avatar-sm" style="width:44px;height:44px" alt="">
            <div style="flex: 1; min-width: 0;">
                <div style="display:flex; justify-content:space-between">
                    <div class="conv-name">@${escapeHtml(r.sender ? r.sender.username : '?')}</div>
                    <div class="conv-time">${formatTime(r.createdAt)}</div>
                </div>
                <div class="sensitive-blur" title="Görmek için tıklayın" onclick="this.classList.remove('sensitive-blur')"
                     style="margin-top:4px">${escapeHtml(r.content)}</div>
                ${moderationBadge({ moderationLabel: r.moderationLabel })}
                <div style="display:flex; gap:8px; margin-top:8px">
                    <button class="mod-btn secondary" onclick="acceptMessageRequest(${r.id})">Kabul et</button>
                    <button class="mod-btn secondary btn-danger" onclick="deleteMessageRequest(${r.id})">Sil</button>
                </div>
            </div>
        </div>`).join('');
}

async function acceptMessageRequest(messageId) {
    await apiCall(`/messages/requests/${messageId}/accept`, 'POST');
    showMessageRequests();
}

async function deleteMessageRequest(messageId) {
    await apiCall(`/messages/requests/${messageId}`, 'DELETE');
    showMessageRequests();
}

async function openConversation(username) {
    currentConversationUsername = username;

    // Get user info
    const userInfo = await apiCall(`/users/${encodeURIComponent(username)}`);

    if (!userInfo) {
        showToast('Kullanıcı bulunamadı');
        return;
    }

    // Update conversation header
    document.getElementById('conv-avatar').src = userInfo.profileImageUrl || DEFAULT_AVATAR;
    document.getElementById('conv-name').textContent = userInfo.displayName || userInfo.username;
    document.getElementById('conv-username').textContent = '@' + userInfo.username;

    // Show conversation view
    document.getElementById('conversation-view').style.display = 'flex';
    document.getElementById('conversation-view').classList.add('open');
    document.getElementById('conversation-empty')?.style.setProperty('display', 'none');
    document.querySelector('.conversation-panel')?.classList.remove('is-empty');

    // Load messages
    await loadMessages(username);

    // Mark as read
    await apiCall(`/messages/read/${encodeURIComponent(username)}`, 'POST');

    // Reload conversations to update unread count
    loadConversations();
}

async function loadMessages(username) {
    const messages = await apiCall(`/messages/conversation/${encodeURIComponent(username)}`);

    const container = document.getElementById('messages-container');

    if (!messages || messages.length === 0) {
        container.innerHTML = '<div class="conv-empty"><p>Henüz mesaj yok. İlk mesajı siz yazın.</p></div>';
        return;
    }

    container.innerHTML = messages.map(msg => {
        const isSent = msg.senderId === currentUser.id;
        return `
            <div class="message-row ${isSent ? 'mine' : 'theirs'}">
                <div class="bubble">${escapeHtml(msg.content)}</div>
                <div class="message-time">${formatTime(msg.createdAt)}${isSent && msg.request ? ' · <span class="dm-filtered" title="' + MODERATION_DISCLAIMER + '">alıcının istek kutusunda</span>' : ''}</div>
            </div>
        `;
    }).join('');

    // Scroll to bottom
    container.scrollTop = container.scrollHeight;
}

function closeConversation() {
    document.getElementById('conversation-view').style.display = 'none';
    document.getElementById('conversation-view').classList.remove('open');
    document.getElementById('conversation-empty')?.style.removeProperty('display');
    document.querySelector('.conversation-panel')?.classList.add('is-empty');
    currentConversationUsername = null;
    loadConversations();
}

async function sendMessage() {
    const input = document.getElementById('message-input');
    const content = input.value.trim();

    if (!content || !currentConversationUsername) return;

    const result = await dmSend(currentConversationUsername, content);
    if (result) {
        input.value = '';
        await loadMessages(currentConversationUsername);
        loadConversations();
    }
}

// Mesaj gönderir; hata olursa sunucunun mesajını gösterir (olmayan kullanıcı, kısıtlı hesap...).
// Hakaretli mesaj, alıcı göndereni takip etmiyorsa alıcının "Mesaj istekleri" kutusuna düşer: gönderene söylenir.
async function dmSend(receiverUsername, content) {
    // Model mesajı hakaret/tehdit/aşağılama sayarsa sunucu 409 döner; gönderene sorulur
    const data = await postWithModeration('/messages', { receiverUsername, content }, {
        title: 'Bu mesaj karşı tarafı incitebilir',
        confirmText: 'Yine de gönder',
    });
    if (data && data.request) {
        const name = MODERATION_LABELS[data.moderationLabel] ? MODERATION_LABELS[data.moderationLabel].name : 'hakaret';
        showToast(`Mesajınız "${name}" olarak işaretlendi ve alıcının Mesaj istekleri kutusuna gönderildi.`);
    }
    return data;
}

// New message modal
function openNewMessageModal() {
    document.getElementById('new-message-modal').style.display = 'flex';
}

function closeNewMessageModal() {
    document.getElementById('new-message-modal').style.display = 'none';
    document.getElementById('new-message-to').value = '';
    document.getElementById('new-message-content').value = '';
}

async function sendNewMessage() {
    // "@deniz" ya da "deniz" yazılabilir
    const to = document.getElementById('new-message-to').value.trim().replace(/^@/, '');
    const content = document.getElementById('new-message-content').value.trim();

    if (!to || !content) {
        showToast('Alıcı ve mesaj alanlarını doldurun');
        return;
    }
    if (currentUser && to.toLowerCase() === currentUser.username.toLowerCase()) {
        showToast('Kendinize mesaj gönderemezsiniz');
        return;
    }

    const result = await dmSend(to, content);
    if (result) {
        closeNewMessageModal();
        loadConversations();
        openConversation(to);
    }
}

// Enter key to send
document.addEventListener('keypress', (e) => {
    if (e.key === 'Enter' && document.getElementById('message-input') === document.activeElement) {
        sendMessage();
    }
});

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
