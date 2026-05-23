<template>
  <el-container class="layout-container">
    <el-aside width="200px" class="aside">
      <div class="logo">智慧食谱管理系统</div>
      <el-menu
        default-active="/dashboard"
        class="el-menu-vertical"
        router
        background-color="#304156"
        text-color="#bfcbd9"
        active-text-color="#409EFF"
      >
        <el-menu-item index="/dashboard">
          <el-icon><Menu /></el-icon>
          <span>首页控制台</span>
        </el-menu-item>
        <el-menu-item index="/ingredient">
          <el-icon><Food /></el-icon>
          <span>食材库管理</span>
        </el-menu-item>
        <el-menu-item index="/recipe">
          <el-icon><Document /></el-icon>
          <span>食谱库管理</span>
        </el-menu-item>
        <el-menu-item index="/user">
          <el-icon><User /></el-icon>
          <span>用户管理</span>
        </el-menu-item>
        <el-menu-item index="/family">
          <el-icon><House /></el-icon>
          <span>家庭管理</span>
        </el-menu-item>
        <el-menu-item index="/review">
          <el-icon><ChatLineRound /></el-icon>
          <span>评价管理</span>
        </el-menu-item>
      </el-menu>
      
    </el-aside>
    
    <el-container>
      <el-header class="header">
        <div class="header-right">
          <el-dropdown @command="handleCommand">
            <span class="el-dropdown-link" style="cursor: pointer; display: flex; align-items: center;">
              管理员 <el-icon class="el-icon--right"><arrow-down /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>
      
      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router';
import { useUserStore } from '@/store/modules/user';
import { logout } from '@/api/auth';
import { ElMessage } from 'element-plus';
import { Menu, ArrowDown, Food, Document, User, House, ChatLineRound } from '@element-plus/icons-vue';

const router = useRouter();
const userStore = useUserStore();

const handleCommand = async (command: string) => {
  if (command === 'logout') {
    try {
      // 联调后端的真实登出接口
      await logout();
    } catch(e) {
      console.warn('后端真实登出接口调用失败 (或环境未就绪)，仍执行前端注销', e);
    } finally {
      userStore.logout();
      ElMessage.success('已安全退出登录');
      router.push('/login');
    }
  }
};
</script>

<style scoped lang="scss">
.layout-container {
  height: 100vh;
  width: 100vw;

  .aside {
    background-color: #304156;
    color: white;
    
    .logo {
      height: 60px;
      line-height: 60px;
      text-align: center;
      font-size: 18px;
      font-weight: bold;
      border-bottom: 1px solid #1f2d3d;
    }

    .el-menu-vertical {
      border-right: none;
    }
  }

  .header {
    background-color: #fff;
    box-shadow: 0 1px 4px rgba(0, 21, 41, 0.08);
    display: flex;
    justify-content: flex-end;
    align-items: center;
    padding: 0 20px;

    .header-right {
      display: flex;
      align-items: center;
    }
  }

  .main {
    background-color: #f0f2f5;
    padding: 20px;
  }
}
</style>
