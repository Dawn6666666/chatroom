<template>
  <section class="group-details empty-state" aria-label="群聊详情">
    <i class="el-icon-chat-dot-round" aria-hidden="true"></i>
    <template v-if="details">
      <h2>{{ details.roomName }}</h2>
      <p>群聊 ID {{ details.roomId }}</p>
    </template>
    <p v-else>通过群名或房间 ID 查找群聊</p>
  </section>
</template>

<script>
export default {
  computed: {
    details() {
      const { roomId, roomName } = this.$route.params;
      return roomId ? { roomId, roomName } : null;
    },
  },
};
</script>

<style scoped>
.group-details h2 {
  margin: 0;
  color: var(--text);
  font-size: 22px;
  overflow-wrap: anywhere;
}
</style>
