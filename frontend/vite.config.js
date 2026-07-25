// // import { defineConfig } from 'vite'
// // import vue from '@vitejs/plugin-vue'

// // export default defineConfig({
// //   plugins: [vue()],
// //   server: { port: 5173, proxy: { '/api': 'http://localhost:8080' } }
// // })
// import { defineConfig } from 'vite'
// import vue from '@vitejs/plugin-vue'

// export default defineConfig({
//   plugins: [vue()],
//   server: {
//     host: '0.0.0.0',           // 允许外部访问
//     port: 5173,
//     allowedHosts: [
//       'estate-verse-fasting.ngrok-free.dev',  // 允许 ngrok 域名
//       '.ngrok-free.dev',       // 允许所有 ngrok 域名（推荐）
//     ],
//     proxy: {
//       '/api': {
//         target: 'http://localhost:8080',
//         changeOrigin: true,
//       }
//     }
//   }
// })

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  server: {
    host: '0.0.0.0',
    port: 5173,
    // 直接允许所有 ngrok 域名（通配符方式）
    allowedHosts: [
      '.ngrok-free.dev',   // 允许所有 ngrok 免费域名
      'estate-verse-fasting.ngrok-free.dev',  // 明确允许你的固定域名
    ],
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/uploads': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      }
    }
  }
})
