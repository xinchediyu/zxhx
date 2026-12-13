<template>
  <div class="home-page">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>学员首页（占位，阶段 2 迁移 A2 首页聚合）</span>
          <el-button type="danger" plain @click="onLogout">退出登录</el-button>
        </div>
      </template>
      <el-descriptions v-if="profile" :column="1" border>
        <el-descriptions-item label="学员 ID">{{ profile.id }}</el-descriptions-item>
        <el-descriptions-item label="用户名">{{ profile.username }}</el-descriptions-item>
        <el-descriptions-item label="状态">{{ profile.status }}</el-descriptions-item>
      </el-descriptions>
      <p v-else>加载个人信息中…</p>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useStudentStore } from '../../stores/student'

const router = useRouter()
const store = useStudentStore()
const profile = computed(() => store.profile)

onMounted(async () => {
  try {
    await store.loadProfile()
  } catch (err) {
    ElMessage.error(err.message || '加载失败')
  }
})

async function onLogout() {
  await store.logout()
  ElMessage.success('已退出')
  router.push('/student/login')
}
</script>

<style scoped>
.home-page {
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
