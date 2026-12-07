<template>
  <router-view />
</template>

<style>
/* ---------- 主题变量：与侧边栏的深蓝保持一致 ---------- */
:root {
  --el-color-primary: #1f3a5f;
  --el-color-primary-light-3: #3d5c85;
  --el-color-primary-light-5: #6b89ad;
  --el-color-primary-light-7: #a3b6cb;
  --el-color-primary-light-8: #c4d1df;
  --el-color-primary-light-9: #eef2f7;
  --el-color-primary-dark-2: #162b47;
  --el-border-radius-base: 6px;
  --el-font-family: "Microsoft YaHei", "Helvetica Neue", Arial, sans-serif;
}

html,
body,
#app {
  height: 100%;
  margin: 0;
  font-family: var(--el-font-family);
  background: #f4f6fa;
  color: #2c3543;
  -webkit-font-smoothing: antialiased;
}

/* ---------- 卡片：统一圆角与淡淡阴影 ---------- */
.el-card {
  border-radius: 10px;
  border: 1px solid #e9eef5;
  box-shadow: 0 1px 3px rgba(31, 58, 95, 0.06) !important;
  transition: box-shadow 0.2s ease;
}

.el-card:hover {
  box-shadow: 0 4px 14px rgba(31, 58, 95, 0.08) !important;
}

/* ---------- 表格：表头浅底 + 分隔线更柔和 ---------- */
.el-table {
  --el-table-border-color: #edf1f7;
  --el-table-header-bg-color: #f7f9fc;
  --el-table-row-hover-bg-color: #f2f6fb;
  font-size: 13px;
}

.el-table th.el-table__cell {
  background: #f7f9fc !important;
  color: #1f3a5f;
  font-weight: 600;
}

.el-table .cell {
  line-height: 20px;
}

/* ---------- 按钮与输入框：圆角、去掉过重的边框 ---------- */
.el-button {
  border-radius: 6px;
  font-weight: 500;
}

.el-button--primary {
  box-shadow: 0 2px 6px rgba(31, 58, 95, 0.18);
}

.el-input__wrapper,
.el-select__wrapper,
.el-textarea__inner {
  border-radius: 6px;
}

/* ---------- 标签：小一点、更克制 ---------- */
.el-tag {
  border-radius: 4px;
  font-weight: 500;
}

/* ---------- 分页与对话框 ---------- */
.el-pagination.is-background .el-pager li {
  border-radius: 6px;
}

.el-dialog {
  border-radius: 12px;
}

.el-dialog__header {
  padding-bottom: 12px;
  border-bottom: 1px solid #eef1f6;
  margin-right: 0;
}

.el-dialog__title {
  font-size: 15px;
  font-weight: 600;
  color: #1f3a5f;
}

/* ---------- 滚动条 ---------- */
::-webkit-scrollbar {
  width: 8px;
  height: 8px;
}

::-webkit-scrollbar-thumb {
  background: #c8d2df;
  border-radius: 4px;
}

::-webkit-scrollbar-track {
  background: transparent;
}
</style>
