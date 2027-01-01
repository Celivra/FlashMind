requireLogin();

let currentPage = 1;
const pageSize = 9;

const user = currentUser();
document.getElementById('user-info').textContent = user ? `你好，${user.nickname || user.username}` : '';

document.getElementById('btn-logout').onclick = () => { clearSession(); location.href = 'login.html'; };

async function loadDecks(page = 1) {
    currentPage = page;
    try {
        const data = await api(`/api/decks?page=${page}&size=${pageSize}`);
        renderDecks(data);
    } catch (err) { alert(err.message); }
}

function renderDecks(data) {
    const list = document.getElementById('deck-list');
    if (!data.records.length) {
        list.innerHTML = '<div class="empty">还没有卡组，点击右上角新建一个吧</div>';
    } else {
        list.innerHTML = data.records.map(d => `
      <div class="deck-card" data-id="${d.id}" data-name="${escapeHtml(d.name)}" data-desc="${escapeHtml(d.description || '')}">
        <h4>${escapeHtml(d.name)}</h4>
        <p>${escapeHtml(d.description || '暂无简介')}</p>
        <div class="deck-actions">
          <button class="btn-link" data-action="edit">编辑</button>
          <button class="btn-danger" data-action="delete">删除</button>
        </div>
      </div>`).join('');
        // 用事件委托取值，避免把卡组名拼进 onclick 字符串被引号截断。
        list.onclick = (e) => {
            const card = e.target.closest('.deck-card');
            if (!card) return;
            const id = card.dataset.id;
            const action = e.target.dataset.action;
            if (action === 'edit') openEditModal(id, card.dataset.name, card.dataset.desc);
            else if (action === 'delete') deleteDeck(id);
            else location.href = `cards.html?deckId=${id}&name=${encodeURIComponent(card.dataset.name)}`;
        };
    }
    renderPagination('deck-pagination', data, loadDecks);
}

function renderPagination(elId, data, onPage) {
    const totalPages = Math.ceil(data.total / data.size) || 1;
    document.getElementById(elId).innerHTML = `
    <button ${data.page <= 1 ? 'disabled' : ''} onclick="(${onPage.name})(${data.page - 1})">上一页</button>
    <span>${data.page} / ${totalPages}（共 ${data.total} 条）</span>
    <button ${data.page >= totalPages ? 'disabled' : ''} onclick="(${onPage.name})(${data.page + 1})">下一页</button>`;
}

function openCreateModal() {
    document.getElementById('deck-modal-title').textContent = '新建卡组';
    document.getElementById('deck-id').value = '';
    document.getElementById('deck-name').value = '';
    document.getElementById('deck-desc').value = '';
    document.getElementById('deck-msg').textContent = '';
    document.getElementById('deck-modal').style.display = 'flex';
}

function openEditModal(id, name, desc) {
    document.getElementById('deck-modal-title').textContent = '编辑卡组';
    document.getElementById('deck-id').value = id;
    document.getElementById('deck-name').value = name;
    document.getElementById('deck-desc').value = desc;
    document.getElementById('deck-msg').textContent = '';
    document.getElementById('deck-modal').style.display = 'flex';
}

function closeModal() { document.getElementById('deck-modal').style.display = 'none'; }

async function saveDeck() {
    const id = document.getElementById('deck-id').value;
    const name = document.getElementById('deck-name').value.trim();
    const description = document.getElementById('deck-desc').value.trim();
    const msgEl = document.getElementById('deck-msg');
    if (!name) { msgEl.textContent = '请输入卡组名称'; return; }
    try {
        if (id) {
            await api(`/api/decks/${id}`, { method: 'PUT', body: JSON.stringify({ name, description }) });
        } else {
            await api('/api/decks', { method: 'POST', body: JSON.stringify({ name, description }) });
        }
        closeModal();
        loadDecks(currentPage);
    } catch (err) { msgEl.textContent = err.message; }
}

async function deleteDeck(id) {
    if (!confirm('确定删除该卡组？组内闪卡、学习进度、复习记录和 AI 生成历史（含草稿）将一并删除。')) return;
    try {
        await api(`/api/decks/${id}`, { method: 'DELETE' });
        loadDecks(1);
    } catch (err) { alert(err.message); }
}

function escapeHtml(s) {
    return String(s ?? '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
}

loadDecks(1);