import App from './App'

// #ifndef VUE3
import Vue from 'vue'
import './uni.promisify.adaptor'
Vue.config.productionTip = false
App.mpType = 'app'
const app = new Vue({
  ...App
})
app.$mount()
// #endif


// #ifdef VUE3
import { createSSRApp } from 'vue'
import { createPinia } from 'pinia'
import uviewPlus from 'uview-plus'
import http from '@/utils/request.js'

export function createApp() {
  const app = createSSRApp(App)
  // 安装 Pinia 状态管理（必须在 app.use(uviewPlus) 之前或之后均可，但须在 createApp 内）
  app.use(createPinia())
  app.use(uviewPlus)
  // 全局挂载 http 请求封装，<script setup> 建议直接 import 使用
  app.config.globalProperties.$http = http
  return {
    app
  }
}
// #endif