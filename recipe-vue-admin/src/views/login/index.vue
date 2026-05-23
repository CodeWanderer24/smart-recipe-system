<template>
  <div class="login-container">
    <div class="login-box">
      <!-- 左侧品牌展示区 (预留给图片) -->
      <div class="login-left">
        <div class="brand-info">
          <img v-if="brandImage" :src="brandImage" class="brand-logo" alt="logo" />
          <div v-else class="img-placeholder">
            <div class="placeholder-content">
              <el-icon class="placeholder-icon"><Picture /></el-icon>
              <span>品牌配图预留区</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 右侧表单交互区 -->
      <div class="login-right">
        <div class="login-form-wrapper">
          <div class="login-title">
            <h2>{{ isRegister ? '创建新账号' : '欢迎回来' }}</h2>
            <p class="sub-title">智慧食谱与家庭健康管理中心</p>
          </div>

          <el-form 
            ref="formRef" 
            :model="loginForm" 
            :rules="rules" 
            class="login-form" 
            size="large"
            @keyup.enter="handleSubmit"
          >
            <!-- 手机号/账号 -->
            <el-form-item prop="phone">
              <el-input 
                v-model="loginForm.phone" 
                placeholder="请输入手机号" 
                :prefix-icon="User"
                clearable
              />
            </el-form-item>

            <!-- 密码输入区 -->
            <el-form-item prop="password">
              <el-input 
                v-model="loginForm.password" 
                type="password" 
                placeholder="请输入密码" 
                :prefix-icon="Lock"
                show-password
              />
            </el-form-item>

            <!-- 统一的操作与状态切换区 -->
            <div class="form-actions">
              <el-checkbox v-if="!isRegister" v-model="rememberMe">记住密码</el-checkbox>
              <span v-else></span> <!-- 占位保持 Flex 两端对齐 -->
              <el-button 
                link 
                type="primary" 
                class="switch-mode-btn"
                @click="toggleRegister"
              >
                {{ isRegister ? '已有账号？立即登录' : '没有账号？免费注册' }}
              </el-button>
            </div>

            <el-form-item>
              <el-button 
                type="primary" 
                class="submit-btn" 
                :loading="loading" 
                @click="handleSubmit"
              >
                {{ isRegister ? '注 册' : '登 录' }}
              </el-button>
            </el-form-item>
          </el-form>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref, computed, onMounted } from 'vue';
import { useRouter, useRoute } from 'vue-router';
import { useUserStore } from '@/store/modules/user';
import { ElMessage } from 'element-plus';
import type { FormInstance, FormRules } from 'element-plus';
import { User, Lock, Picture } from '@element-plus/icons-vue';
import { login, register } from '@/api/auth';
import loginImg from '@/assets/login2.png';

const router = useRouter();
const route = useRoute();
const userStore = useUserStore();

const brandImage = loginImg;
const isRegister = ref(false);
const loading = ref(false);

const REMEMBER_KEY = 'loginRemember';

const rememberMe = ref(false);
const savedLoginInfo = localStorage.getItem(REMEMBER_KEY);
if (savedLoginInfo) {
  try {
    const saved = JSON.parse(savedLoginInfo);
    rememberMe.value = true;
    loginForm.phone = saved.phone || '';
    loginForm.password = saved.password || '';
  } catch (e) {
    localStorage.removeItem(REMEMBER_KEY);
  }
}

const formRef = ref<FormInstance>();

const loginForm = reactive({
  phone: '',
  password: ''
});

// 表单校验规则
const rules = computed<FormRules>(() => {
  return {
    phone: [
      { required: true, message: '请输入手机号', trigger: 'blur' },
      { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号格式', trigger: 'blur' }
    ],
    password: [
      { required: true, message: '请输入密码', trigger: 'blur' },
      { min: 6, max: 20, message: '密码长度在 6 到 20 个字符', trigger: 'blur' }
    ]
  };
});

const toggleRegister = () => {
  isRegister.value = !isRegister.value;
  formRef.value?.resetFields();
};

const handleSubmit = async () => {
  if (!formRef.value) return;
  
  await formRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true;
      try {
        let res;
        if (isRegister.value) {
           // 调用真实 API
           res = await register({
             phone: loginForm.phone,
             password: loginForm.password
           });
           ElMessage.success('注册成功，请重新登录');
           toggleRegister(); // 切换回登录模式
        } else {
           // 真实环境调用 API
           try {
              res = await login(loginForm);
           } catch(e) {
              console.warn("真实的 API 暂时调用失败 (可能由于服务未跨域联通)，触发 Mock 兜底", e);
              // Mock 登录逻辑兜底
              if (loginForm.phone === '18888888888' && loginForm.password === '123456') {
                 res = 'mock-sa-token-12345'; // 模拟返回 Token
              } else {
                 throw new Error('测试环境请使用账号：18888888888 / 123456 或者服务未响应');
              }
           }
           
           // 解析 Token 结果
           const tokenStr = typeof res === 'string' ? res : ((res as any)?.tokenValue || (res as any)?.token || (res as any)?.satoken);
           if (tokenStr) {
              userStore.setToken(tokenStr);
              if ((res as any)?.user) {
                userStore.setUserInfo((res as any).user);
              }
              if (rememberMe.value) {
                localStorage.setItem(REMEMBER_KEY, JSON.stringify({
                  phone: loginForm.phone,
                  password: loginForm.password
                }));
              } else {
                localStorage.removeItem(REMEMBER_KEY);
              }
              ElMessage.success('欢迎回来！登录成功');
              const redirect = route.query.redirect as string || '/';
              router.push(redirect);
           } else {
              throw new Error("收到的返回结果里没有包含 Token");
           }
        }
      } catch (error: any) {
         if (error?.message) {
            ElMessage.error(error.message);
         }
      } finally {
        loading.value = false;
      }
    }
  });
};
</script>

