import axios from 'axios';
import { ElMessage } from 'element-plus';
import { useUserStore } from '@/store/modules/user';
import router from '@/router';

// 创建 axios 实例
const service = axios.create({
  baseURL: import.meta.env.VITE_API_URL || '/api',
  timeout: 10000,
});

// 请求拦截器
service.interceptors.request.use(
  (config) => {
    const userStore = useUserStore();
    if (userStore.token) {
      // 头部带上 Token，适配 Sa-Token (通常直接传递 token 值或加上 Bearer)
      config.headers['Authorization'] = `Bearer ${userStore.token}`;
      config.headers['Satoken'] = userStore.token;
    }
    return config;
  },
  (error) => {
    return Promise.reject(error);
  }
);

// 响应拦截器
service.interceptors.response.use(
  (response) => {
    const res = response.data;
    // 如果返回的 code 既不是 200 也没有 code（比如下载文件），直接返回
    if (res.code && res.code !== 200) {
      // 处理 Token 过期 (比如 401 状态码)
      if (res.code === 401 || res.code === 403) {
        ElMessage.error(res.msg || '登录信息已过期，请重新登录');
        const userStore = useUserStore();
        userStore.logout();
        router.push('/login');
      } else {
        ElMessage.error(res.msg || '系统异常');
      }
      return Promise.reject(new Error(res.msg || 'Error'));
    } else {
      // 剥离外层 code/msg，直接返回真实的 data
      return res.data;
    }
  },
  (error) => {
    ElMessage.error(error.message || '网络异常');
    return Promise.reject(error);
  }
);

export default service;
