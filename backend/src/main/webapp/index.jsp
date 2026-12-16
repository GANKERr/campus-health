<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>校园健康管理系统 - 服务运行中</title>

<style>
    * { margin: 0; padding: 0; box-sizing: border-box; }
    body {
      font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', 'Microsoft YaHei', sans-serif;
      background: linear-gradient(135deg, #1f5c3f 0%, #2E8B57 50%, #4CAF7D 100%);
      min-height: 100vh;
      display: flex;
      align-items: center;
      justify-content: center;
      color: #333;
    }
    .card { background: #fff; border-radius: 16px; width: 640px; max-width: 92vw; padding: 40px 44px; box-shadow: 0 20px 60px rgba(0,0,0,0.3); }
    .logo { font-size: 48px; text-align: center; }
    h1 { text-align: center; font-size: 26px; color: #2E8B57; margin: 12px 0 4px; }
    .sub { text-align: center; color: #999; font-size: 13px; margin-bottom: 24px; }
    .status { display: flex; align-items: center; justify-content: center; gap: 8px; background: #e8f5e9; color: #2E8B57; border-radius: 24px; padding: 8px 20px; font-size: 14px; font-weight: 600; margin: 0 auto 24px; width: fit-content; }
    .dot { width: 10px; height: 10px; background: #2E8B57; border-radius: 50%; animation: pulse 1.2s infinite; }
    @keyframes pulse { 0%,100% {opacity:1} 50% {opacity:0.3} }
    .section { background: #f8faf9; border-radius: 10px; padding: 16px 20px; margin-bottom: 14px; }
    .section h3 { font-size: 14px; color: #2E8B57; margin-bottom: 10px; }
    .row { display: flex; justify-content: space-between; font-size: 13px; padding: 5px 0; color: #555; }
    .row .k { color: #999; }
    .row .v { font-family: Consolas, monospace; color: #2E8B57; }
    .footer { text-align: center; color: #bbb; font-size: 12px; margin-top: 20px; }
    .link { color: #2E8B57 !important; font-weight: 600; text-decoration: none; }
    .link:hover { color: #1f5c3f !important; text-decoration: underline; }
  </style>
</head>
<body>
  <div class="card">
    <div class="logo">🏥</div>
    <h1>校园健康管理系统</h1>
    <div class="sub">Campus Health Management System</div>

    <div class="status"><span class="dot"></span> 后端服务运行中 · 接口地址 http://localhost:8080</div>

    <div class="section">
      <h3>🔐 测试账号</h3>
      <div class="row"><span class="k">管理员</span><span class="v">admin / Admin@123456</span></div>
      <div class="row"><span class="k">学生</span><span class="v">20230001 / User@123456</span></div>
      <div class="row"><span class="k">教职工</span><span class="v">10001 / User@123456</span></div>
    </div>

    <div class="section">
      <h3>🖥️ 系统入口</h3>
      <div class="row"><span class="k">管理后台</span><a class="v link" href="${pageContext.request.contextPath}/admin-web/index.html" target="_blank">👉 点击打开管理后台</a></div>
      <div class="row"><span class="k">微信小程序</span><span class="v">微信开发者工具导入 miniprogram/</span></div>
    </div>

    <div class="section">
      <h3>⚙️ 技术栈</h3>
      <div class="row"><span class="k">后端</span><span class="v">Spring 5.3 + SpringMVC + MyBatis</span></div>
      <div class="row"><span class="k">数据库</span><span class="v">Oracle 21c (用户 health)</span></div>
      <div class="row"><span class="k">运行环境</span><span class="v">Tomcat 9.0 + JDK 17</span></div>
    </div>

    <div class="footer">校园健康管理系统 · SSM + Oracle + 微信小程序</div>
  </div>
</body>
</html>