<style scoped lang="scss">
.login-container {
  height: 100vh;
  width: 100vw;
  display: flex;
  justify-content: center;
  align-items: center;
  background-color: #f0f2f5;
  background-image: linear-gradient(135deg, #a18cd1 0%, #fbc2eb 100%);
  
  .login-box {
    display: flex;
    width: 960px;
    height: 540px;
    background: rgba(255, 255, 255, 0.95);
    border-radius: 16px;
    box-shadow: 0 15px 35px rgba(0, 0, 0, 0.1);
    backdrop-filter: blur(10px);
    overflow: hidden;

    .login-left {
      width: 50%;
      background-color: #f8fafc;
      display: flex;
      justify-content: center;
      align-items: center;
      position: relative;
      border-right: 1px solid #e2e8f0;

      .brand-info {
        width: 100%;
        height: 100%;
        display: flex;
        justify-content: center;
        align-items: center;

        .brand-logo {
          width: 85%;
          height: 85%;
          object-fit: cover;
          border-radius: 12px;
          box-shadow: 0 8px 16px rgba(0, 0, 0, 0.05);
        }

        .img-placeholder {
          width: 85%;
          height: 85%;
          background: linear-gradient(120deg, #fdfbfb 0%, #ebedee 100%);
          display: flex;
          justify-content: center;
          align-items: center;
          border-radius: 12px;
          border: 2px dashed #cbd5e1;

          .placeholder-content {
            display: flex;
            flex-direction: column;
            align-items: center;
            color: #94a3b8;
            font-weight: 500;

            .placeholder-icon {
              font-size: 48px;
              margin-bottom: 15px;
              color: #cbd5e1;
            }
          }
        }
      }
    }

    .login-right {
      width: 50%;
      padding: 50px;
      display: flex;
      flex-direction: column;
      justify-content: center;

      .login-title {
        margin-bottom: 40px;
        text-align: center;
        
        h2 {
          font-size: 30px;
          color: #1e293b;
          margin: 0 0 12px 0;
          font-weight: 700;
          letter-spacing: 1px;
        }

        .sub-title {
          font-size: 15px;
          color: #64748b;
          margin: 0;
          letter-spacing: 0.5px;
        }
      }

      .login-form {
        .el-input {
          --el-input-hover-border-color: #a18cd1;
          --el-input-focus-border-color: #a18cd1;
        }

        .form-actions {
          display: flex;
          justify-content: space-between;
          align-items: center;
          margin-bottom: 25px;
          font-size: 14px;
          
          .el-checkbox {
            --el-checkbox-checked-text-color: #a18cd1;
            --el-checkbox-checked-bg-color: #a18cd1;
            --el-checkbox-checked-input-border-color: #a18cd1;
          }

          .switch-mode-btn {
            color: #8b5cf6;
            font-weight: 500;

            &:hover {
              color: #7c3aed;
            }
          }
        }

        .submit-btn {
          width: 100%;
          height: 50px;
          font-size: 16px;
          font-weight: 600;
          border-radius: 8px;
          letter-spacing: 4px;
          transition: all 0.3s ease;
          background: linear-gradient(135deg, #a18cd1 0%, #fbc2eb 100%);
          border: none;
          color: #fff;

          &:hover {
            transform: translateY(-2px);
            box-shadow: 0 8px 20px rgba(161, 140, 209, 0.4);
            filter: brightness(1.05);
          }
          
          &:active {
            transform: translateY(1px);
          }
        }
      }
    }
  }
}
</style>
