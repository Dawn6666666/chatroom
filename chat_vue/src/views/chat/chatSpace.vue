<template>
  <section class="chat-pane" aria-label="聊天窗口">
    <header class="panel-heading">
      <div class="chat-heading">
        <button type="button" class="icon-button room-toggle" aria-label="会话列表" title="会话列表"
                @click="$emit('show-rooms')">
          <i class="el-icon-arrow-left" aria-hidden="true"></i>
        </button>
        <h2>{{ room ? room.roomName : '聊天室' }}</h2>
      </div>
      <div v-if="room" class="connection" role="status">
        <span :class="{ connected }">{{ connectionLabel }}</span>
        <button v-if="connection === 'offline'" type="button" class="reconnect" @click="openRoom">重连</button>
      </div>
    </header>

    <div v-if="!room || !messages.length" class="empty-state message-empty">
      <i class="el-icon-chat-dot-round" aria-hidden="true"></i>
      <p>{{ emptyLabel }}</p>
    </div>
    <div v-show="room && messages.length" ref="messages" class="message-feed" role="log" aria-label="聊天消息">
      <article v-for="(message, index) in messages" :key="index" class="message"
               :class="{ mine: message.userId === userId }">
        <ChatAvatar :src="message.avatar" />
        <div class="message-body">
          <span class="message-author">{{ message.username }}</span>
          <div class="message-bubble">
            <img v-if="message.fileUrl && isImage(message.fileType)" :src="message.fileUrl"
                 :alt="message.fileName || '聊天图片'" class="message-image" />
            <a v-else-if="message.fileUrl" :href="message.fileUrl" target="_blank" rel="noopener">
              <i class="el-icon-document" aria-hidden="true"></i> {{ message.fileName }}
            </a>
            <template v-else>{{ message.content }}</template>
          </div>
        </div>
      </article>
    </div>

    <form v-if="room" class="composer" @submit.prevent="sendText">
      <button type="button" class="icon-button" aria-label="上传图片" title="上传图片"
              :disabled="!connected || uploading" @click="$refs.image.click()">
        <i class="el-icon-picture-outline" aria-hidden="true"></i>
      </button>
      <button type="button" class="icon-button" aria-label="上传文件" title="上传文件"
              :disabled="!connected || uploading" @click="$refs.file.click()">
        <i class="el-icon-paperclip" aria-hidden="true"></i>
      </button>
      <input ref="image" type="file" accept="image/jpeg,image/png" hidden @change="uploadFile($event, true)" />
      <input ref="file" type="file" hidden @change="uploadFile($event)" />
      <input v-model="draft" class="composer-input" aria-label="消息" placeholder="输入消息" enterkeyhint="send" />
      <el-button class="send-button" type="primary" native-type="submit" :disabled="!connected || !draft.trim()">
        发送
      </el-button>
    </form>
  </section>
</template>

<script>
import ChatAvatar from '@/views/avactar/ChatAvatar.vue';

