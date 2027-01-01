requireLogin();

const params = new URLSearchParams(location.search);
const deckId = params.get('deckId');
document.getElementById('generate-cards').href = 'generation.html?deckId=' + encodeURIComponent(deckId);
if (!deckId) {
    alert('缺少卡组参数');
    location.href = 'decks.html';
    throw new Error('missing deckId');
}
document.getElementById('deck-title').textContent = decodeURIComponent(params.get('name') || '');

let currentPage = 1;
const pageSize = 10;

async function loadCards(page = 1) {
    currentPage = page;
    try {
        const data = await api(`/api/decks/${deckId}/cards?page=${page}&size=${pageSize}`);
        renderCards(data);
    } catch (err) { alert(err.message); }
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

function openCardModal() {
    document.getElementById('card-modal-title').textContent = '新建闪卡';
    document.getElementById('card-id').value = '';
    document.getElementById('card-question').value = '';
    document.getElementById('card-answer').value = '';
    document.getElementById('card-msg').textContent = '';
    document.getElementById('card-modal').style.display = 'flex';
}

async function openEditCard(id) {
    try {
        const card = await api(`/api/cards/${id}`);
        document.getElementById('card-modal-title').textContent = '编辑闪卡';
        document.getElementById('card-id').value = card.id;
        document.getElementById('card-question').value = card.question;
        document.getElementById('card-answer').value = card.answer;
        document.getElementById('card-msg').textContent = '';
        document.getElementById('card-modal').style.display = 'flex';
    } catch (err) { alert(err.message); }
}

function closeCardModal() { document.getElementById('card-modal').style.display = 'none'; }

async function saveCard() {
    const id = document.getElementById('card-id').value;
    const question = document.getElementById('card-question').value.trim();
    const answer = document.getElementById('card-answer').value.trim();
    const msgEl = document.getElementById('card-msg');
    if (!question || !answer) { msgEl.textContent = '问题和答案都不能为空'; return; }
    try {
        if (id) {
            await api(`/api/cards/${id}`, { method: 'PUT', body: JSON.stringify({ question, answer }) });
        } else {
            await api(`/api/decks/${deckId}/cards`, { method: 'POST', body: JSON.stringify({ question, answer }) });
        }
        closeCardModal();
        loadCards(currentPage);
    } catch (err) { msgEl.textContent = err.message; }
}

async function deleteCard(id) {
    if (!confirm('确定删除这张闪卡及其学习进度和复习记录？')) return;
    try {
        await api(`/api/cards/${id}`, { method: 'DELETE' });
        loadCards(currentPage);
    } catch (err) { alert(err.message); }
}

function escapeHtml(s) {
    return String(s ?? '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
}

loadCards(1);