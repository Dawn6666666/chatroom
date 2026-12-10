<template>
  <main class="auth-page">
    <section class="auth-card" aria-labelledby="register-title">
      <span class="auth-mark" aria-hidden="true"><i class="el-icon-chat-dot-round"></i></span>
      <h1 id="register-title">注册账号</h1>
      <el-form :model="form" :rules="rules" ref="form" label-position="top" @submit.native.prevent="submit">
        <el-form-item label="昵称" prop="uname" for="register-username">
          <el-input id="register-username" name="username" v-model="form.uname" autocomplete="username"
                    autocapitalize="none" autocorrect="off" spellcheck="false" enterkeyhint="next" required />
        </el-form-item>
        <el-form-item label="密码" prop="password" for="register-password">
          <el-input id="register-password" name="password" type="password" v-model="form.password" autocomplete="new-password"
                    enterkeyhint="next" show-password required />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmation" for="register-confirmation">
          <el-input id="register-confirmation" name="confirm-password" type="password" v-model="form.confirmation"
                    autocomplete="new-password" enterkeyhint="go" show-password required />
        </el-form-item>
        <el-button class="auth-submit" type="primary" native-type="submit" :loading="loading">注册</el-button>
      </el-form>
      <p class="auth-switch"><router-link to="/login">返回登录</router-link></p>
    </section>
  </main>
</template>

<script>
export default {
  data() {
    return {
      form: { uname: '', password: '', confirmation: '' },
      rules: {
        uname: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
        password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
        confirmation: [{
          required: true,
          trigger: 'blur',
          validator: (rule, value, done) => {
            if (value !== this.form.password) {
              done(new Error('两次输入的密码不一致'));
            } else {
              done();
            }
          },
        }],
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
        const { uname, password } = this.form;
        const response = await this.postRequest('/user/register', { uname, password });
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
