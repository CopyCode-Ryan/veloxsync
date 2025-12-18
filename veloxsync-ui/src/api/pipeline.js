import axios from 'axios'

const api = axios.create({
    baseURL: '/api',
    headers: {
        'Content-Type': 'application/json'
    }
})

// Pipeline API
export const pipelineApi = {
    // List all pipelines
    list() {
        return api.get('/pipelines')
    },

    // Get pipeline by ID
    get(id) {
        return api.get(`/pipelines/${id}`)
    },

    // Get pipeline status
    getStatus(id) {
        return api.get(`/pipelines/${id}/status`)
    },

    // Create pipeline
    create(data) {
        return api.post('/pipelines', data)
    },

    // Start pipeline
    start(id) {
        return api.post(`/pipelines/${id}/start`)
    },

    // Stop pipeline
    stop(id) {
        return api.post(`/pipelines/${id}/stop`)
    },

    // Delete pipeline
    delete(id) {
        return api.delete(`/pipelines/${id}`)
    },

    // Test database connection
    testConnection(config) {
        return api.post('/pipelines/test-connection', config)
    }
}

export default api
