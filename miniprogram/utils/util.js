// utils/util.js 工具函数
/**
 * 格式化日期为 yyyy-MM-dd
 */
function formatDate(date) {
  if (!date) return '';
  if (typeof date === 'string') {
    date = new Date(date.replace(/-/g, '/'));
  }
  if (date instanceof Date && isNaN(date.getTime())) {
    return '';
  }
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, '0');
  const d = String(date.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

/**
 * 格式化日期时间为 yyyy-MM-dd HH:mm:ss
 */
function formatDateTime(date) {
  if (!date) return '';
  if (typeof date === 'string') {
    date = new Date(date.replace(/-/g, '/'));
  }
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, '0');
  const d = String(date.getDate()).padStart(2, '0');
  const h = String(date.getHours()).padStart(2, '0');
  const min = String(date.getMinutes()).padStart(2, '0');
  const s = String(date.getSeconds()).padStart(2, '0');
  return `${y}-${m}-${d} ${h}:${min}:${s}`;
}

/**
 * 获取前N天的日期
 */
function daysAgo(n) {
  const d = new Date();
  d.setDate(d.getDate() - n);
  return d;
}

/**
 * 获取今天的日期字符串
 */
function today() {
  return formatDate(new Date());
}

/**
 * 获取前N天日期字符串
 */
function todayMinus(n) {
  return formatDate(daysAgo(n));
}

/**
 * 角色中文映射
 */
function roleName(role) {
  const map = { STUDENT: '学生', STAFF: '教职工', ADMIN: '管理员' };
  return map[role] || role;
}

/**
 * 血型映射
 */
function bloodTypeName(type) {
  const map = { A: 'A型', B: 'B型', AB: 'AB型', O: 'O型', UNKNOWN: '未知' };
  return map[type] || '未知';
}

/**
 * 体检状态映射
 */
function examStatusName(status) {
  return status === 'ABNORMAL' ? '异常' : '正常';
}

/**
 * 消息类型映射
 */
function noticeTypeName(type) {
  const map = {
    SYSTEM: '系统通知',
    HEALTH_WARNING: '健康预警',
    VACCINE_REMIND: '疫苗提醒',
    EXAM_NOTICE: '体检通知'
  };
  return map[type] || '系统通知';
}

module.exports = {
  formatDate,
  formatDateTime,
  today,
  todayMinus,
  daysAgo,
  roleName,
  bloodTypeName,
  examStatusName,
  noticeTypeName
};
