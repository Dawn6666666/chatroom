<template>
  <span class="chat-avatar" aria-hidden="true">
    <img v-if="src && failedSrc !== src" :src="src" alt="" @error="failedSrc = src" />
    <i v-else class="el-icon-user-solid"></i>
  </span>
</template>

<script>
export default {
  props: {
    src: String,
  },
  data() {
    return { failedSrc: null };
  },
};
</script>

<style scoped>
.chat-avatar {
  display: inline-grid;
  flex: 0 0 auto;
  width: var(--avatar-size, 36px);
  aspect-ratio: 1;
  place-items: center;
  border-radius: 50%;
  background: var(--accent-soft);
  color: var(--accent);
  font-size: 16px;
  overflow: hidden;
}

.chat-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
</style>
