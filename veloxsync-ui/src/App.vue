<script setup>
import { NConfigProvider, NLayout, NLayoutHeader, NLayoutContent, darkTheme } from 'naive-ui'
import { ref } from 'vue'

const theme = ref(darkTheme)
</script>

<template>
  <n-config-provider :theme="theme">
    <n-layout style="height: 100vh">
      <n-layout-header bordered style="height: 60px; padding: 0 24px; display: flex; align-items: center; justify-content: space-between;">
        <div style="display: flex; align-items: center; gap: 12px;">
          <span style="font-size: 24px;">⚡</span>
          <span style="font-size: 20px; font-weight: 600; color: #63e2b7;">VeloxSync</span>
        </div>
        <div style="color: #999; font-size: 12px;">高性能数据同步引擎</div>
      </n-layout-header>
      <n-layout-content style="padding: 24px; background: #18181c;">
        <router-view />
      </n-layout-content>
    </n-layout>
  </n-config-provider>
</template>

<style>
body {
  margin: 0;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
}
</style>
