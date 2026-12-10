<template>
  <el-dialog title="编辑个人信息" :visible.sync="visible" width="min(480px, calc(100% - 24px))"
             @closed="clearPasswords">
    <el-form ref="form" :model="form" :rules="rules" label-width="80px" v-loading="loadingProfile">
      <el-form-item label="头像">
        <el-upload action="/api/update/avactar" :show-file-list="false" accept="image/jpeg,image/png"
                   :on-change="selectAvatar" :auto-upload="false" :disabled="!profile || uploading">
          <ChatAvatar :src="profile && profile.avatarUrl" class="avatar" />
        </el-upload>
        <div class="upload-tip">JPG 或 PNG，最大 2 MB</div>
      </el-form-item>
      <el-form-item label="昵称" prop="uname" for="profile-name">
        <el-input id="profile-name" v-model.trim="form.uname" />
      </el-form-item>
      <el-form-item label="性别" prop="sex">
        <el-select v-model="form.sex" clearable placeholder="请选择性别">
          <el-option label="男" value="男" />
          <el-option label="女" value="女" />
        </el-select>
      </el-form-item>
      <el-form-item label="年龄" prop="age" for="profile-age">
        <el-input id="profile-age" v-model.number="form.age" type="number" />
      </el-form-item>
      <el-form-item label="个性签名" prop="signature" for="profile-signature">
        <el-input id="profile-signature" type="textarea" v-model="form.signature" />
      </el-form-item>
      <el-form-item label="新密码" prop="password" for="profile-new-password">
        <el-input id="profile-new-password" v-model="form.password" type="password"
                  autocomplete="new-password" placeholder="留空则保持原密码" />
      </el-form-item>
      <template v-if="form.password">
        <el-form-item label="当前密码" prop="currentPassword" for="profile-current-password">
          <el-input id="profile-current-password" v-model="form.currentPassword" type="password"
                    autocomplete="current-password" />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword" for="profile-confirm-password">
          <el-input id="profile-confirm-password" v-model="form.confirmPassword" type="password"
                    autocomplete="new-password" />
        </el-form-item>
      </template>
    </el-form>
    <span slot="footer">
      <el-button :disabled="!profile" @click="$refs.userDetailsModal.open(profile)">详情</el-button>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="saving" :disabled="!profile" @click="submitForm">保存</el-button>
    </span>
    <UserDetailsModal ref="userDetailsModal" />
  </el-dialog>
</template>

<script>
import ChatAvatar from './ChatAvatar.vue';
import UserDetailsModal from './UserDetailsModal.vue';

export default {
  components: { ChatAvatar, UserDetailsModal },
  data() {
    return {
      visible: false,
      profile: null,
      loadingProfile: false,
      saving: false,
      uploading: false,
      form: { uname: '', sex: '', age: null, signature: '', password: '', currentPassword: '', confirmPassword: '' },
      rules: {
        uname: [{ required: true, max: 255, message: '请输入 1 到 255 个字符的昵称', trigger: 'blur' }],
        password: [{ min: 6, max: 255, message: '新密码长度须为 6 到 255 个字符', trigger: 'blur' }],
        currentPassword: [{ required: true, message: '请输入当前密码', trigger: 'blur' }],
        confirmPassword: [{
          trigger: 'blur',
          validator: (rule, value, done) => {
            done(value === this.form.password ? undefined : new Error('两次输入的密码不一致'));
          },
        }],
      },
    };
  },
  methods: {
    async open() {
      if (this.loadingProfile || this.saving || this.uploading) return;
      this.profile = null;
      this.clearPasswords();
      this.visible = true;
      this.loadingProfile = true;
      try {
        const { data } = await this.getRequest(`/update/user/details/${this.$store.state.userId}`);
        this.profile = data;
        Object.assign(this.form, {
          uname: data.uname,
          sex: data.sex || '',
          age: data.age,
          signature: data.signature || '',
        });
        this.$refs.form.clearValidate();
      } catch (error) {
        // 请求层会显示具体错误。
      } finally {
        this.loadingProfile = false;
      }
    },
    async submitForm() {
      if (this.saving || !this.profile) return;
      this.saving = true;
      try {
        await this.$refs.form.validate();
        const { uname, sex, age, signature, password, currentPassword } = this.form;
        await this.postRequest('/update/userInfo', {
          uname, sex, age: age === '' ? null : age, signature, password, currentPassword,
        });
        this.$message.success('资料已保存');
        this.visible = false;
      } catch (error) {
        // 表单和请求层会显示具体错误。
      } finally {
        this.saving = false;
      }
    },
    clearPasswords() {
      Object.assign(this.form, { password: '', currentPassword: '', confirmPassword: '' });
    },
    async selectAvatar({ raw: file }) {
      if (!file || !this.profile || this.uploading) return;
      if (!['image/jpeg', 'image/png'].includes(file.type) || file.size > 2 * 1024 * 1024) {
        this.$message.error('请选择不超过 2 MB 的 JPG 或 PNG');
        return;
      }
      const form = new FormData();
      form.append('file', file);
      this.uploading = true;
      try {
        const { data } = await this.postRequest('/update/avactar', form);
        this.profile.avatarUrl = data.fileUrl;
        this.resetSetItem('watchStorage', data.fileUrl);
      } catch (error) {
        // 请求层会显示具体错误。
      } finally {
        this.uploading = false;
      }
    },
  },
};
</script>

<style scoped>
.avatar {
  --avatar-size: 64px;
}

.upload-tip {
  font-size: 12px;
  line-height: 1.5;
  color: var(--muted);
}
</style>
