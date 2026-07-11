<script setup lang="ts">
import type { EChartsOption } from 'echarts'
import { BarChart, LineChart } from 'echarts/charts'
import {
  DataZoomComponent,
  GridComponent,
  LegendComponent,
  TooltipComponent
} from 'echarts/components'
import { init, use, type ECharts } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'

use([
  BarChart,
  LineChart,
  DataZoomComponent,
  GridComponent,
  LegendComponent,
  TooltipComponent,
  CanvasRenderer
])

const props = withDefaults(
  defineProps<{
    option: EChartsOption
    height?: number
  }>(),
  {
    height: 320
  }
)

const chartEl = ref<HTMLDivElement>()
let chart: ECharts | null = null
let resizeObserver: ResizeObserver | null = null
let resizeFrameId = 0

function renderChart() {
  if (!chartEl.value) {
    return
  }

  if (!chart) {
    chart = init(chartEl.value)
  }

  chart.setOption(props.option, true)
}

function resizeChart() {
  chart?.resize()
}

function scheduleResizeChart() {
  if (resizeFrameId) {
    return
  }

  resizeFrameId = window.requestAnimationFrame(() => {
    resizeFrameId = 0
    resizeChart()
  })
}

onMounted(() => {
  renderChart()
  window.addEventListener('resize', scheduleResizeChart)

  if (typeof ResizeObserver !== 'undefined' && chartEl.value) {
    resizeObserver = new ResizeObserver(scheduleResizeChart)
    resizeObserver.observe(chartEl.value)
  }

  scheduleResizeChart()
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', scheduleResizeChart)
  resizeObserver?.disconnect()
  resizeObserver = null

  if (resizeFrameId) {
    window.cancelAnimationFrame(resizeFrameId)
    resizeFrameId = 0
  }

  chart?.dispose()
  chart = null
})

watch(
  () => props.option,
  () => {
    renderChart()
    scheduleResizeChart()
  },
  { deep: true }
)
</script>

<template>
  <div ref="chartEl" class="chart-panel" :style="{ height: `${props.height}px` }" />
</template>

<style scoped>
.chart-panel {
  width: 100%;
}
</style>
