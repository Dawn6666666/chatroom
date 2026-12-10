<template>
  <div class="workspace chat-window" :class="{ 'show-rooms': showRooms || !activeRoom }">
    <chatGroup class="chat-rooms" :active-room="activeRoom" @rooms-updated="updateRooms"
               @select-room="selectRoom" @back-to-chat="showRooms = false" />
    <chatSpace class="chat-content" :room="activeRoom" @show-rooms="showRooms = true" />
  </div>
</template>

<script>
import chatGroup from './chatGroup.vue';
import chatSpace from './chatSpace.vue';

export default {
  components: { chatGroup, chatSpace },
  data() {
    return { activeRoom: null, showRooms: false };
  },
  methods: {
    updateRooms(rooms) {
      const savedRoomId = Number(sessionStorage.getItem('roomId'));
      this.setActiveRoom(rooms.find(room => room.roomId === savedRoomId) || rooms[0] || null);
    },
    selectRoom(room) {
      this.setActiveRoom(room);
      this.showRooms = false;
    },
    setActiveRoom(room) {
      this.activeRoom = room;
      if (room) {
        sessionStorage.setItem('roomId', room.roomId);
      } else {
        sessionStorage.removeItem('roomId');
      }
    },
  },
};
</script>

<style scoped>
@media (max-width: 640px) {
  .chat-window:not(.show-rooms) .chat-rooms,
  .chat-window.show-rooms .chat-content {
    display: none;
  }
}
</style>
