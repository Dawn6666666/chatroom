import axios from 'axios';
import { Message } from 'element-ui';
import router from '../router';
import store from '@/store';

const instance = axios.create({
  baseURL: '/api',
  timeout: 5000,
  headers: { 'X-Requested-With': 'XMLHttpRequest' },
});

instance.interceptors.response.use(
  ({ data }) => {
    if (data.code === '200') return data;
    Message.error(data.msg || '请求失败');
    return Promise.reject(data);
  },
  error => {
    const response = error.response;
    if (response?.status === 401) {
      store.commit('clearUserInfo');
      router.replace('/login');
    }
    const fallback = response ? '请求失败' : '网络请求失败，请检查网络连接';
    Message.error(response?.data?.msg || fallback);
    return Promise.reject(error);
  },
);

const createRequest = (method, url, data = {}, config = {}) => instance({ url, method, data, ...config });

export const postRequest = (url, data, config) => createRequest('post', url, data, config);
export const putRequest = (url, data, config) => createRequest('put', url, data, config);
export const getRequest = (url, data, config) => createRequest('get', url, data, config);
export const deleteRequest = (url, params = {}, config = {}) => createRequest('delete', url, {}, { params, ...config });
