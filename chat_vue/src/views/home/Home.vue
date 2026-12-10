<template>
  <div class="app-shell">
    <nav class="app-nav" aria-label="主导航">
      <acvatar @open-profile-modal="openProfileModal" />
      <router-link to="/chatspace" class="nav-link" active-class="is-active">
        <i class="el-icon-chat-dot-round" aria-hidden="true"></i>
        <span>会话</span>
      </router-link>
      <router-link to="/group" class="nav-link" active-class="is-active">
        <i class="el-icon-search" aria-hidden="true"></i>
        <span>找群</span>
      </router-link>
      <button type="button" class="icon-button logout" aria-label="退出登录" @click="logout">
        <i class="el-icon-switch-button" aria-hidden="true"></i>
      </button>
    </nav>
    <main class="app-main">
      <router-view />
    </main>
    <ProfileModal ref="profileModal" />
  </div>
</template>

<script>
import acvatar from '@/views/avactar/acvatar.vue';
import ProfileModal from '@/views/avactar/ProfileModal.vue';

export default {
  components: { acvatar, ProfileModal },
  methods: {
    async logout() {
      try {
        await this.postRequest('/user/logout');
        this.$store.commit('clearUserInfo');
        this.$router.push('/login');
      } catch (error) {
        // 请求层会显示退出失败的原因。
      }
    },
    openProfileModal() {
      this.$refs.profileModal.open();
    },
  },
};
</script>

<style scoped>
.app-shell {
  display: grid;
  grid-template-columns: 76px minmax(0, 1fr);
  height: 100vh;
  height: 100dvh;
}

.app-nav {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  padding: 12px 8px;
  background: #f6f8fd;
  border-right: 1px solid var(--line);
}

.nav-link {
  display: grid;
  place-items: center;
  align-content: center;
  gap: 3px;
  width: 56px;
  min-height: 56px;
  border-radius: 12px;
  color: var(--muted);
  font-size: 12px;
  text-decoration: none;
}

.nav-link i {
  font-size: 21px;
}

.nav-link:hover, .nav-link.is-active {
  background: var(--accent-soft);
  color: var(--accent);
}

.logout {
  margin-top: auto;
}

.app-main {
  min-width: 0;
  min-height: 0;
  overflow: auto;
}

@media (max-width: 640px) {
  .app-shell {
    grid-template-columns: minmax(0, 1fr);
    grid-template-rows: auto minmax(0, 1fr);
  }

  .app-nav {
    flex-direction: row;
    padding: 5px 10px;
    border-right: 0;
    border-bottom: 1px solid var(--line);
  }

  .nav-link {
    display: flex;
    justify-content: center;
    gap: 5px;
    width: 66px;
    min-height: 44px;
  }

  .nav-link i {
    font-size: 17px;
  }

  .logout {
    margin: 0 0 0 auto;
  }
}
</style>
