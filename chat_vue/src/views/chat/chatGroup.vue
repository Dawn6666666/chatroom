<template>
  <aside class="room-panel" aria-label="会话列表">
    <header class="panel-heading">
      <h1>会话</h1>
      <div class="room-actions">
        <button v-if="activeRoom" type="button" class="icon-button mobile-back" aria-label="返回聊天"
                title="返回聊天" @click="$emit('back-to-chat')">
          <i class="el-icon-arrow-right" aria-hidden="true"></i>
        </button>
        <button v-if="rooms.length" type="button" class="icon-button create-room" aria-label="创建群聊" title="创建群聊"
                :disabled="busy" @click="creating = true">
          <i class="el-icon-plus" aria-hidden="true"></i>
        </button>
      </div>
    </header>
    <el-dialog title="创建群聊" :visible.sync="creating" width="min(400px, calc(100% - 24px))" append-to-body>
      <el-form :model="form" label-position="top" @submit.native.prevent="createGroup">
        <el-form-item label="群聊名称" for="create-room-name">
          <el-input id="create-room-name" v-model.trim="form.roomName" maxlength="255" required />
        </el-form-item>
        <div class="dialog-actions">
          <el-button @click="creating = false">取消</el-button>
          <el-button type="primary" native-type="submit" :loading="busy" :disabled="!form.roomName">创建</el-button>
        </div>
      </el-form>
    </el-dialog>
    <ul v-if="rooms.length" class="room-list">
      <li v-for="room in rooms" :key="room.roomId" class="room-row"
          :class="{ selected: activeRoom && activeRoom.roomId === room.roomId }">
        <button type="button" class="room-select" :aria-pressed="!!activeRoom && activeRoom.roomId === room.roomId"
                @click="$emit('select-room', room)">
          <span class="room-icon"><i class="el-icon-chat-round" aria-hidden="true"></i></span>
          <span class="room-name">
            <strong>{{ room.roomName }}</strong>
            <small>#{{ room.roomId }}</small>
          </span>
        </button>
        <button type="button" class="icon-button leave-room" :aria-label="'退出 ' + room.roomName"
                title="退出群聊" :disabled="busy" @click="leaveRoom(room.roomId)">
          <i class="el-icon-remove-outline" aria-hidden="true"></i>
        </button>
      </li>
    </ul>
    <div v-else class="empty-state" aria-live="polite">
      <p>{{ loading ? '加载中…' : failed ? '会话加载失败' : '还没有会话' }}</p>
      <el-button v-if="failed" @click="loadRooms">重试</el-button>
      <template v-else-if="!loading">
        <el-button type="primary" :disabled="busy" @click="creating = true">创建群聊</el-button>
        <router-link to="/group">查找群聊</router-link>
      </template>
    </div>
  </aside>
</template>

<script>
export default {
  props: { activeRoom: Object },
  data() {
    return {
      rooms: [],
      form: { roomName: '' },
      creating: false,
      busy: false,
      loading: true,
      failed: false,
    };
  },
  mounted() {
    this.loadRooms();
  },
  methods: {
    async loadRooms() {
      this.loading = true;
      this.failed = false;
      try {
        const { data: ids } = await this.getRequest('/chatroom/user-rooms');
        const results = await Promise.all(ids.map(roomId =>
          this.getRequest('/chatroom/searchrooms', {}, { params: { roomId } })));
        this.rooms = results.flatMap(({ data }) => data.map(([roomId, roomName]) => ({ roomId, roomName })));
        this.$emit('rooms-updated', this.rooms);
      } catch (error) {
        this.failed = true;
      } finally {
        this.loading = false;
      }
    },
    async createGroup() {
      if (this.busy || !this.form.roomName) return;
      this.busy = true;
      try {
        await this.postRequest('/chatroom/createRooms', {}, {
          params: { roomName: this.form.roomName },
        });
        this.creating = false;
        this.form.roomName = '';
        this.$message.success('群聊已创建');
        await this.loadRooms();
      } catch (error) {
        // 请求层会显示具体错误。
      } finally {
        this.busy = false;
      }
    },
    async leaveRoom(roomId) {
      if (this.busy) return;
      this.busy = true;
      try {
        await this.postRequest('/chatroom/leaverooms', {}, { params: { roomId } });
        this.rooms = this.rooms.filter(room => room.roomId !== roomId);
        this.$emit('rooms-updated', this.rooms);
        this.$message.success('已退出群聊');
      } catch (error) {
        // 请求层会显示具体错误。
      } finally {
        this.busy = false;
      }
    },
  },
};
</script>

<style scoped>
.room-actions, .dialog-actions {
  display: flex;
  align-items: center;
  gap: 4px;
}

.dialog-actions {
  justify-content: flex-end;
}

.create-room {
  background: var(--accent-soft);
  color: var(--accent);
}

.create-room:hover:not(:disabled) {
  background: #dbe6ff;
}

.mobile-back {
  display: none;
}

.room-list {
  margin: 0;
  padding: 10px;
  overflow: auto;
  list-style: none;
}

.room-row {
  display: flex;
  align-items: center;
  gap: 4px;
  padding-right: 3px;
  margin-bottom: 4px;
  border-radius: 12px;
}

.room-row:hover {
  background: var(--canvas);
}

.room-row.selected {
  background: var(--accent-soft);
}

.room-select {
  display: flex;
  align-items: center;
  flex: 1;
  min-width: 0;
  gap: 10px;
  padding: 8px;
  text-align: left;
  border: 0;
  border-radius: 12px;
  background: transparent;
  color: var(--text);
  cursor: pointer;
}

.room-icon {
  display: grid;
  place-items: center;
  flex: 0 0 auto;
  width: 38px;
  height: 38px;
  border-radius: 11px;
  background: var(--canvas);
  color: var(--accent);
  font-size: 19px;
}

.selected .room-icon {
  background: var(--surface);
}

.room-name {
  min-width: 0;
  font-size: 14px;
}

.room-name strong, .room-name small {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.room-name small {
  color: var(--muted);
  font-size: 12px;
}

.leave-room {
  font-size: 17px;
}

@media (max-width: 640px) {
  .mobile-back {
    display: inline-grid;
  }
}
</style>
