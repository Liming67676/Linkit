<template>
  <div ref="chartDom" class="line-chart"></div>
</template>

<script setup>
import { nextTick, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'
import { useChartLifecycle } from './useChartLifecycle.js'

const props = defineProps({
  daily: {
    type: Array,
    default: () => []
  }
})

const chartDom = ref()
const totalPv = ref(0)
const pvList = ref([])
const uvList = ref([])
const uipList = ref([])
const dailyXAxis = ref([])
const { keepChart, emptyGraphic } = useChartLifecycle()

const render = () => {
  const dom = chartDom.value
  if (!dom) return
  const chart = keepChart(echarts.getInstanceByDom(dom) || echarts.init(dom))
  const isEmpty = !pvList.value.length || totalPv.value === 0
  chart.setOption(
    {
      graphic: emptyGraphic(isEmpty),
      tooltip: { trigger: 'axis' },
      legend: { data: ['访问次数', '访问人数', '访问IP数'] },
      grid: {
        left: '3%',
        right: '9%',
        bottom: '3%',
        containLabel: true
      },
      xAxis: {
        type: 'category',
        boundaryGap: false,
        data: dailyXAxis.value
      },
      yAxis: { type: 'value' },
      series: [
        { name: '访问次数', type: 'line', data: pvList.value },
        { name: '访问人数', type: 'line', data: uvList.value },
        { name: '访问IP数', type: 'line', data: uipList.value }
      ]
    },
    true
  )
}

watch(
  () => props.daily,
  () => {
    totalPv.value = 0
    pvList.value = []
    uvList.value = []
    uipList.value = []
    dailyXAxis.value = []
    props.daily?.forEach((item) => {
      const { pv, uv, uip, date } = item
      const parts = String(date || '').split('-')
      totalPv.value += pv
      pvList.value.push(pv)
      uvList.value.push(uv)
      uipList.value.push(uip)
      dailyXAxis.value.push(parts.length >= 3 ? `${parts[1]}月${parts[2]}日` : date)
    })
    render()
  },
  { immediate: true }
)

onMounted(() => nextTick(render))

defineExpose({ render })
</script>

<style lang="scss" scoped>
.line-chart {
  width: 100%;
  height: 100%;
}
</style>
