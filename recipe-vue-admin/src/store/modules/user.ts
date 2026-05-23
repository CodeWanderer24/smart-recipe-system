import { defineStore } from 'pinia';
import { ref } from 'vue';

export const useUserStore = defineStore('user', () => {
  const storedUserInfo = localStorage.getItem('userInfo');
  const token = ref(localStorage.getItem('token') || '');
  const userInfo = ref<any>(storedUserInfo ? JSON.parse(storedUserInfo) : null);

  const setToken = (newToken: string) => {
    token.value = newToken;
    localStorage.setItem('token', newToken);
  };

  const setUserInfo = (info: any) => {
    userInfo.value = info;
    localStorage.setItem('userInfo', JSON.stringify(info));
  };

  const logout = () => {
    token.value = '';
    userInfo.value = null;
    localStorage.removeItem('token');
    localStorage.removeItem('userInfo');
  };

  return {
    token,
    userInfo,
    setToken,
    setUserInfo,
    logout
  };
});
