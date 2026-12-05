<template>
  <div v-if="!isEmpty" ref="chartDom" class="pie-chart"></div>
  <div v-else class="pie-empty">暂无数据</div>
  <div class="pie-legend">
    <div v-for="item in legend" :key="item.name" class="legend-item">
      <span class="legend-dot" :style="{ background: item.color }"></span>
      <span class="legend-label">{{ item.name }}</span>
      <span class="legend-value">{{ item.value }}</span>
      <span class="legend-pct">{{ item.pct }}%</span>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'
import { useChartLifecycle } from './useChartLifecycle.js'

const props = defineProps({
  labels: {
    type: Array,
    default: () => []
  },
  data: {
    type: Array,
    default: () => []
  },
  visible: Boolean
})

const PIE_COLORS = ['#6366f1', '#0ea5e9', '#10b981', '#f59e0b', '#ef4444']
const chartDom = ref()
const { keepChart } = useChartLifecycle()

const isEmpty = computed(() => props.data.every((item) => !Number(item)))

const legend = computed(() => {
  const total = props.data.reduce((sum, item) => sum + (Number(item) || 0), 0) || 1
  return props.labels.map((name, index) => ({
    name,
    value: props.data[index] || 0,
    pct: (((props.data[index] || 0) / total) * 100).toFixed(1),
    color: PIE_COLORS[index % PIE_COLORS.length]
  }))
})

const render = () => {
  const dom = chartDom.value
  if (!dom) return
  if (isEmpty.value) return
  const chart = keepChart(echarts.getInstanceByDom(dom) || echarts.init(dom))
  chart.setOption(
    {
      tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
      color: PIE_COLORS,
      series: [
        {
          type: 'pie',
          radius: ['50%', '75%'],
          avoidLabelOverlap: false,
          label: { show: false },
          emphasis: {
            label: { show: true, fontSize: 14, fontWeight: 'bold' },
            itemStyle: { shadowBlur: 10, shadowOffsetX: 0, shadowColor: 'rgba(0,0,0,0.5)' }
          },
          data: props.labels.map((name, index) => ({ name, value: props.data[index] || 0 }))
        }
      ]
    },
    true
  )
}

watch(
  () => [props.data, props.labels, props.visible],
  () => {
    if (props.visible) nextTick(render)
  },
  { deep: true }
)

onMounted(() => nextTick(render))

defineExpose({ render })
</script>

<style lang="scss" scoped>
.pie-chart {
  width: 96px;
  height: 96px;
  flex-shrink: 0;
}

.pie-empty {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 96px;
  height: 96px;
  flex-shrink: 0;
  color: #ababab;
  font-size: 12px;
}

.pie-legend {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 10px;
  min-width: 0;
}

.legend-item {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 11px;
  color: #4e5969;
}

.legend-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
}

.legend-label {
  flex: 1;
  min-width: 48px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.legend-value {
  color: #1d2129;
  font-weight: 600;
  min-width: 10px;
  text-align: right;
  font-variant-numeric: tabular-nums;
}

.legend-pct {
  color: #86909c;
  width: 38px;
  flex-shrink: 0;
  text-align: right;
  font-variant-numeric: tabular-nums;
}
</style>
