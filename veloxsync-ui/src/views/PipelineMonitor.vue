<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { 
  NCard, NButton, NSpace, NProgress, NStatistic, NGrid, NGi, 
  NTag, NSpin, useMessage 
} from 'naive-ui'
import { pipelineApi } from '../api/pipeline'

const route = useRoute()
const router = useRouter()
const message = useMessage()
const pipelineId = route.params.id

const loading = ref(true)
const status = ref(null)
let intervalId = null

const statusColors = {
  'CREATED': 'default',
  'RUNNING': 'info',
  'PAUSED': 'warning',
  'STOPPED': 'warning',
  'COMPLETED': 'success',
  'FAILED': 'error'
}

const loadStatus = async () => {
  try {
    const { data } = await pipelineApi.getStatus(pipelineId)
    status.value = data
    loading.value = false
  } catch (e) {
    message.error('加载状态失败')
  }
}

const handleStart = async () => {
  try {
    await pipelineApi.start(pipelineId)
    message.success('启动成功')
    loadStatus()
  } catch (e) {
    message.error('启动失败: ' + e.message)
  }
}

const handleStop = async () => {
  try {
    await pipelineApi.stop(pipelineId)
    message.success('已停止')
    loadStatus()
  } catch (e) {
    message.error('停止失败: ' + e.message)
  }
}

const formatNumber = (n) => {
  if (n >= 1000000) return (n / 1000000).toFixed(1) + 'M'
  if (n >= 1000) return (n / 1000).toFixed(1) + 'K'
  return n?.toString() || '0'
}

const formatTime = (ms) => {
  if (!ms) return '0s'
  if (ms < 1000) return ms + 'ms'
  if (ms < 60000) return (ms / 1000).toFixed(1) + 's'
  return (ms / 60000).toFixed(1) + 'm'
}

// Generate mock split grid data (for visual effect)
const getSplitStatus = (index) => {
  if (!status.value || status.value.totalSplits === 0) return 'pending'
  const completed = status.value.completedSplits || 0
  if (index < completed) return 'completed'
  if (index === completed && status.value.status === 'RUNNING') return 'running'
  return 'pending'
}

const splitColors = {
  pending: '#333',
  running: '#2080f0',
  completed: '#18a058',
  failed: '#d03050'
}

onMounted(() => {
  loadStatus()
  // Auto-refresh every 1 second
  intervalId = setInterval(loadStatus, 1000)
})

onUnmounted(() => {
  if (intervalId) clearInterval(intervalId)
})
</script>

<template>
  <div>
    <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px;">
      <n-space align="center">
        <n-button quaternary @click="router.push('/')">← 返回</n-button>
        <h2 style="margin: 0; color: #fff;">{{ status?.name || '加载中...' }}</h2>
        <n-tag v-if="status" :type="statusColors[status.status]">{{ status.status }}</n-tag>
      </n-space>
      <n-space>
        <n-button v-if="status?.status !== 'RUNNING'" type="primary" @click="handleStart">启动</n-button>
        <n-button v-if="status?.status === 'RUNNING'" type="warning" @click="handleStop">停止</n-button>
      </n-space>
    </div>

    <n-spin :show="loading && !status">
      <n-grid :cols="4" :x-gap="16" :y-gap="16" v-if="status">
        <!-- Progress -->
        <n-gi :span="4">
          <n-card title="执行进度">
            <n-progress
              type="line"
              :percentage="status.progressPercent?.toFixed(1) || 0"
              :height="24"
              :indicator-placement="'inside'"
              :processing="status.status === 'RUNNING'"
            />
            <div style="margin-top: 12px; color: #999; font-size: 13px;">
              已完成分片: {{ status.completedSplits || 0 }} / {{ status.totalSplits || 0 }}
            </div>
          </n-card>
        </n-gi>

        <!-- Stats -->
        <n-gi>
          <n-card>
            <n-statistic label="处理记录" :value="formatNumber(status.processedRecords)" />
          </n-card>
        </n-gi>
        <n-gi>
          <n-card>
            <n-statistic label="TPS (条/秒)" :value="status.recordsPerSecond?.toFixed(0) || 0" />
          </n-card>
        </n-gi>
        <n-gi>
          <n-card>
            <n-statistic label="成功数" :value="formatNumber(status.processedRecords)" />
          </n-card>
        </n-gi>
        <n-gi>
          <n-card>
            <n-statistic label="耗时" :value="formatTime(status.elapsedMs)" />
          </n-card>
        </n-gi>

        <!-- Split Grid -->
        <n-gi :span="4">
          <n-card title="分片状态">
            <div style="display: flex; gap: 8px; flex-wrap: wrap;">
              <div 
                v-for="i in (status.totalSplits || 10)" 
                :key="i"
                :style="{
                  width: '40px',
                  height: '40px',
                  borderRadius: '4px',
                  backgroundColor: splitColors[getSplitStatus(i - 1)],
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  color: '#fff',
                  fontSize: '12px',
                  transition: 'all 0.3s'
                }"
              >
                {{ i }}
              </div>
            </div>
            <div style="margin-top: 16px; display: flex; gap: 16px; color: #999; font-size: 12px;">
              <span><span style="display: inline-block; width: 12px; height: 12px; background: #333; border-radius: 2px; margin-right: 4px;"></span>等待中</span>
              <span><span style="display: inline-block; width: 12px; height: 12px; background: #2080f0; border-radius: 2px; margin-right: 4px;"></span>运行中</span>
              <span><span style="display: inline-block; width: 12px; height: 12px; background: #18a058; border-radius: 2px; margin-right: 4px;"></span>已完成</span>
            </div>
          </n-card>
        </n-gi>
      </n-grid>
    </n-spin>
  </div>
</template>
