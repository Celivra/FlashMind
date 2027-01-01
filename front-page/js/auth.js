const tabLogin = document.getElementById('tab-login');
const tabRegister = document.getElementById('tab-register');
const formLogin = document.getElementById('form-login');
const formRegister = document.getElementById('form-register');
const msg = document.getElementById('msg');

tabLogin.onclick = () => switchTab(true);
tabRegister.onclick = () => switchTab(false);

function switchTab(isLogin) {
  tabLogin.classList.toggle('active', isLogin);
  tabRegister.classList.toggle('active', !isLogin);
  formLogin.style.display = isLogin ? '' : 'none';
  formRegister.style.display = isLogin ? 'none' : '';
  msg.textContent = '';
}

formLogin.onsubmit = async (e) => {
  e.preventDefault();
  msg.textContent = '';
  try {
    const data = await api('/api/auth/login', {
      method: 'POST',
      body: JSON.stringify({
        username: document.getElementById('login-username').value.trim(),
        password: document.getElementById('login-password').value
      })
    });
    saveSession(data.token, data.user);
    location.href = 'decks.html';
  } catch (err) { msg.textContent = err.message; }
};

formRegister.onsubmit = async (e) => {
  e.preventDefault();
  msg.textContent = '';
  const body = {
    username: document.getElementById('reg-username').value.trim(),
    password: document.getElementById('reg-password').value,
    nickname: document.getElementById('reg-nickname').value.trim(),
    email: document.getElementById('reg-email').value.trim()
  };
  try {
    const data = await api('/api/auth/register', { method: 'POST', body: JSON.stringify(body) });
    saveSession(data.token, data.user);
    location.href = 'decks.html';
  } catch (err) { msg.textContent = err.message; }
};

// 已登录直接跳转
if (getToken()) location.href = 'decks.html';
