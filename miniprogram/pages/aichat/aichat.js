// pages/aichat/aichat.js AI 健康咨询（症状问答·大模型）
const app = getApp();
const request = require('../../utils/request');

const QUICK_QUESTIONS = [
  '我发烧了怎么办？',
  '最近总是失眠睡不着',
  '跑步把脚崴了怎么处理',
  '经常头痛是什么原因'
];

const SOURCE_TAG = {
  LLM: { text: 'AI 大模型', color: '#2E8B57' },
  KB: { text: '知识库', color: '#8a6d3b' },
  OFF: { text: '提示', color: '#999' },
  '': { text: '', color: '#2E8B57' }
};

Page({
  data: {
    loading: true,
    messages: [],          // {id, role: user|ai, content, source, model}
    input: '',
    sending: false,
    scrollInto: '',
    quickQuestions: QUICK_QUESTIONS,
    showQuick: true
  },

  onLoad() {
    this.loadHistory();
  },

  // 回显历史咨询（时间升序）
  loadHistory() {
    request.get('/ai/chat/history?limit=30', {}, false)
      .then((list) => {
        // 每条历史展开为 user/AI 两轮，按时间交替
        const merged = [];
        (list || []).forEach((r) => {
          merged.push({ id: 'u-' + r.chatId, role: 'user', content: r.question });
          merged.push({
            id: 'a-' + r.chatId, role: 'ai', content: r.answer,
            source: r.source, model: r.model
          });
        });
        this.setData({ messages: merged, loading: false });
        this.scrollBottom();
      })
      .catch(() => this.setData({ loading: false }));
  },

  // 快捷问题
  onQuickTap(e) {
    if (this.data.sending) return; // 防连点重复请求
    const q = e.currentTarget.dataset.q;
    this.setData({ input: q, showQuick: false });
    this.send();
  },

  onInput(e) {
    this.setData({ input: e.detail.value });
  },

  // 点击发送
  onSend() {
    const text = (this.data.input || '').trim();
    if (!text || this.data.sending) return;
    this.setData({ showQuick: false });
    this.send(text);
  },

  send(text) {
    const question = (text || this.data.input || '').trim();
    if (!question) return;
    this.setData({
      input: '',
      sending: true,
      messages: this.data.messages.concat([
        { id: 'tmp-u-' + Date.now(), role: 'user', content: question },
        { id: 'tmp-ai-' + Date.now(), role: 'ai', content: '正在分析你的问题，请稍候…', typing: true }
      ])
    });
    this.scrollBottom();

    // 组装最近历史（不含刚发的这条）
    const history = this.buildHistory();
    request.post('/ai/chat', { question, history }, true)
      .then((data) => {
        const reply = data.reply || '抱歉，我没有理解你的问题，请换个方式描述症状。';
        this.replaceLastAi(reply, data.source || 'KB', data.model);
      })
      .catch(() => {
        this.replaceLastAi('网络异常，请稍后重试；如有不适请直接到校医院就诊。', 'OFF', '');
      })
      .then(() => this.setData({ sending: false }));
  },

  // 组装给后端的多轮历史（role 映射，去掉正在发送的当前问题）
  buildHistory() {
    const msgs = this.data.messages.filter((m) => !m.typing).slice();
    // 移除最后一条 user 消息（即当前问题，question 会单独作为参数传）
    for (let i = msgs.length - 1; i >= 0; i--) {
      if (msgs[i].role === 'user') {
        msgs.splice(i, 1);
        break;
      }
    }
    const list = [];
    msgs.forEach((m) => {
      list.push(m.role === 'user'
        ? { role: 'user', content: m.content }
        : { role: 'assistant', content: m.content });
    });
    return list.slice(-16); // 最多带 8 轮问答
  },

  replaceLastAi(content, source, model) {
    const messages = this.data.messages.slice();
    for (let i = messages.length - 1; i >= 0; i--) {
      if (messages[i].role === 'ai' && messages[i].typing) {
        messages[i] = {
          id: 'ai-' + Date.now() + '-' + i,
          role: 'ai',
          content,
          source: source || '',
          model: model || ''
        };
        break;
      }
    }
    this.setData({ messages });
    this.scrollBottom();
  },

  scrollBottom() {
    setTimeout(() => {
      this.setData({ scrollInto: 'bottom-' + this.data.messages.length });
    }, 50);
  }
});
