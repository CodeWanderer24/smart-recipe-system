import { createRouter, createWebHistory, RouteRecordRaw } from 'vue-router';
import { useUserStore } from '@/store/modules/user';

export const routes: Array<RouteRecordRaw> = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/index.vue'),
    meta: { hidden: true }
  },
  {
    path: '/',
    component: () => import('@/layout/index.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/index.vue'),
        meta: { title: '首页控制台', icon: 'dashboard' }
      },
      {
        path: 'ingredient',
        name: 'Ingredient',
        component: () => import('@/views/ingredient/index.vue'),
        meta: { title: '食材管理', icon: 'food' }
      },
      {
        path: 'recipe',
        name: 'Recipe',
        component: () => import('@/views/recipe/index.vue'),
        meta: { title: '食谱管理', icon: 'menu' }
      },
      {
        path: 'user',
        name: 'User',
        component: () => import('@/views/user/index.vue'),
        meta: { title: '用户管理', icon: 'user' }
      },
      {
        path: 'family',
        name: 'Family',
        component: () => import('@/views/family/index.vue'),
        meta: { title: '家庭管理', icon: 'house' }
      },
      // 评价管理模块 - 后端暂无接口，暂时注释
      {
        path: 'review',
        name: 'Review',
        component: () => import('@/views/review/index.vue'),
        meta: { title: '评价管理', icon: 'chat-line-round' }
      }
    ]
  },
  {
    path: '/404',
    name: '404',
    component: () => import('@/views/error/404.vue'),
    meta: { hidden: true }
  },
  // 全部匹配其它路由重定向到 404
  {
    path: '/:pathMatch(.*)*',
    redirect: '/404',
    meta: { hidden: true }
  }
];

const router = createRouter({
  history: createWebHistory(),
  routes
});

// 全局路由守卫
router.beforeEach((to, _from, next) => {
  const userStore = useUserStore();
  
  if (userStore.token) {
    if (to.path === '/login') {
      // 已经登录，访问登录页重定向到首页
      next({ path: '/' });
    } else {
      next();
    }
  } else {
    // 白名单直接放行
    if (['/login', '/404'].indexOf(to.path) !== -1) {
      next();
    } else {
      // 记录来源页签，重定向到登录页
      next(`/login?redirect=${to.path}`);
    }
  }
});

export default router;
