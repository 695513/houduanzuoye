<template>
  <div class="forbidden">
    <el-result icon="warning" title="403 没有操作权限" sub-title="当前账号没有该功能的权限，请换有权限的账号，或联系管理员分配权限">
      <template #extra>
        <el-button type="primary" @click="$router.push('/devices')">返回首页</el-button>
      </template>
    </el-result>
  </div>
</template>

<script setup>
</script>

<style scoped>
.forbidden {
  height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
}
</style>
