let currentUser = null;

document.addEventListener('DOMContentLoaded', async () => {
    currentUser = await loadUser();

    if (!currentUser) {
        window.location.href = 'index.html';
        return;
    }

    // Admin kontrolü  bu kısmı backend'den yapılacak ama frontend'de de kontrol edelim
    checkAdminAccess();
    loadDashboard();
    setupNavigation();
});

async function checkAdminAccess() {
    // apiCall hata fırlatmaz, null döner: admin olmayan kullanıcı sayfada kalmasın
    const res = await fetch(`${API_URL}/admin/stats`, { credentials: 'include' }).catch(() => null);
    if (!res || !res.ok) {
        window.location.href = res && res.status === 401 ? 'index.html' : 'home.html';
    }
}

// Admin işlemi: onay penceresi -> istek -> sunucunun mesajı (hata da başarı da) görünür
async function adminDo(path, method, { ask, okText = 'Onayla', success, body } = {}) {
    if (ask) {
        const ok = await openModerationModal({ title: ask.title, bodyHtml: `<p>${ask.text || ''}</p>`, confirmText: okText, cancelText: 'Vazgeç' });
        if (!ok) return null;
    }
    const opts = { method, credentials: 'include' };
    if (body) { opts.headers = { 'Content-Type': 'application/json' }; opts.body = JSON.stringify(body); }
    const res = await fetch(`${API_URL}${path}`, opts).catch(() => null);
    if (!res) { showToast('Sunucuya ulaşılamadı.'); return null; }
    const text = await res.text();
    let data = null; try { data = JSON.parse(text); } catch (e) { /* düz metin */ }
    if (!res.ok) { showToast((data && (data.error || data.message)) || text || 'İşlem yapılamadı'); return null; }
    if (success) showToast(success);
    return data || {};
}

function setupNavigation() {
    const navItems = document.querySelectorAll('.admin-nav-item[data-section]');
    navItems.forEach(item => {
        item.addEventListener('click', () => {
            const section = item.getAttribute('data-section');
            switchSection(section);

            navItems.forEach(nav => nav.classList.remove('active'));
            item.classList.add('active');
        });
    });
}

function switchSection(sectionName) {
    const sections = document.querySelectorAll('.section');
    sections.forEach(section => section.classList.remove('active'));

    const targetSection = document.getElementById(sectionName);
    if (targetSection) {
        targetSection.classList.add('active');

        // İlk defa yükleniyorsa veriyi çek
        if (sectionName === 'users' && !targetSection.dataset.loaded) {
            loadUsers();
            targetSection.dataset.loaded = 'true';
        } else if (sectionName === 'posts' && !targetSection.dataset.loaded) {
            loadPosts();
            targetSection.dataset.loaded = 'true';
        } else if (sectionName === 'moderation') {
            loadModeration();
        }
    }
}

async function loadDashboard() {
    const stats = await apiCall('/admin/stats');
    if (stats) {
        document.getElementById('stat-users').textContent = formatNumber(stats.totalUsers);
        document.getElementById('stat-posts').textContent = formatNumber(stats.totalPosts);
        document.getElementById('stat-likes').textContent = formatNumber(stats.totalLikes);
        document.getElementById('stat-retweets').textContent = formatNumber(stats.totalRetweets);
        document.getElementById('stat-active-today').textContent = formatNumber(stats.activeUsersToday);
        document.getElementById('stat-active-week').textContent = formatNumber(stats.activeUsersThisWeek);
    }

    loadTopUsers();
    loadTopPosts();
}

async function loadTopUsers() {
    const users = await apiCall('/admin/users/top-by-tweets?limit=10');
    const container = document.getElementById('top-users-tweets');

    if (!users || users.length === 0) {
        container.innerHTML = '<div class="loading">Kullanıcı bulunamadı</div>';
        return;
    }

    container.innerHTML = `
        <table>
            <thead>
                <tr>
                    <th>Kullanıcı adı</th>
                    <th>E-posta</th>
                    <th>Tweet</th>
                    <th>Takipçi</th>
                    <th>Durum</th>
                </tr>
            </thead>
            <tbody>
                ${users.map(user => `
                    <tr>
                        <td><strong>@${escapeHtml(user.username)}</strong></td>
                        <td>${escapeHtml(user.email)}</td>
                        <td>${user.tweetsCount}</td>
                        <td>${user.followersCount}</td>
                        <td>
                            ${user.enabled ? '<span class="badge success">Aktif</span>' : '<span class="badge danger">Devre dışı</span>'}
                            ${user.verified ? '<span class="badge primary">Doğrulanmış</span>' : ''}
                            ${user.isAdmin ? '<span class="badge primary">Admin</span>' : ''}
                        </td>
                    </tr>
                `).join('')}
            </tbody>
        </table>
    `;
}

