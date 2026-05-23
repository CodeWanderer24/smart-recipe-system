import { defineConfig } from 'vite'
import uni from '@dcloudio/vite-plugin-uni'

// https://vitejs.dev/config/
export default defineConfig({
  plugins: [
    uni()
  ],
  server: {
    // 修复 HBuilderX 运行到微信小程序时，由于遇到系统代理软件（如 Clash 的 198.18.0.1 虚拟网卡）
    // 导致 WebSocket (ws://) 连接失败不断报错 closeSocket:fail 的问题。
    hmr: {
      host: 'localhost'
    }
  }
})
