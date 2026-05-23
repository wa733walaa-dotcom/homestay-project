import { defineConfig } from "vite";
import vue from "@vitejs/plugin-vue";

export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    proxy: {
      "/api": { target: "http://127.0.0.1:8888", changeOrigin: true },
    },
  },
  // npm run preview 时同样转发 /api，否则会出现与生产环境类似的请求失败
  preview: {
    port: 4173,
    proxy: {
      "/api": { target: "http://127.0.0.1:8888", changeOrigin: true },
    },
  },
});
