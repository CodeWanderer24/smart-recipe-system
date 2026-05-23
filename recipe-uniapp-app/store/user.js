/**
 * store/user.js
 * Pinia 用户状态仓库
 *
 * 管理全局的用户认证信息，包括 Token 和用户基础信息。
 * 所有涉及"当前是否登录/用户信息"的读写，统一通过此 Store 操作，
 * 不再分散地 getStorageSync/setStorageSync。
 *
 * 特性：
 *  - 持久化：每次写操作同步更新 uni-app 本地存储（Storage），App 重启后自动恢复
 *  - 响应式：组件 import 后直接读取，值更新后页面自动刷新
 *
 * 使用示例：
 *  import { useUserStore } from '@/store/user.js';
 *  const userStore = useUserStore();
 *
 *  // 读取
 *  userStore.isLoggedIn   // 是否登录
 *  userStore.token        // Token 字符串
 *  userStore.nickname     // 用户昵称
 *
 *  // 写入（登录成功后）
 *  userStore.setLoginInfo(loginVO)
 *
 *  // 退出登录
 *  userStore.logout()
 *
 * @author chenxu
 */

import { defineStore } from 'pinia';
import { ref, computed } from 'vue';

/** 本地存储 Key 常量，集中管理防止各处字符串不统一 */
const STORAGE_KEYS = {
  TOKEN: 'token',
  TOKEN_NAME: 'tokenName',
  USER_INFO: 'userInfo',
};

export const useUserStore = defineStore('user', () => {

  // =====================================================
  // State（响应式状态）
  // =====================================================

  /** Sa-Token 会话 Token */
  const token = ref('');
  
  /** Token 名称（动态从后端获取） */
  const tokenName = ref('satoken');

  /** 用户信息对象 */
  const userInfo = ref({
    userId: '',   // 用户 ID（字符串，避免 Long 精度丢失）
    nickname: '', // 昵称
    status: 1,    // 账号状态：1=正常, 0=封禁
  });

  // =====================================================
  // Getters（计算属性）
  // =====================================================

  /** 是否已登录（Token 存在即视为登录状态） */
  const isLoggedIn = computed(() => !!token.value);

  /** 当前用户昵称（用于 UI 显示） */
  const nickname = computed(() => userInfo.value.nickname || '智慧食谱用户');

  /** 当前用户 ID */
  const userId = computed(() => userInfo.value.userId);

  /** 头像文字（取昵称首字） */
  const avatarText = computed(() => (userInfo.value.nickname || '我').charAt(0));

  // =====================================================
  // Actions（方法）
  // =====================================================

  /**
   * 初始化：从本地存储恢复登录状态
   * 在 App.vue onLaunch 或 main.js 中调用一次即可
   */
  function init() {
    const storedToken = uni.getStorageSync(STORAGE_KEYS.TOKEN);
    const storedTokenName = uni.getStorageSync(STORAGE_KEYS.TOKEN_NAME);
    const storedUser = uni.getStorageSync(STORAGE_KEYS.USER_INFO);
    if (storedToken) {
      token.value = storedToken;
    }
    if (storedTokenName) {
      tokenName.value = storedTokenName;
    }
    if (storedUser) {
      try {
        userInfo.value = JSON.parse(storedUser);
      } catch {
        // 存储数据损坏，强制清空所有登录状态（相当于执行一次 logout）
        logout();
      }
    }
  }

  /**
   * 登录成功后保存完整登录信息
   * @param {object} loginVO - 后端返回的 AppLoginVO（token, tokenName, userId, nickname, status, isNewUser）
   */
  function setLoginInfo(loginVO) {
    token.value = loginVO.token;
    if (loginVO.tokenName) {
      tokenName.value = loginVO.tokenName;
    }
    userInfo.value = {
      userId: loginVO.userId,
      nickname: loginVO.nickname,
      status: loginVO.status,
    };
    // 持久化到本地存储
    uni.setStorageSync(STORAGE_KEYS.TOKEN, loginVO.token);
    uni.setStorageSync(STORAGE_KEYS.TOKEN_NAME, tokenName.value);
    uni.setStorageSync(STORAGE_KEYS.USER_INFO, JSON.stringify(userInfo.value));
  }

  /**
   * 只更新昵称（如用户修改资料后调用）
   * @param {string} newNickname - 新昵称
   */
  function updateNickname(newNickname) {
    userInfo.value.nickname = newNickname;
    // 使用 JSON.parse(JSON.stringify()) 去掉 Vue Proxy 代理的壳，确保本地数据纯净
    uni.setStorageSync(STORAGE_KEYS.USER_INFO, JSON.stringify(JSON.parse(JSON.stringify(userInfo.value))));
  }

  /**
   * 退出登录：清空内存状态 + 本地存储
   */
  function logout() {
    token.value = '';
    tokenName.value = 'satoken';
    userInfo.value = { userId: '', nickname: '', status: 1 };
    uni.removeStorageSync(STORAGE_KEYS.TOKEN);
    uni.removeStorageSync(STORAGE_KEYS.TOKEN_NAME);
    uni.removeStorageSync(STORAGE_KEYS.USER_INFO);
  }

  // =====================================================
  // 初始化（Store 创建时立即从 Storage 恢复）
  // =====================================================
  init();

  return {
    // state
    token,
    tokenName,
    userInfo,
    // getters
    isLoggedIn,
    nickname,
    userId,
    avatarText,
    // actions
    init,
    setLoginInfo,
    updateNickname,
    logout,
  };
});
