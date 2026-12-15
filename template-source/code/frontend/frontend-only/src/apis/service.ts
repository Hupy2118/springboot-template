import axios, {
  AxiosError,
  AxiosInstance,
  AxiosRequestConfig,
  AxiosResponse,
  InternalAxiosRequestConfig,
} from 'axios';

export type DataType = unknown;
export type ReqFulfilledType = (config: InternalAxiosRequestConfig) => InternalAxiosRequestConfig;
export type ResFulfilledType = (response: AxiosResponse) => AxiosResponse['data'];
export type ResRejectedType = (error: AxiosError) => Promise<never>;

/** 纯前端默认请求拦截器：直接透传请求配置，不强行注入内部鉴权或链路头。 */
const defaultReqFulfilled: ReqFulfilledType = (config) => config;

/** 纯前端默认响应拦截器：外部 API 响应格式任意，直接透传原始 response.data，不做统一包装拆包。 */
const defaultResFulfilled: ResFulfilledType = (response) => response.data;

/** 纯前端默认错误拦截器：原样抛出网络或 HTTP 错误，由业务 API 模块按外部契约处理。 */
const defaultResRejected: ResRejectedType = (error) => Promise.reject(error);

/** 纯前端开发态透明代理前缀，配合 rsbuild.config.ts 的 pathRewrite 将任意外部接口路径转发到 BACKEND_URL。 */
const DEV_PROXY_PREFIX = '/__api_proxy__';

const defaultConfig: AxiosRequestConfig = {
  // 仅在开发态自动挂载透明代理前缀；生产构建与 Jest 单测保持 '/'，避免污染真实接口路径。
  baseURL: process.env.NODE_ENV === 'development' ? DEV_PROXY_PREFIX : '/',
  timeout: 600 * 1000,
  responseType: 'json',
  headers: {
    'Content-Type': 'application/json',
  },
};

class Service {
  private axios: AxiosInstance;

  /** 创建纯前端 Axios 客户端并挂载可覆盖的请求/响应拦截器。 */
  constructor({
    config = {},
    onReqFulfilled = defaultReqFulfilled,
    onResFulfilled = defaultResFulfilled,
    onResRejected = defaultResRejected,
  }) {
    this.axios = axios.create(Object.assign({ ...defaultConfig }, config));
    this.axios.interceptors.request.use(onReqFulfilled);
    this.axios.interceptors.response.use(onResFulfilled, onResRejected);
  }

  /** 发送任意方法的 HTTP 请求并返回响应体 data。 */
  request<T>(config: AxiosRequestConfig): Promise<T> {
    return this.axios.request(config) as unknown as Promise<T>;
  }

  /** 发送 GET 请求并返回外部接口原始响应体 data。 */
  get<T>(url: string, config: AxiosRequestConfig = {}): Promise<T> {
    return this.axios.get(url, config) as unknown as Promise<T>;
  }

  /** 发送 POST 请求并返回外部接口原始响应体 data。 */
  post<T>(url: string, data?: DataType, config: AxiosRequestConfig = {}): Promise<T> {
    return this.axios.post(url, data, config) as unknown as Promise<T>;
  }

  /** 发送 PUT 请求并返回外部接口原始响应体 data。 */
  put<T>(url: string, data?: DataType, config: AxiosRequestConfig = {}): Promise<T> {
    return this.axios.put(url, data, config) as unknown as Promise<T>;
  }

  /** 发送 PATCH 请求并返回外部接口原始响应体 data。 */
  patch<T>(url: string, data?: DataType, config: AxiosRequestConfig = {}): Promise<T> {
    return this.axios.patch(url, data, config) as unknown as Promise<T>;
  }

  /** 发送 DELETE 请求并返回外部接口原始响应体 data。 */
  delete<T>(url: string, config: AxiosRequestConfig = {}): Promise<T> {
    return this.axios.delete(url, config) as unknown as Promise<T>;
  }

  /** 并发等待多个异步请求完成。 */
  all<T>(values: Array<T | Promise<T>>) {
    return axios.all(values);
  }

  /** 设置默认 Authorization 请求头，供外部接口需要鉴权时按需调用。 */
  setAuthorization(token: string) {
    this.axios.defaults.headers.common.Authorization = token;
  }
}

const service = new Service({});

export default service;
