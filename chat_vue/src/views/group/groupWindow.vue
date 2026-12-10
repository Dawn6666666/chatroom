<template>
  <div class="discovery">
    <group class="discovery-card" />
  </div>
</template>

<script>
import group from './group.vue';
export default {
  components: { group },
};
</script>

<style scoped>
.discovery {
  max-width: 680px;
  margin: 0 auto;
  padding: 24px 16px;
}

.discovery-card {
  border: 1px solid var(--line);
  border-radius: 16px;
  overflow: hidden;
}

@media (max-width: 640px) {
  .discovery {
    padding: 12px;
  }
}
</style>