export default {
  components: { ChatAvatar },
  props: { room: Object },
  data() {
    return {
      userId: Number(sessionStorage.getItem('userId')),
      ws: null,
      roomRequest: 0,
      messages: [],
      connection: 'offline',
      draft: '',
      uploading: false,
      historyFailed: false,
    };
  },
  computed: {
    roomId() {
      return this.room && this.room.roomId;
    },
    connected() {
      return this.connection === 'online';
    },
    connectionLabel() {
      return { connecting: '连接中', online: '已连接', offline: '已断开' }[this.connection];
    },
    emptyLabel() {
      if (!this.room) return '选择一个会话';
      if (this.connection === 'connecting') return '连接中…';
      return this.historyFailed ? '历史消息加载失败' : '暂无消息';
    },
  },
  watch: {
    roomId() {
      this.draft = '';
      this.openRoom();
    },
  },
  beforeDestroy() {
    this.roomRequest++;
    this.closeSocket();
  },
  methods: {
    async openRoom() {
      const request = ++this.roomRequest;
      const roomId = this.roomId;
      this.closeSocket();
      this.messages = [];
      this.historyFailed = false;
      if (!roomId) return;
      this.connection = 'connecting';
      try {
        const { data } = await this.getRequest('/messages', {}, { params: { roomId } });
        if (request !== this.roomRequest) return;
        this.messages = data.content.map(({ user, messageContent, fileData }) => ({
          userId: user.uid,
          username: user.uname,
          avatar: user.avatarUrl,
          content: messageContent,
          fileUrl: fileData && fileData.filePath,
          fileType: fileData && fileData.fileType,
          fileName: fileData && fileData.fileName,
        }));
        this.scrollBottom();
      } catch (error) {
        if (request === this.roomRequest) this.historyFailed = true;
      }
      if (request === this.roomRequest) this.connectSocket(roomId);
    },
    closeSocket() {
      const socket = this.ws;
      this.ws = null;
      this.connection = 'offline';
      if (socket) socket.close();
    },
    connectSocket(roomId) {
      const url = new URL(`/api/chat/${roomId}`, window.location.origin);
      url.protocol = url.protocol === 'https:' ? 'wss:' : 'ws:';
      const socket = new WebSocket(url);
      this.ws = socket;
      socket.onopen = () => {
        if (this.ws === socket) this.connection = 'online';
      };
      socket.onerror = socket.onclose = () => {
        if (this.ws === socket) this.connection = 'offline';
      };
      socket.onmessage = ({ data }) => {
        if (this.ws !== socket) return;
        try {
          const { userId, username, avatar, msg, fileUrl, fileType, fileName } = JSON.parse(data);
          if (!userId || !msg) return;
          const feed = this.$refs.messages;
          const nearBottom = feed.scrollHeight - feed.scrollTop - feed.clientHeight < 80;
          this.messages.push({ userId: Number(userId), username, avatar, content: msg, fileUrl, fileType, fileName });
          if (nearBottom || Number(userId) === this.userId) this.scrollBottom();
        } catch (error) {
          console.error('消息解析失败', error);
        }
      };
    },
    async uploadFile(event, imageOnly = false) {
      const file = event.target.files[0];
      event.target.value = '';
      if (!file || !this.connected || this.uploading) return;
      if (imageOnly && !this.isImage(file.type)) {
        this.$message.error('请选择 JPG 或 PNG 图片');
        return;
      }
      const socket = this.ws;
      const roomId = this.roomId;
      const form = new FormData();
      form.append('file', file);
      form.append('roomId', roomId);
      this.uploading = true;
      try {
        const { data } = await this.postRequest('/file/upload', form);
        if (this.ws !== socket || !this.sendMessage(data.fileName, data)) {
          this.$message.warning('附件已上传，消息未发送');
        }
      } catch (error) {
        // 请求层会显示上传错误。
      } finally {
        this.uploading = false;
      }
    },
    sendMessage(msg, { fileUrl = '' } = {}) {
      if (!this.ws || this.ws.readyState !== WebSocket.OPEN) return false;
      this.ws.send(JSON.stringify({ msg, fileUrl }));
      return true;
    },
    sendText() {
      const msg = this.draft.trim();
      if (this.connected && msg && this.sendMessage(msg)) this.draft = '';
    },
    scrollBottom() {
      this.$nextTick(() => {
        const feed = this.$refs.messages;
        if (feed) feed.scrollTop = feed.scrollHeight;
      });
    },
    isImage(fileType) {
      return fileType === 'image/jpeg' || fileType === 'image/png';
    },
  },
};
</script>

<style scoped>
.chat-pane {
  display: flex;
  flex-direction: column;
  min-width: 0;
  min-height: 0;
  background: var(--canvas);
}

.chat-heading, .connection {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.room-toggle {
  display: none;
}

.connection {
  flex-shrink: 0;
  color: var(--muted);
  font-size: 12px;
}

.connection span::before {
  content: '';
  display: inline-block;
  width: 7px;
  height: 7px;
  margin-right: 6px;
  border-radius: 50%;
  vertical-align: 1px;
  background: #7c889f;
}

.connection .connected::before {
  background: #20845c;
}

.reconnect {
  padding: 8px 4px;
  border: 0;
  background: transparent;
  color: var(--accent);
  cursor: pointer;
}

.message-empty, .message-feed {
  flex: 1;
  min-height: 0;
}

.message-feed {
  overflow-y: auto;
  padding: 20px clamp(12px, 3vw, 32px);
}

.message {
  display: flex;
  align-items: flex-start;
  gap: 9px;
  margin-bottom: 16px;
}

.message.mine {
  flex-direction: row-reverse;
  text-align: right;
}

.message-body {
  max-width: min(78%, 620px);
  min-width: 0;
  overflow-wrap: anywhere;
}

.message-author {
  display: block;
  margin-bottom: 3px;
  color: var(--muted);
  font-size: 12px;
}

.message-bubble {
  display: inline-block;
  padding: 9px 12px;
  border-radius: 4px 13px 13px;
  background: var(--surface);
  color: var(--text);
  text-align: left;
  font-size: 15px;
  white-space: pre-wrap;
}

.mine .message-bubble {
  border-radius: 13px 4px 13px 13px;
  background: #dfe9ff;
}

.message-image {
  display: block;
  max-width: min(100%, 280px);
  max-height: 240px;
  object-fit: contain;
}

.composer {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px max(12px, env(safe-area-inset-right)) max(12px, env(safe-area-inset-bottom))
    max(12px, env(safe-area-inset-left));
  border-top: 1px solid var(--line);
  background: var(--surface);
}

.composer-input {
  flex: 1;
  min-width: 0;
  min-height: 44px;
  padding: 8px 12px;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: var(--canvas);
  color: var(--text);
}

.composer-input::placeholder {
  color: var(--muted);
}

.send-button {
  min-height: 44px;
}

@media (max-width: 640px) {
  .room-toggle {
    display: inline-grid;
  }

  .composer {
    gap: 4px;
    padding-inline: 8px;
  }

  .send-button {
    padding-inline: 12px;
  }
}
</style>
