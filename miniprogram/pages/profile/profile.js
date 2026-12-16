// pages/profile/profile.js 健康档案页
const app = getApp();
const request = require('../../utils/request');
const util = require('../../utils/util');

Page({
  data: {
    util,
    profile: null,
    height: '',
    weight: '',
    bloodType: '',
    allergy: '',
    medicalHistory: '',
    emergencyContact: '',
    emergencyPhone: '',
    bmi: '',
    bmiLevel: '',
    bloodTypes: ['A', 'B', 'AB', 'O', 'UNKNOWN'],
    bloodTypeIndex: -1
  },

  onLoad() {
    if (!app.checkLogin()) return;
    this.loadProfile();
  },

  loadProfile() {
    request.get('/profile', {}, false)
      .then((profile) => {
        if (profile) {
          this.setData({
            profile,
            height: profile.height ? String(profile.height) : '',
            weight: profile.weight ? String(profile.weight) : '',
            bloodType: profile.bloodType || '',
            allergy: profile.allergy || '',
            medicalHistory: profile.medicalHistory || '',
            emergencyContact: profile.emergencyContact || '',
            emergencyPhone: profile.emergencyPhone || '',
            bmi: profile.bmi ? String(profile.bmi) : '',
            bloodTypeIndex: profile.bloodType ? this.data.bloodTypes.indexOf(profile.bloodType) : -1
          });
          this.calcBmiLevel(profile.bmi);
        }
      })
      .catch(() => {});
  },

  onHeight(e) { this.setData({ height: e.detail.value }); },
  onWeight(e) { this.setData({ weight: e.detail.value }); },
  onAllergy(e) { this.setData({ allergy: e.detail.value }); },
  onMedical(e) { this.setData({ medicalHistory: e.detail.value }); },
  onContact(e) { this.setData({ emergencyContact: e.detail.value }); },
  onContactPhone(e) { this.setData({ emergencyPhone: e.detail.value }); },

  onBloodType(e) {
    const index = Number(e.detail.value);
    this.setData({ bloodType: this.data.bloodTypes[index], bloodTypeIndex: index });
  },

  calcBmiLevel(bmi) {
    let level = '';
    let desc = '';
    if (!bmi) return;
    if (bmi < 18.5) { level = '偏低'; desc = '体重偏低，建议加强营养'; }
    else if (bmi <= 23.9) { level = '正常'; desc = '体重正常，请继续保持'; }
    else if (bmi <= 27.9) { level = '偏高'; desc = '体重偏高，建议适当运动控制'; }
    else { level = '肥胖'; desc = '体重超标，建议咨询校医院制定健康计划'; }
    this.setData({ bmiLevel: level });
  },

  handleSave() {
    const height = parseFloat(this.data.height);
    const weight = parseFloat(this.data.weight);
    if (!height || height < 50 || height > 250) {
      wx.showToast({ title: '身高需在50~250cm', icon: 'none' });
      return;
    }
    if (!weight || weight < 20 || weight > 300) {
      wx.showToast({ title: '体重需在20~300kg', icon: 'none' });
      return;
    }
    request.post('/profile/save', {
      height,
      weight,
      bloodType: this.data.bloodType || 'UNKNOWN',
      allergy: this.data.allergy,
      medicalHistory: this.data.medicalHistory,
      emergencyContact: this.data.emergencyContact,
      emergencyPhone: this.data.emergencyPhone
    }, true)
      .then((saved) => {
        this.setData({
          bmi: saved.bmi ? String(saved.bmi) : '',
          profile: saved
        });
        this.calcBmiLevel(saved.bmi);
        wx.showModal({
          title: '保存成功',
          content: '您的BMI为' + saved.bmi + '（' + this.data.bmiLevel + '），' +
            (this.data.bmiLevel === '正常' ? '健康状况良好' : '建议关注体重管理'),
          showCancel: false
        });
      })
      .catch(() => {});
  }
});
