import { createApp } from 'vue'
import { createRouter, createWebHistory } from 'vue-router'
import naive from 'naive-ui'
import App from './App.vue'

// Import views
import Dashboard from './views/Dashboard.vue'
import PipelineCreate from './views/PipelineCreate.vue'
import PipelineMonitor from './views/PipelineMonitor.vue'

// Router configuration
const routes = [
    { path: '/', name: 'Dashboard', component: Dashboard },
    { path: '/create', name: 'Create', component: PipelineCreate },
    { path: '/monitor/:id', name: 'Monitor', component: PipelineMonitor }
]

const router = createRouter({
    history: createWebHistory(),
    routes
})

// Create app
const app = createApp(App)
app.use(router)
app.use(naive)
app.mount('#app')
