/**
 * utils/request.js
 * Uni-app 网络请求封装 - 类 Axios 拦截器
 *
 * 功能：
 *  - 统一 baseURL，方便开发/生产环境切换
 *  - 请求拦截：自动从本地存储读取 Token，添加到请求头
 *  - 响应拦截：统一处理 401（跳转登录）/ 200（剥壳）/ 其他错误
 *
 * 使用：
 *  import request from '@/utils/request.js';
 *  request.get('/recipe/page', { pageNo: 1 }).then(data => { ... })
 *
 * @author chenxu
 */

// =====================================================
// 基础配置
// =====================================================

/**
 * 后端接口基础地址
 * 开发阶段：使用局域网 IP（真机联调）
 * 生产阶段：使用云服务器域名
 */
// 动态判断当前是开发环境还是生产环境
// 在 uni-app 中，可以通过编译模式或手动配置来区分环境
const isDev = true; // 开发环境，上线时改为 false

// 开发环境用局域网 IP，生产环境用云服务器域名
const BASE_URL = isDev 
  ? 'http://10.27.249.149:8080/api' 
  : 'http://127.0.0.1:8080/api';

/**
 * 本地 Token 存储的 key 名称（与后端 Sa-Token 默认名称对齐）
 */
const TOKEN_KEY = 'token';

/**
 * 登录页路径（401 时跳转）- 使用 pages.js 常量保持统一
 */
import { PAGE_LOGIN } from './pages.js';
import { useUserStore } from '@/store/user.js';

/**
 * 防抖标记：避免多个并发请求同时 401 时弹出多个 Toast / 重复跳转
 */
let isRedirecting = false;

// =====================================================
// 核心请求函数
// =====================================================

/**
 * 发起网络请求（核心方法）
 *
 * @param {string} url       - 接口路径（不含 baseURL，如 '/recipe/page'）
 * @param {string} method    - HTTP 方法（GET / POST / PUT / DELETE）
 * @param {object} data      - 请求参数（GET 时为 Query，POST 时为 Body JSON）
 * @param {object} extraHeader - 自定义额外请求头（可选）
 * @returns {Promise}        - 成功时 resolve(data)，失败时 reject(errorMsg)
 */
function request(url, method = 'GET', data = {}, extraHeader = {}) {
  return new Promise((resolve, reject) => {

    // ---------- 请求拦截：读取本地 Token，注入请求头 ----------
    const token = uni.getStorageSync(TOKEN_KEY);
    const tokenName = uni.getStorageSync('tokenName') || 'satoken';
    const header = {
      'Content-Type': 'application/json',
      ...extraHeader
    };
    if (token) {
      // 动态读取 tokenName，支持后端安全策略变更
      header[tokenName] = token;
    }

    // ---------- 发起请求 ----------
    uni.request({
      url: BASE_URL + url,
      method,
      data,
      header,

      // ---------- 响应拦截 ----------
      success(res) {
        const result = res.data;
        const httpStatus = res.statusCode;

        // HTTP 层面请求成功，检查业务状态码
        if (result.code === 200) {
          // 业务成功：剥离外层包装，直接返回 data 字段
          resolve(result.data);

        } else if (result.code === 401) {
          // Token 过期或未登录：精确打击 401
          if (!isRedirecting) {
            isRedirecting = true;

            // 使用 Pinia Store 统一清理内存状态和本地存储
            const userStore = useUserStore();
            userStore.logout();

            // 如果已经在登录页，则不进行重复跳转
            const pages = getCurrentPages();
            if (pages.length > 0) {
              const currentPage = pages[pages.length - 1];
              if (currentPage.route === 'pages/login/index' || currentPage.route === 'pages/login/index.html') {
                isRedirecting = false;
                return reject(result.msg || '未登录或状态异常');
              }
            }

            uni.showToast({
              title: '登录已过期，请重新登录',
              icon: 'none',
              duration: 1500
            });

            setTimeout(() => {
              uni.hideToast(); // 规避某些小程序端 Toast 阻碍跳转的 bug
              uni.reLaunch({
                url: PAGE_LOGIN,
                fail: (err) => {
                  console.error('reLaunch 失败，尝试 navigateTo fallback', err);
                  uni.navigateTo({ url: PAGE_LOGIN });
                }
              });

              // 延迟重置标记，确保跳转完成后才允许下一次处理
              setTimeout(() => { isRedirecting = false; }, 2000);
            }, 1000);
          } else {
            // 并发请求时，静默吃掉后续的 401 响应
            return new Promise(() => {});
          }
          reject(result.msg || '未登录或状态异常');

        } else if (httpStatus >= 400) {
          // HTTP 错误状态码（404、500、502 等）
          console.error('【HTTP 错误】', httpStatus, url, result);
          uni.showToast({
            title: `请求失败（${httpStatus}）`,
            icon: 'none',
            duration: 2000
          });
          reject(result.msg || `请求失败（${httpStatus}）`);

        } else {
          // 其他业务错误（400、403、500 等）：只弹出错误提示，不跳转登录
          uni.showToast({
            title: result.msg || '请求失败，请稍后重试',
            icon: 'none',
            duration: 2000
          });
          reject(result.msg || '请求失败');
        }
      },

      // ---------- 网络层错误（断网/服务器宕机/超时）----------
      fail(err) {
        console.error('【网络请求失败】', url, err);
        
        // 网络层级的错误绝对不能等同于身份失效（401）
        // 只需弹出错误提示，禁止调用 logout() 和跳转登录页
        uni.showToast({
          title: '网络连接失败，请检查网络设置',
          icon: 'none',
          duration: 2000
        });

        reject(err);
      }
    });
  });
}

