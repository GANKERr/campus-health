/* common.js 管理后台公共逻辑 */
const API_BASE = 'http://localhost:8080';

/**
 * 统一请求
 */
async function api(url, method = 'GET', data = null) {
  const headers = { 'Content-Type': 'application/json' };
  const token = localStorage.getItem('adminToken');
  if (token) headers['Authorization'] = 'Bearer ' + token;

  const options = { method, headers };
  if (data) options.body = JSON.stringify(data);

  const res = await fetch(API_BASE + url, options);
  const result = await res.json();
  if (result.code === 401) {
    localStorage.removeItem('adminToken');
    localStorage.removeItem('adminUser');
    location.href = 'index.html';
    throw new Error('未登录');
  }
  if (result.code !== 200) {
    throw new Error(result.message || '请求失败');
  }
  return result.data;
}

/**
 * 登录检查（非登录页使用）
 */
function checkLogin() {
  const token = localStorage.getItem('adminToken');
  const user = JSON.parse(localStorage.getItem('adminUser') || 'null');
  if (!token || !user || user.role !== 'ADMIN') {
    location.href = 'index.html';
    return false;
  }
  return user;
}

/**
 * 渲染侧边栏并高亮当前菜单
 */
function renderSidebar(activeKey) {
  const menus = [
    { key: 'dashboard', url: 'dashboard.html', icon: '📊', text: '健康大屏' },
    { key: 'users', url: 'users.html', icon: '👥', text: '用户管理' },
    { key: 'records', url: 'records.html', icon: '📝', text: '健康数据' },
    { key: 'vaccines', url: 'vaccines.html', icon: '💉', text: '疫苗管理' },
    { key: 'physical', url: 'physical.html', icon: '🩺', text: '体检管理' },
    { key: 'announcements', url: 'announcements.html', icon: '📢', text: '公告管理' },
    { key: 'settings', url: 'system-settings.html', icon: '⚙️', text: '系统设置' },
    { key: 'ai-model', url: 'ai-model.html', icon: '🤖', text: 'AI 模型管理' }
  ];
  const sidebar = document.getElementById('sidebar');
  const user = JSON.parse(localStorage.getItem('adminUser') || '{}');
  sidebar.innerHTML = `
    <div class="logo"><span>🏥</span>校园健康管理后台</div>
    ${menus.map(m => `
      <a class="menu-item ${m.key === activeKey ? 'active' : ''}" href="${m.url}">
        <span class="m-icon">${m.icon}</span>${m.text}
      </a>`).join('')}
  `;
  const topbar = document.getElementById('topbar');
  if (topbar) {
    topbar.innerHTML = `
      <h2>${document.title}</h2>
      <div class="user-badge">
        <span>👤 ${user.userName || ''}（管理员）</span>
        <button class="logout-btn" onclick="doLogout()">退出登录</button>
      </div>
    `;
  }
}

/**
 * 退出登录
 */
function doLogout() {
  localStorage.removeItem('adminToken');
  localStorage.removeItem('adminUser');
  location.href = 'index.html';
}

/**
 * 轻提示
 */
function toast(msg, type = 'info') {
  let el = document.querySelector('.toast');
  if (!el) {
    el = document.createElement('div');
    el.className = 'toast';
    document.body.appendChild(el);
  }
  el.textContent = msg;
  el.classList.add('show');
  setTimeout(() => el.classList.remove('show'), 2000);
}

/**
 * 分页辅助：渲染页码
 */
function renderPagination(pageNum, pages, onPage) {
  return `
    <div class="pagination">
      <button ${pageNum <= 1 ? 'disabled' : ''} onclick="${onPage}(${pageNum - 1})">上一页</button>
      <span>第 ${pageNum} / ${Math.max(pages, 1)} 页</span>
      <button ${pageNum >= pages ? 'disabled' : ''} onclick="${onPage}(${pageNum + 1})">下一页</button>
    </div>
  `;
}

/**
 * 格式化日期
 */
function fmtDate(dateStr) {
  if (!dateStr) return '--';
  return String(dateStr).replace('T', ' ').substring(0, 19);
}

/**
 * 格式化日期（仅日期部分）
 */
function fmtDay(dateStr) {
  if (!dateStr) return '--';
  return String(dateStr).substring(0, 10);
}

/**
 * 下载文本文件
 */
function downloadFile(filename, content, mime = 'text/csv;charset=utf-8') {
  const blob = new Blob(['\ufeff' + content], { type: mime });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  a.click();
  URL.revokeObjectURL(url);
}

/**
 * 弹窗开关
 */
function openModal(id) { document.getElementById(id).classList.add('show'); }
function closeModal(id) { document.getElementById(id).classList.remove('show'); }
