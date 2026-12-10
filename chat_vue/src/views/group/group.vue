<template>
  <section class="room-panel discovery-panel" aria-labelledby="discovery-title">
    <header class="panel-heading"><h1 id="discovery-title">查找群聊</h1></header>
    <form class="room-search" @submit.prevent="searchRooms">
      <el-input v-model.trim="roomId" aria-label="群聊 ID" placeholder="群聊 ID" prefix-icon="el-icon-search"
                inputmode="numeric" enterkeyhint="search" pattern="#?[0-9]+" required />
      <el-button type="primary" native-type="submit" :loading="searching">搜索</el-button>
    </form>
    <ul v-if="rooms.length" class="search-results">
      <li v-for="room in rooms" :key="room.roomId">
        <div class="result-room">
          <i class="el-icon-chat-round" aria-hidden="true"></i>
          <div class="result-name">
            <strong>{{ room.roomName }}</strong>
            <small>#{{ room.roomId }}</small>
          </div>
        </div>
        <el-button :loading="joiningRoom === room.roomId" :disabled="joiningRoom !== null"
                   @click="joinRoom(room.roomId)">加入</el-button>
      </li>
    </ul>
    <p v-else-if="searched && !searching" class="empty-state" role="status">{{ resultLabel }}</p>
  </section>
</template>

<script>
export default {
  data() {
    return {
      roomId: '',
      rooms: [],
      searching: false,
      searched: false,
      resultLabel: '',
      joiningRoom: null,
    };
  },
  methods: {
    async searchRooms() {
      if (this.searching) return;
      this.searching = true;
      this.rooms = [];
      try {
        const roomId = this.roomId.replace(/^#/, '');
        const { data } = await this.getRequest('/chatroom/searchrooms', {}, { params: { roomId } });
        this.rooms = data.map(([roomId, roomName]) => ({ roomId, roomName }));
        this.resultLabel = '没有找到群聊';
      } catch (error) {
        this.resultLabel = '搜索失败';
      } finally {
        this.searching = false;
        this.searched = true;
      }
    },
    async joinRoom(roomId) {
      if (this.joiningRoom !== null) return;
      this.joiningRoom = roomId;
      try {
        await this.postRequest('/chatroom/joinrooms', {}, { params: { roomId } });
        sessionStorage.setItem('roomId', roomId);
        this.$message.success('已加入群聊');
        this.$router.push('/chatspace');
      } catch (error) {
        // 请求层会显示具体错误。
      } finally {
        this.joiningRoom = null;
      }
    },
  },
};
</script>

<style scoped>
.room-search {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 16px;
}

.room-search ::v-deep .el-input__inner {
  min-height: 44px;
  font-size: 16px;
}

.room-search .el-button {
  min-height: 44px;
}

.search-results {
  margin: 0;
  padding: 0 16px 16px;
  overflow: auto;
  list-style: none;
}

.search-results li {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px;
  border-radius: 12px;
  background: var(--canvas);
}

.result-room {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: 1;
  min-width: 0;
}

.result-room i {
  color: var(--accent);
  font-size: 19px;
}

.result-name {
  min-width: 0;
}

.result-name strong {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.result-name small {
  display: block;
  color: var(--muted);
  font-size: 12px;
}
</style>
