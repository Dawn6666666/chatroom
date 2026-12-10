<template>
  <div id="app">
    <router-view />
  </div>
</template>

<style>
:root {
  --canvas: #f3f5fa;
  --surface: #fff;
  --text: #17233a;
  --muted: #53627b;
  --line: #e1e6ef;
  --accent: #2854cc;
  --accent-hover: #2046b1;
  --accent-soft: #e9efff;
}

body {
  margin: 0;
  color: var(--text);
  background: var(--canvas);
  font: 16px/1.5 system-ui, "PingFang SC", "Microsoft YaHei", sans-serif;
}

*, *::before, *::after {
  box-sizing: border-box;
}

button, input {
  font: inherit;
}

a {
  color: var(--accent);
}

#app :focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}

#app .el-button--primary {
  background: var(--accent);
  border-color: var(--accent);
}

#app .el-button--primary:not(.is-disabled):hover {
  background: var(--accent-hover);
  border-color: var(--accent-hover);
}

#app .el-button--primary.is-disabled {
  background: #e4e9f3;
  border-color: #e4e9f3;
  color: var(--muted);
}

#app .el-input__inner::placeholder {
  color: var(--muted);
}

.auth-page {
  min-height: 100vh;
  min-height: 100dvh;
  display: grid;
  place-items: center;
  padding: 24px;
  background: radial-gradient(ellipse at 50% 0%, #e6edff, var(--canvas) 65%);
}

.auth-card {
  width: min(100%, 400px);
  padding: clamp(22px, 6vw, 36px);
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 20px;
  box-shadow: 0 14px 40px #25385d10;
}

.auth-mark {
  display: inline-grid;
  width: 44px;
  height: 44px;
  place-items: center;
  border-radius: 13px;
  background: var(--accent-soft);
  color: var(--accent);
  font-size: 24px;
}

.auth-card h1 {
  margin: 16px 0 22px;
  font-size: 26px;
  line-height: 1.3;
  letter-spacing: -.02em;
}

.auth-card .el-form--label-top .el-form-item__label {
  padding-bottom: 4px;
  font-weight: 600;
  line-height: 1.5;
  color: var(--text);
}

.auth-card .el-input__inner {
  height: 44px;
  font-size: 16px;
}

.auth-submit {
  width: 100%;
  min-height: 44px;
}

.auth-switch {
  margin: 18px 0 0;
  text-align: center;
  font-size: 14px;
}

.workspace {
  display: grid;
  grid-template-columns: clamp(248px, 27vw, 296px) minmax(0, 1fr);
  height: 100%;
}

.panel-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  min-height: 68px;
  padding: 12px 20px;
  border-bottom: 1px solid var(--line);
  background: var(--surface);
}

.panel-heading h1, .panel-heading h2 {
  margin: 0;
  font-size: 17px;
  line-height: 1.35;
  overflow-wrap: anywhere;
}

.room-panel {
  display: flex;
  flex-direction: column;
  min-height: 0;
  min-width: 0;
  border-right: 1px solid var(--line);
  background: var(--surface);
}

.icon-button {
  display: inline-grid;
  place-items: center;
  flex: 0 0 auto;
  width: 44px;
  height: 44px;
  padding: 0;
  border: 0;
  border-radius: 10px;
  background: transparent;
  color: var(--muted);
  font-size: 20px;
  cursor: pointer;
}

.icon-button:hover:not(:disabled) {
  color: var(--accent);
  background: var(--accent-soft);
}

.icon-button:disabled {
  opacity: .55;
  cursor: default;
}

.empty-state {
  display: grid;
  place-items: center;
  align-content: center;
  gap: 10px;
  padding: 24px;
  text-align: center;
  color: var(--muted);
  font-size: 14px;
}

.empty-state i {
  font-size: 30px;
}

.empty-state p {
  margin: 0;
}

@media (max-width: 640px) {
  .workspace {
    grid-template-columns: minmax(0, 1fr);
  }

  .panel-heading {
    min-height: 58px;
    padding: 8px 12px;
  }

  .el-dialog .el-input__inner,
  .el-dialog .el-textarea__inner {
    font-size: 16px;
  }

  body > .el-message {
    width: min(380px, calc(100% - 24px));
    min-width: 0;
    margin-top: 45px;
  }
}
</style>
