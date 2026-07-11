import { createApp } from 'vue'
import { createPinia } from 'pinia'

import App from './App.vue'
import { configureApi } from './api/client'
import { installElementPlus } from './plugins/element-plus'
import './plugins/element-plus-styles'
import router from './router'
import './styles.css'

configureApi()

const app = createApp(App)

installElementPlus(app)

app.use(createPinia()).use(router).mount('#app')
