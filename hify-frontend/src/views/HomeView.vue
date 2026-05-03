<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { getHealth } from '@/api/health'

const health = ref('')

onMounted(async () => {
  health.value = await getHealth()
})
</script>

<template>
  <div class="home">
    <el-card>
      <h2>Hify</h2>
      <el-tag type="success">{{ health || 'Loading...' }}</el-tag>
    </el-card>
  </div>
</template>

<style scoped>
.home {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 100vh;
}
</style>