async function loadTopPosts() {
    const posts = await apiCall('/admin/posts/top-by-likes?limit=10');
    const container = document.getElementById('top-posts-likes');

    if (!posts || posts.length === 0) {
        container.innerHTML = '<div class="loading">Tweet bulunamadı</div>';
        return;
    }

    container.innerHTML = `
        <table>
            <thead>
                <tr>
                    <th>ID</th>
                    <th>İçerik</th>
                    <th>Beğeni</th>
                    <th>Retweet</th>
                    <th>Yanıt</th>
                    <th>Tarih</th>
                </tr>
            </thead>
            <tbody>
                ${posts.map(post => `
                    <tr>
                        <td>#${post.id}</td>
                        <td>${escapeHtml(post.content.substring(0, 50))}${post.content.length > 50 ? '...' : ''}</td>
                        <td>${post.likeCount}</td>
                        <td>${post.retweetCount}</td>
                        <td>${post.replyCount}</td>
                        <td>${formatTime(post.createdAt)}</td>
                    </tr>
                `).join('')}
            </tbody>
        </table>
    `;
}

async function loadUsers() {
    const users = await apiCall('/admin/users');
    const container = document.getElementById('users-table');

    if (!users || users.length === 0) {
        container.innerHTML = '<div class="loading">Kullanıcı bulunamadı</div>';
        return;
    }

    container.innerHTML = `
        <table>
            <thead>
                <tr>
                    <th>ID</th>
                    <th>Kullanıcı adı</th>
                    <th>E-posta</th>
                    <th>Tweet</th>
                    <th>Takipçi</th>
                    <th>Durum</th>
                    <th>İşlem</th>
                </tr>
            </thead>
            <tbody>
                ${users.map(user => `
                    <tr>
                        <td>#${user.id}</td>
                        <td><strong>@${escapeHtml(user.username)}</strong></td>
                        <td>${escapeHtml(user.email)}</td>
                        <td>${user.tweetsCount}</td>
                        <td>${user.followersCount}</td>
                        <td>
                            ${user.enabled ? '<span class="badge success">Aktif</span>' : '<span class="badge danger">Devre dışı</span>'}
                            ${user.verified ? '<span class="badge primary">Doğrulanmış</span>' : ''}
                            ${user.isAdmin ? '<span class="badge primary">Admin</span>' : ''}
                        </td>
                        <td>
                            <button class="table-btn toggle" onclick="toggleUserStatus(${user.id})">
                                ${user.enabled ? 'Devre dışı bırak' : 'Etkinleştir'}
                            </button>
                            <button class="table-btn verify" onclick="toggleVerification(${user.id})">
                                ${user.verified ? 'Doğrulamayı kaldır' : 'Doğrula'}
                            </button>
                            <button class="table-btn verify" onclick="toggleAdmin(${user.id})">
                                ${user.isAdmin ? 'Adminliği kaldır' : 'Admin yap'}
                            </button>
                            <button class="table-btn delete" onclick="deleteUser(${user.id})">Sil</button>
                        </td>
                    </tr>
                `).join('')}
            </tbody>
        </table>
    `;
}

async function loadPosts() {
    const posts = await apiCall('/admin/posts');
    const container = document.getElementById('posts-table');

    if (!posts || posts.length === 0) {
        container.innerHTML = '<div class="loading">Tweet bulunamadı</div>';
        return;
    }

    container.innerHTML = `
        <table>
            <thead>
                <tr>
                    <th>ID</th>
                    <th>Kullanıcı</th>
                    <th>İçerik</th>
                    <th>Sınıf</th>
                    <th>Beğeni</th>
                    <th>Retweet</th>
                    <th>Tarih</th>
                    <th>İşlem</th>
                </tr>
            </thead>
            <tbody>
                ${posts.map(post => `
                    <tr>
                        <td>#${post.id}</td>
                        <td>#${post.userId}</td>
                        <td>${escapeHtml(post.content.substring(0, 80))}${post.content.length > 80 ? '...' : ''}</td>
                        <td>${moderationBadge(post)}</td>
                        <td>${post.likeCount}</td>
                        <td>${post.retweetCount}</td>
                        <td>${formatTime(post.createdAt)}</td>
                        <td>
                            <button class="table-btn delete" onclick="deletePost(${post.id})">Sil</button>
                        </td>
                    </tr>
                `).join('')}
            </tbody>
        </table>
    `;
}

