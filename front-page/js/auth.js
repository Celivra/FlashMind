// 功能逻辑
const tabLogin = document.getElementById('tab-login');
const tabRegister = document.getElementById('tab-register');
const formLogin = document.getElementById('form-login');
const formRegister = document.getElementById('form-register');
const msg = document.getElementById('msg');

tabLogin.onclick = () => switchTab(true);
tabRegister.onclick = () => switchTab(false);

formLogin.onsubmit = async (e) => {
  e.preventDefault();
  showMessage();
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
  } catch (err) { showMessage(err.message); }
};

// 注册成功后接口会直接返回令牌和用户资料，无需再提交登录表单。
formRegister.onsubmit = async (e) => {
  e.preventDefault();
  showMessage();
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
  } catch (err) { showMessage(err.message); }
};

// 已登录直接跳转
if (getToken()) location.href = 'decks.html';

//------------------------------------------------------------------------------------------------------------
// 页面渲染与样式

function showMessage(message = '') {
  msg.textContent = message;
}

// 切换表单时清空上一次提交的错误提示。
function switchTab(isLogin) {
  tabLogin.classList.toggle('active', isLogin);
  tabRegister.classList.toggle('active', !isLogin);
  formLogin.style.display = isLogin ? '' : 'none';
  formRegister.style.display = isLogin ? 'none' : '';
  msg.textContent = '';
}
