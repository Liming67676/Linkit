<template>
  <div class="top10-list">
    <div v-if="!mapData.length" class="top10-empty">所选日期内没有访问数据</div>
    <div v-for="(item, index) in mapData" :key="item.name" class="top10-item">
      <div class="key-value">
        <span class="kv-rank">{{ index + 1 }}</span>
        <span class="kv-name">{{ item.name }}</span>
        <span class="kv-bar"><span class="kv-bar-fill" :style="{ width: clampPct(item.ratio) + '%' }"></span></span>
        <span class="kv-ratio">{{ clampPct(item.ratio).toFixed(2) }}%</span>
        <span class="kv-count">{{ item.value }}次</span>
      </div>
    </div>
  </div>
  <div ref="chartDom" class="china-map"></div>
</template>

<script setup>
import { computed, nextTick, onMounted, ref } from 'vue'
import * as echarts from 'echarts'
import 'echarts/map/js/china.js'
import { useChartLifecycle } from './useChartLifecycle.js'

const props = defineProps({
  localeCnStats: {
    type: Array,
    default: () => []
  }
})

const chartDom = ref()
const { keepChart } = useChartLifecycle()

const clampPct = (value) => Math.min(Math.max(Number(value) || 0, 0), 100)
const normalizeProvince = (name) =>
  String(name || '').replace(/(维吾尔自治区|壮族自治区|回族自治区|特别行政区|自治区|省|市)$/, '')

const mapData = computed(() =>
  (props.localeCnStats || []).map((item) => ({
    name: normalizeProvince(item.locale),
    value: item.cnt,
    ratio: item.ratio
  }))
)

const total = computed(() => mapData.value.reduce((sum, item) => sum + (Number(item.value) || 0), 0))

const render = () => {
  const dom = chartDom.value
  if (!dom) return
  const chart = keepChart(echarts.getInstanceByDom(dom) || echarts.init(dom))
  chart.setOption(
    {
      tooltip: {
        formatter: (params) => `${params.name} : ${params.value || 0}`
      },
      visualMap: {
        min: 0,
        max: total.value,
        left: 'left',
        top: 'bottom',
        text: ['高', '低'],
        calculable: false,
        orient: 'horizontal',
        inRange: {
          color: ['#e0ffff', '#006edd'],
          symbolSize: [30, 100]
        }
      },
      series: {
        type: 'map',
        map: 'china',
        itemStyle: {
          emphasis: {
            areaColor: '#78dffc'
          }
        },
        data: mapData.value
      }
    },
    true
  )
}

onMounted(() => nextTick(render))

defineExpose({ render })
</script>

<style lang="scss" scoped>
.china-map {
  width: 280px;
  height: 200px;
  flex-shrink: 0;
}

.top10-list {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.top10-empty {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 120px;
  color: #ababab;
  font-size: 13px;
}

.top10-item {
  padding: 2px 0;
}

.key-value {
  display: grid;
  grid-template-columns: 24px minmax(70px, 110px) 1fr 64px 60px;
  align-items: center;
  gap: 10px;
  font-size: 13px;
  color: #4e5969;
}

.kv-rank {
  color: #86909c;
  text-align: center;
  font-variant-numeric: tabular-nums;
}

.kv-name {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.kv-bar {
  height: 8px;
  overflow: hidden;
  border-radius: 999px;
  background: #eef1f6;
}

.kv-bar-fill {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, #3464e0, #78dffc);
}

.kv-ratio,
.kv-count {
  color: #86909c;
  text-align: right;
  font-variant-numeric: tabular-nums;
}
</style>
