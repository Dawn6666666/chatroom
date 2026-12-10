import Vue from 'vue';
import Vuex from 'vuex';

Vue.use(Vuex);

localStorage.removeItem('token');
for (const key of ['token', 'password', 'userName', 'store']) {
  sessionStorage.removeItem(key);
}

export default new Vuex.Store({
  state: {
    userId: sessionStorage.getItem('userId'),
  },
  mutations: {
    setUserInfo(state, { uid }) {
      const userId = String(uid);
      if (state.userId !== userId) {
        sessionStorage.removeItem('roomId');
        sessionStorage.removeItem('watchStorage');
      }
      state.userId = userId;
      sessionStorage.setItem('userId', userId);
    },
    clearUserInfo(state) {
      state.userId = null;
      for (const key of ['userId', 'roomId', 'watchStorage']) {
        sessionStorage.removeItem(key);
      }
    },
  },
});
