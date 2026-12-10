<template>
  <main class="auth-page">
    <section class="auth-card" aria-labelledby="login-title">
      <span class="auth-mark" aria-hidden="true"><i class="el-icon-chat-dot-round"></i></span>
      <h1 id="login-title">登录聊天室</h1>
      <el-form :model="form" :rules="rules" ref="form" label-position="top" @submit.native.prevent="submit">
        <el-form-item label="昵称" prop="uname" for="login-username">
          <el-input id="login-username" name="username" v-model="form.uname" autocomplete="username"
                    autocapitalize="none" autocorrect="off" spellcheck="false" enterkeyhint="next" required />
        </el-form-item>
        <el-form-item label="密码" prop="password" for="login-password">
          <el-input id="login-password" name="password" type="password" v-model="form.password" autocomplete="current-password"
                    enterkeyhint="go" show-password required />
        </el-form-item>
        <el-button class="auth-submit" type="primary" native-type="submit" :loading="loading">登录</el-button>
      </el-form>
      <p class="auth-switch"><router-link to="/register">注册账号</router-link></p>
    </section>
  </main>
</template>

<script>
export default {
  data() {
    return {
      form: { uname: '', password: '' },
      rules: {
        uname: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
        password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
      },
      loading: false,
    };
  },
  methods: {
    async submit() {
      if (this.loading) return;
      this.loading = true;
      try {
        await this.$refs.form.validate();
        const data = new FormData();
        data.append('uname', this.form.uname);
        data.append('password', this.form.password);
        const response = await this.postRequest('/user/login', data);
        this.$store.commit('setUserInfo', response.data);
        this.$router.replace('/home');
      } catch (error) {
        // 表单和请求层会显示具体错误。
      } finally {
        this.loading = false;
      }
    },
  },
};
</script>
