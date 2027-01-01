// 功能逻辑
requireLogin();

const params = new URLSearchParams(location.search);
// 从卡组列表跳转时携带卡组 ID，生成页用同一 ID 预填目标卡组。
const deckId = params.get('deckId');
document.getElementById('generate-cards').href = 'generation.html?deckId=' + encodeURIComponent(deckId);
if (!deckId) {
    alert('缺少卡组参数');
    location.href = 'decks.html';
    throw new Error('missing deckId');
}
renderHeader();

let currentPage = 1;
const pageSize = 10;

async function loadCards(page = 1) {
    currentPage = page;
    try {
        const data = await api(`/api/decks/${deckId}/cards?page=${page}&size=${pageSize}`);
        renderCards(data);
    } catch (err) { alert(err.message); }
}

// 编辑前按 ID 获取详情，避免从带有来源标签的页面文本还原问题。
async function openEditCard(id) {
    try {
        const card = await api(`/api/cards/${id}`);
        openCardModal(card);
    } catch (err) { alert(err.message); }
}

// 新建和编辑共用弹窗，根据隐藏的闪卡 ID 选择创建或更新接口。
async function saveCard() {
    const id = document.getElementById('card-id').value;
    const question = document.getElementById('card-question').value.trim();
    const answer = document.getElementById('card-answer').value.trim();
    if (!question || !answer) { showMessage('问题和答案都不能为空'); return; }
    try {
        if (id) {
            await api(`/api/cards/${id}`, { method: 'PUT', body: JSON.stringify({ question, answer }) });
        } else {
            await api(`/api/decks/${deckId}/cards`, { method: 'POST', body: JSON.stringify({ question, answer }) });
        }
        closeCardModal();
        loadCards(currentPage);
    } catch (err) { showMessage(err.message); }
}

async function deleteCard(id) {
    if (!confirm('确定删除这张闪卡及其学习进度和复习记录？')) return;
    try {
        await api(`/api/cards/${id}`, { method: 'DELETE' });
        loadCards(currentPage);
    } catch (err) { alert(err.message); }
}

loadCards(1);

//------------------------------------------------------------------------------------------------------------
// 页面渲染与样式

function showMessage(message) {
    document.getElementById('card-msg').textContent = message;
}

function renderHeader() {
    document.getElementById('deck-title').textContent = decodeURIComponent(params.get('name') || '');
}

function renderCards(data) {
    const list = document.getElementById('card-list');
    if (!data.records.length) {
        list.innerHTML = '<div class="empty">该卡组还没有闪卡</div>';
    } else {
        list.innerHTML = data.records.map(c => `
      <div class="card-item">
        <div class="q">${escapeHtml(c.question)}
          ${c.sourceType === 1 ? '<span class="tag tag-ai">AI生成</span>' : '<span class="tag">手动</span>'}
        </div>
        <div class="a">${escapeHtml(c.answer)}</div>
        <div class="card-actions">
          <button class="btn-link" onclick="openEditCard(${c.id})">编辑</button>
          <button class="btn-danger" onclick="deleteCard(${c.id})">删除</button>
        </div>
      </div>`).join('');
    }
    renderPagination(data);
}

function renderPagination(data) {
    const totalPages = Math.ceil(data.total / data.size) || 1;
    document.getElementById('card-pagination').innerHTML = `
    <button ${data.page <= 1 ? 'disabled' : ''} onclick="loadCards(${data.page - 1})">上一页</button>
    <span>${data.page} / ${totalPages}（共 ${data.total} 条）</span>
    <button ${data.page >= totalPages ? 'disabled' : ''} onclick="loadCards(${data.page + 1})">下一页</button>`;
}

function openCardModal(card = null) {
    document.getElementById('card-modal-title').textContent = card ? '编辑闪卡' : '新建闪卡';
    document.getElementById('card-id').value = card?.id ?? '';
    document.getElementById('card-question').value = card?.question ?? '';
    document.getElementById('card-answer').value = card?.answer ?? '';
    document.getElementById('card-msg').textContent = '';
    document.getElementById('card-modal').style.display = 'flex';
}

function closeCardModal() { document.getElementById('card-modal').style.display = 'none'; }

// 问答内容可能包含 HTML 片段，拼接到列表模板前先转义。
function escapeHtml(s) {
    return String(s ?? '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
}
