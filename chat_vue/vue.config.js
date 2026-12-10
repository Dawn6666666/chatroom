const { defineConfig } = require('@vue/cli-service')

const backendPort = process.env.CHATROOM_BACKEND_PORT || '17432'

module.exports = defineConfig({
  transpileDependencies: true,
  devServer: {
    host: process.env.CHATROOM_FRONTEND_HOST || '127.0.0.1',
    port: Number(process.env.CHATROOM_FRONTEND_PORT || 17431),
    proxy: {
      '/api': {
        target: process.env.CHATROOM_BACKEND_URL || `http://127.0.0.1:${backendPort}`,
        ws: true,
        changeOrigin: false,
        xfwd: false,
        pathRewrite: { '^/api': '' }
      }
    }
  }
})
