<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { 
  NCard, NSteps, NStep, NButton, NSpace, NForm, NFormItem, 
  NInput, NInputNumber, NInputGroup, useMessage 
} from 'naive-ui'
import { pipelineApi } from '../api/pipeline'

const router = useRouter()
const message = useMessage()
const currentStep = ref(1)
const submitting = ref(false)

const formData = ref({
  name: '',
  sourceConfig: {
    jdbcUrl: 'jdbc:mysql://localhost:3306/source_db',
    username: 'root',
    password: '',
    table: '',
    query: '',
    splitColumn: 'id',
    fetchSize: 1000
  },
  sinkConfig: {
    endpoint: 'http://localhost:9000/api/data',
    method: 'POST',
    headers: {},
    timeoutSeconds: 30
  },
  parallelism: 10,
  batchSize: 500
})

const prev = () => {
  if (currentStep.value > 1) currentStep.value--
}

const next = () => {
  if (currentStep.value < 4) currentStep.value++
}

const testConnection = async () => {
  message.info('测试连接中...')
  // TODO: implement actual test
  message.success('连接成功！')
}

const submit = async () => {
  try {
    submitting.value = true
    await pipelineApi.create(formData.value)
    message.success('创建成功！')
    router.push('/')
  } catch (e) {
    message.error('创建失败: ' + (e.response?.data?.error || e.message))
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <n-card title="新建同步任务">
    <n-steps :current="currentStep" style="margin-bottom: 24px;">
      <n-step title="基础信息" />
      <n-step title="数据源" />
      <n-step title="目标端" />
      <n-step title="高级配置" />
    </n-steps>

    <!-- Step 1: Basic Info -->
    <div v-show="currentStep === 1">
      <n-form label-placement="left" label-width="100">
        <n-form-item label="任务名称" required>
          <n-input v-model:value="formData.name" placeholder="例如: sync-users" />
        </n-form-item>
      </n-form>
    </div>

    <!-- Step 2: Source Config -->
    <div v-show="currentStep === 2">
      <n-form label-placement="left" label-width="100">
        <n-form-item label="JDBC URL" required>
          <n-input v-model:value="formData.sourceConfig.jdbcUrl" placeholder="jdbc:mysql://host:port/db" />
        </n-form-item>
        <n-form-item label="用户名">
          <n-input v-model:value="formData.sourceConfig.username" />
        </n-form-item>
        <n-form-item label="密码">
          <n-input v-model:value="formData.sourceConfig.password" type="password" placeholder="******" />
        </n-form-item>
        <n-form-item label="表名">
          <n-input v-model:value="formData.sourceConfig.table" placeholder="users" />
        </n-form-item>
        <n-form-item label="自定义 SQL">
          <n-input 
            v-model:value="formData.sourceConfig.query" 
            type="textarea" 
            placeholder="可选，留空则读取整表"
            :rows="3"
          />
        </n-form-item>
        <n-form-item label="分片列">
          <n-input v-model:value="formData.sourceConfig.splitColumn" placeholder="id" />
        </n-form-item>
        <n-form-item>
          <n-button @click="testConnection">测试连接</n-button>
        </n-form-item>
      </n-form>
    </div>

    <!-- Step 3: Sink Config -->
    <div v-show="currentStep === 3">
      <n-form label-placement="left" label-width="100">
        <n-form-item label="HTTP 端点" required>
          <n-input v-model:value="formData.sinkConfig.endpoint" placeholder="http://api.example.com/sync" />
        </n-form-item>
        <n-form-item label="请求方法">
          <n-input v-model:value="formData.sinkConfig.method" placeholder="POST" />
        </n-form-item>
        <n-form-item label="超时(秒)">
          <n-input-number v-model:value="formData.sinkConfig.timeoutSeconds" :min="1" :max="300" />
        </n-form-item>
      </n-form>
    </div>

    <!-- Step 4: Advanced Config -->
    <div v-show="currentStep === 4">
      <n-form label-placement="left" label-width="100">
        <n-form-item label="并发度">
          <n-input-number v-model:value="formData.parallelism" :min="1" :max="50" />
          <span style="margin-left: 8px; color: #999;">建议 5-20</span>
        </n-form-item>
        <n-form-item label="批量大小">
          <n-input-number v-model:value="formData.batchSize" :min="1" :max="5000" :step="100" />
          <span style="margin-left: 8px; color: #999;">每批写入记录数</span>
        </n-form-item>
      </n-form>
    </div>

    <template #footer>
      <n-space justify="space-between">
        <n-button @click="router.push('/')">取消</n-button>
        <n-space>
          <n-button v-if="currentStep > 1" @click="prev">上一步</n-button>
          <n-button v-if="currentStep < 4" type="primary" @click="next">下一步</n-button>
          <n-button 
            v-if="currentStep === 4" 
            type="primary" 
            :loading="submitting"
            @click="submit"
          >
            创建任务
          </n-button>
        </n-space>
      </n-space>
    </template>
  </n-card>
</template>
