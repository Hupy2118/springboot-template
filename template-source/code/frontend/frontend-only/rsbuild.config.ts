import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { defineConfig } from '@rsbuild/core';
import { pluginReact } from '@rsbuild/plugin-react';

const projectRoot = fileURLToPath(new URL('.', import.meta.url));
const sourcePathLoader = fileURLToPath(
  new URL('./scripts/sourcePathLoader.cjs', import.meta.url),
);
const DEFAULT_API_PROXY_TARGET = 'http://127.0.0.1:8080';
const DEV_PROXY_PREFIX = '/__api_proxy__';

/** 读取 .env 或启动环境中的后端域作为纯前端开发代理目标，缺省回退本地后端。 */
function resolveApiProxyTarget(): string {
  const configured = process.env.BACKEND_URL?.trim();
  return configured || DEFAULT_API_PROXY_TARGET;
}

const clientDefines = {
  // 未提供应用配置时也显式定义这些键，避免生产包访问不存在的 import.meta.env。
  'import.meta.env.PUBLIC_APP_NAME': JSON.stringify(process.env.PUBLIC_APP_NAME ?? ''),
  'import.meta.env.PUBLIC_APP_ICON': JSON.stringify(process.env.PUBLIC_APP_ICON ?? ''),
  'import.meta.env.PUBLIC_THEME_PRIMARY_COLOR': JSON.stringify(process.env.PUBLIC_THEME_PRIMARY_COLOR ?? ''),
  'process.env.WORKS_ENV': JSON.stringify(process.env.WORKS_ENV ?? 'local'),
  'process.env.TRACKING_UPLOAD_ID': JSON.stringify('MNYZJDGEDCFIDA@ST'),
  'process.env.TRACKING_API_HOST': JSON.stringify('https://lf12-32-gateway-st.paasst.cmbchina.cn/front-rest-log/v2/encrypt_upload'),
  'process.env.TRACKING_API_TRACK_HOST': JSON.stringify('http://lf12-32-gateway-st.paasst.cmbchina.cn/front-rest-log/v3/trace'),
  'process.env.BUSINESS_ID': JSON.stringify('LF1232intelligentlog'),
  'process.env.TRACE_BAGGAGE': JSON.stringify('a=1'),
  'process.env.AAA': JSON.stringify('2'),
  'process.env.BBB': JSON.stringify(''),
};

export default defineConfig({
  plugins: [pluginReact()],
  source: {
    entry: { index: './src/index.tsx' },
    alias: {
      '@': path.resolve(projectRoot, 'src'),
      '@constants': path.resolve(projectRoot, 'src/constants'),
      '@typings': path.resolve(projectRoot, 'src/typings'),
      '@utils': path.resolve(projectRoot, 'src/utils'),
    },
    define: clientDefines,
  },
  html: { template: './index.html' },
  server: {
    host: '127.0.0.1',
    port: 3000,
    proxy: {
      [DEV_PROXY_PREFIX]: {
        changeOrigin: true,
        target: resolveApiProxyTarget(),
        // 剥离纯前端专属代理前缀，原样保留外部 API 真实路径（无论是否带 /api）。
        pathRewrite: { [`^${DEV_PROXY_PREFIX}`]: '' },
      },
    },
  },
  output: { distPath: { root: 'build' } },
  tools: {
    postcss: { postcssOptions: { config: path.resolve(projectRoot, 'postcss.config.js') } },
    // 在默认 JSX 转换前复用既有 Babel 转换；生产构建不注入调试元数据。
    rspack: (_config, { addRules, isDev }) => {
      if (!isDev) return;
      addRules({
        test: /\.[jt]sx$/i,
        include: path.resolve(projectRoot, 'src'),
        enforce: 'pre',
        use: [{ loader: sourcePathLoader, options: { rootDir: projectRoot } }],
      });
    },
  },
});
