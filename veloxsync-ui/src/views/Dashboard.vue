<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { NCard, NButton, NSpace, NGrid, NGi, NTag, NEmpty, NIcon, NSpin, useMessage } from 'naive-ui'
import { pipelineApi } from '../api/pipeline'

const router = useRouter()
const message = useMessage()
const pipelines = ref([])
const loading = ref(true)

const statusColors = {
  'CREATED': 'default',
  'RUNNING': 'info',
  'PAUSED': 'warning',
  'STOPPED': 'warning',
  'COMPLETED': 'success',
  'FAILED': 'error'
}

const loadPipelines = async () => {
  try {
    loading.value = true
    const { data } = await pipelineApi.list()
    pipelines.value = data
  } catch (e) {
    message.error('加载失败: ' + e.message)
  } finally {
    loading.value = false
  }
}

const handleStart = async (id) => {
  try {
    await pipelineApi.start(id)
    message.success('启动成功')
    loadPipelines()
  } catch (e) {
    message.error('启动失败: ' + e.message)
  }
}

const handleStop = async (id) => {
  try {
    await pipelineApi.stop(id)
    message.success('已停止')
    loadPipelines()
  } catch (e) {
    message.error('停止失败: ' + e.message)
  }
}

const handleDelete = async (id) => {
  if (!confirm('确定删除此任务？')) return
  try {
    await pipelineApi.delete(id)
    message.success('已删除')
    loadPipelines()
  } catch (e) {
    message.error('删除失败: ' + e.message)
  }
}

const goToMonitor = (id) => {
  router.push(`/monitor/${id}`)
}

const goToCreate = () => {
  router.push('/create')
}

onMounted(loadPipelines)
</script>

<template>
  <div>
    <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px;">
      <h2 style="margin: 0; color: #fff;">同步任务列表</h2>
      <n-button type="primary" @click="goToCreate">
        + 新建任务
      </n-button>
    </div>

    <n-spin :show="loading">
      <n-empty v-if="!loading && pipelines.length === 0" description="暂无任务" style="padding: 60px 0;">
        <template #extra>
          <n-button size="small" @click="goToCreate">创建第一个任务</n-button>
        </template>
      </n-empty>

      <n-grid v-else :cols="3" :x-gap="16" :y-gap="16">
        <n-gi v-for="p in pipelines" :key="p.id">
          <n-card hoverable style="cursor: pointer;" @click="goToMonitor(p.id)">
            <template #header>
              <div style="display: flex; justify-content: space-between; align-items: center;">
                <span>{{ p.name }}</span>
                <n-tag :type="statusColors[p.status] || 'default'" size="small">
                  {{ p.status }}
                </n-tag>
              </div>
            </template>
            
            <div style="color: #999; font-size: 13px;">
              <div style="margin-bottom: 8px;">
                <span style="color: #63e2b7;">源:</span> {{ p.sourceType }}
              </div>
              <div style="margin-bottom: 8px;">
                <span style="color: #70c0e8;">目标:</span> {{ p.sinkType }}
              </div>
              <div>
                <span>并发:</span> {{ p.parallelism }} | 
                <span>批量:</span> {{ p.batchSize }}
              </div>
            </div>

            <template #footer>
              <n-space>
                <n-button 
                  v-if="p.status !== 'RUNNING'" 
                  type="primary" 
                  size="small"
                  @click.stop="handleStart(p.id)"
                >
                  启动
                </n-button>
                <n-button 
                  v-if="p.status === 'RUNNING'" 
                  type="warning" 
                  size="small"
                  @click.stop="handleStop(p.id)"
                >
                  停止
                </n-button>
                <n-button 
                  type="error" 
                  size="small" 
                  quaternary
                  @click.stop="handleDelete(p.id)"
                >
                  删除
                </n-button>
              </n-space>
            </template>
          </n-card>
        </n-gi>
      </n-grid>
    </n-spin>
  </div>
</template>