async function toggleUserStatus(userId) {
    if (await adminDo(`/admin/users/${userId}/toggle-status`, 'POST', {
        ask: { title: 'Hesap durumu değişsin mi?', text: 'Askıya alınan kullanıcının açık oturumu hemen kapanır ve giriş yapamaz.' },
        success: 'Kullanıcı durumu güncellendi.' })) { loadUsers(); loadDashboard(); }
}

async function toggleVerification(userId) {
    if (await adminDo(`/admin/users/${userId}/toggle-verification`, 'POST', {
        ask: { title: 'Doğrulama durumu değişsin mi?' }, success: 'Doğrulama durumu güncellendi.' })) loadUsers();
}

async function toggleAdmin(userId) {
    if (await adminDo(`/admin/users/${userId}/toggle-admin`, 'POST', {
        ask: { title: 'Admin yetkisi değişsin mi?', text: 'Admin, tüm kullanıcıları ve tweetleri yönetebilir.' },
        success: 'Admin yetkisi güncellendi.' })) loadUsers();
}

async function deleteUser(userId) {
    if (await adminDo(`/admin/users/${userId}`, 'DELETE', {
        ask: { title: 'Kullanıcı kalıcı olarak silinsin mi?', text: 'Bu işlem geri alınamaz.' }, okText: 'Sil',
        success: 'Kullanıcı silindi.' })) { loadUsers(); loadDashboard(); }
}

async function deletePost(postId) {
    if (await adminDo(`/admin/posts/${postId}`, 'DELETE', {
        ask: { title: 'Tweet kalıcı olarak silinsin mi?', text: 'Bu işlem geri alınamaz.' }, okText: 'Sil',
        success: 'Tweet silindi.' })) { loadPosts(); loadDashboard(); }
}

async function exportUsersPDF() {
    try {
        const response = await fetch(`${API_URL}/admin/export/users/pdf`, {
            method: 'GET',
            credentials: 'include'
        });

        if (!response.ok) throw new Error('Export failed');

        const blob = await response.blob();
        const url = window.URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `users_${Date.now()}.pdf`;
        document.body.appendChild(a);
        a.click();
        window.URL.revokeObjectURL(url);
        document.body.removeChild(a);

        showExportResult('Users exported to PDF successfully!', 'success');
    } catch (error) {
        showExportResult('Failed to export users to PDF', 'error');
    }
}

async function exportPostsPDF() {
    try {
        const response = await fetch(`${API_URL}/admin/export/posts/pdf`, {
            method: 'GET',
            credentials: 'include'
        });

        if (!response.ok) throw new Error('Export failed');

        const blob = await response.blob();
        const url = window.URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `posts_${Date.now()}.pdf`;
        document.body.appendChild(a);
        a.click();
        window.URL.revokeObjectURL(url);
        document.body.removeChild(a);

        showExportResult('Posts exported to PDF successfully!', 'success');
    } catch (error) {
        showExportResult('Failed to export posts to PDF', 'error');
    }
}


function showExportResult(message, type) {
    const container = document.getElementById('export-result');
    const bgColor = type === 'success' ? 'rgba(0, 186, 124, 0.2)' :
                    type === 'error' ? 'rgba(249, 24, 128, 0.2)' :
                    'rgba(29, 155, 240, 0.2)';

    container.innerHTML = `
        <div style="padding: 16px; background: ${bgColor}; border-radius: 12px; color: #e7e9ea;">
            ${message}
        </div>
    `;
}

function formatNumber(num) {
    if (num >= 1000000) {
        return (num / 1000000).toFixed(1) + 'M';
    } else if (num >= 1000) {
        return (num / 1000).toFixed(1) + 'K';
    }
    return num.toString();
}

// ===================== MODERASYON =====================
async function loadModeration() {
    const [stats, queue] = await Promise.all([
        apiCall('/admin/moderation/stats'),
        apiCall('/admin/moderation/queue'),
    ]);
    renderModerationStats(stats);
    renderModerationQueue(queue);
}