// =====================================================
// 语义化快捷方式（类 Axios 风格）
// =====================================================

const http = {
  /**
   * GET 请求
   * @param {string} url  - 接口路径
   * @param {object} params - Query 参数
   */
  get(url, params = {}) {
    return request(url, 'GET', params);
  },

  /**
   * POST 请求
   * @param {string} url  - 接口路径
   * @param {object} data - Body 参数（JSON）
   */
  post(url, data = {}) {
    return request(url, 'POST', data);
  },

  /**
   * PUT 请求（修改资源）
   * @param {string} url  - 接口路径
   * @param {object} data - Body 参数
   */
  put(url, data = {}) {
    return request(url, 'PUT', data);
  },

  /**
   * DELETE 请求
   * @param {string} url  - 接口路径
   * @param {object} data - Body 参数（可选）
   */
  delete(url, data = {}) {
    return request(url, 'DELETE', data);
  },
  
  /**
   * 文件上传
   * @param {string} url - 接口路径
   * @param {string} filePath - 文件本地路径
   * @param {string} name - 文件字段名（后端接收时的参数名）
   * @param {object} formData - 其他表单数据
   * @returns {Promise}
   */
  upload(url, filePath, name = 'file', formData = {}) {
    return new Promise((resolve, reject) => {
      const token = uni.getStorageSync(TOKEN_KEY);
      const tokenName = uni.getStorageSync('tokenName') || 'satoken';
      const header = {};
      if (token) {
        header[tokenName] = token;
      }
      
      uni.uploadFile({
        url: BASE_URL + url,
        filePath,
        name,
        formData,
        header,
        success(res) {
          try {
            const result = JSON.parse(res.data);
            if (result.code === 200) {
              resolve(result.data);
            } else {
              uni.showToast({
                title: result.msg || '上传失败',
                icon: 'none'
              });
              reject(result.msg || '上传失败');
            }
          } catch (e) {
            console.error('解析上传响应失败', e);
            reject('上传响应解析失败');
          }
        },
        fail(err) {
          console.error('【文件上传失败】', url, err);
          uni.showToast({
            title: '网络异常，上传失败',
            icon: 'none'
          });
          reject(err);
        }
      });
    });
  }
};

export default http;
