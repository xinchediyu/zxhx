<template>
  <div class="dashboard-page">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>后台首页（占位，阶段 2 迁移 B9 看板）</span>
          <el-button type="danger" plain @click="onLogout">退出登录</el-button>
        </div>
      </template>
      <el-descriptions v-if="store.user" :column="1" border>
        <el-descriptions-item label="账号">{{ store.user.username }}</el-descriptions-item>
        <el-descriptions-item label="昵称">{{ store.user.nickname }}</el-descriptions-item>
        <el-descriptions-item label="角色">
          <el-tag v-for="r in store.roles" :key="r.role_code" style="margin-right: 6px">
            {{ r.role_name }}
          </el-tag>
          <span v-if="!store.roles.length" style="color: #909399">加载中…</span>
        </el-descriptions-item>
        <el-descriptions-item label="菜单数">
          {{ store.menus.length }} 个一级目录 · 权限码 {{ store.permissionCodes.length }} 个
        </el-descriptions-item>
      </el-descriptions>
      <p v-else>加载权限信息中…</p>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAdminStore } from '../../stores/admin'

const router = useRouter()
const store = useAdminStore()

onMounted(async () => {
  try {
    await store.loadMe()
  } catch (err) {
    ElMessage.error(err.message || '加载失败')
  }
})

async function onLogout() {
  await store.logout()
  ElMessage.success('已退出')
  router.push('/admin/login')
}
</script>

<style scoped>
.dashboard-page {
  max-width: 720px;
  margin: 40px auto;
  padding: 0 16px;
}
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>
