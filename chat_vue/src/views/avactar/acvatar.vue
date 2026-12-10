<template>
  <button type="button" class="icon-button" aria-label="个人资料" @click="$emit('open-profile-modal')">
    <ChatAvatar :src="imageUrl" />
  </button>
</template>

<script>
import ChatAvatar from './ChatAvatar.vue';

export default {
  components: { ChatAvatar },
  data() {
    return { imageUrl: sessionStorage.getItem('watchStorage') || '' };
  },
  mounted() {
    window.addEventListener('setItem', this.updateAvatar);
    this.getRequest('/user/get_avatar')
      .then(({ data }) => {
        this.imageUrl = data;
        sessionStorage.setItem('watchStorage', data || '');
      })
      .catch(() => {});
  },
  beforeDestroy() {
    window.removeEventListener('setItem', this.updateAvatar);
  },
  methods: {
    updateAvatar() {
      this.imageUrl = sessionStorage.getItem('watchStorage') || '';
    },
  },
};
</script>