function renderModerationStats(stats) {
    const el = document.getElementById('moderation-stats');
    if (!stats) { el.innerHTML = ''; return; }
    const card = (icon, label, value) => `
        <div class="stat-card">
            <span class="material-icons stat-icon">${icon}</span>
            <div class="stat-value">${formatNumber(value)}</div>
            <div class="stat-label">${label}</div>
        </div>`;
    const labelCards = Object.entries(stats.byLabel)
        .map(([k, v]) => card('label', (MODERATION_LABELS[k] ? MODERATION_LABELS[k].name : k), v)).join('');
    el.innerHTML =
        card('inbox', 'Kuyruktaki tweet', stats.queueSize) +
        card('hourglass_top', 'Onay bekleyen', stats.pending) +
        card('visibility_off', 'Kaldırılan', stats.hidden) +
        card('flag', 'Açık şikayet', stats.openReports) +
        card('block', 'Kısıtlı kullanıcı', stats.restrictedUsers) +
        card('edit_note', 'Etiket düzeltmesi', stats.corrections) +
        labelCards;
}

function renderModerationQueue(items) {
    const container = document.getElementById('moderation-queue');
    if (!items || items.length === 0) {
        container.innerHTML = '<div class="loading">Kuyruk boş</div>';
        return;
    }
    const labelOptions = (current) => Object.entries(MODERATION_LABELS)
        .map(([k, v]) => `<option value="${k}" ${k === current ? 'selected' : ''}>${v.name}</option>`).join('');
    container.innerHTML = `
        <table>
            <thead>
                <tr>
                    <th>Tweet</th>
                    <th>Kullanıcı</th>
                    <th>Model</th>
                    <th>Şikayet</th>
                    <th>Tarih</th>
                    <th>İşlem</th>
                </tr>
            </thead>
            <tbody>
                ${items.map(it => `
                    <tr>
                        <td style="max-width:360px; white-space:pre-wrap">${escapeHtml(it.content)}</td>
                        <td>@${escapeHtml(it.username)}<br><span style="color:#71767b; font-size:12px">${it.userStrikeCount} uyarı</span></td>
                        <td>${moderationBadge(it) || '<span style="color:#71767b">sınıfsız</span>'}</td>
                        <td>${it.openReportCount > 0
                            ? `${it.openReportCount}<br><span style="color:#71767b; font-size:12px">${it.reportCategories.map(c => MODERATION_LABELS[c] ? MODERATION_LABELS[c].name : c).join(', ')}</span>`
                            : '-'}</td>
                        <td>${formatTime(it.createdAt)}</td>
                        <td style="white-space:nowrap">
                            <button class="table-btn verify" onclick="moderationApprove(${it.postId})">Onayla</button>
                            <button class="table-btn delete" onclick="moderationRemove(${it.postId})">Kaldır</button>
                            <br>
                            <select class="mod-input" style="margin-top:6px; padding:4px; font-size:12px" onchange="moderationRelabel(${it.postId}, this.value)">
                                <option value="">Etiketi düzelt…</option>
                                ${labelOptions(null)}
                            </select>
                        </td>
                    </tr>
                `).join('')}
            </tbody>
        </table>
    `;
}

async function moderationApprove(postId) {
    if (await adminDo(`/admin/moderation/posts/${postId}/approve`, 'POST', { success: 'Tweet onaylandı ve yayında.' })) loadModeration();
}

async function moderationRemove(postId) {
    const res = await adminDo(`/admin/moderation/posts/${postId}/remove`, 'POST', {
        ask: { title: 'Tweet kaldırılsın mı?', text: 'Kullanıcıya bir uyarı yazılır; uyarı limiti dolarsa hesap geçici olarak kısıtlanır.' },
        okText: 'Kaldır', success: 'Tweet kaldırıldı.' });
    if (res && res.restrictedUntil) {
        showToast(`Kullanıcı uyarı limitine ulaştı: ${new Date(res.restrictedUntil).toLocaleString('tr-TR')} tarihine kadar kısıtlandı.`);
    }
    if (res) loadModeration();
}

async function moderationRelabel(postId, label) {
    if (!label) return;
    if (await adminDo(`/admin/moderation/posts/${postId}/relabel`, 'POST', { body: { label }, success: 'Etiket düzeltildi.' })) loadModeration();
}

async function runBackfill() {
    const res = await adminDo('/admin/moderation/backfill?max=1000', 'POST', {});
    if (res) showToast(`${res.classified} tweet etiketlendi.`);
    loadModeration();
}

function exportCorrections() {
    window.location.href = `${API_URL}/admin/moderation/corrections.csv`;
}
