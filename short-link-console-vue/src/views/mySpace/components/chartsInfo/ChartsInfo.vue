<template>
  <el-drawer
    v-model="drawerVisible"
    direction="rtl"
    size="880px"
    :show-close="false"
    @opened="handleOpened"
    @close="handleClose"
  >
    <template #header>
      <div class="stats-drawer-header">
        <div class="stats-drawer-title">
          <img
            v-if="!isGroup"
            :src="getImgUrl(props.favicon)"
            width="28"
            height="28"
            class="stats-favicon"
            alt=""
            referrerpolicy="no-referrer"
            @error="onFaviconError"
          />
          <div class="stats-title-text">
            <span class="stats-title">统计报表 - {{ props.title }}</span>
            <span v-if="!isGroup" class="stats-links">
              <a class="stats-short-url" :href="normalizeUrl(props.fullShortUrl)" target="_blank" :title="props.fullShortUrl">
                {{ props.fullShortUrl }}
              </a>
              <span class="stats-link-sep">|</span>
              <span class="stats-origin-url" :title="props.originUrl">{{ props.originUrl }}</span>
            </span>
          </div>
        </div>
        <span v-if="isGroup" class="stats-group-nums">共{{ props.nums }}条短链接</span>
        <el-button text class="stats-close-btn" @click="handleClose">
          <Close class="el-icon" />
        </el-button>
      </div>
    </template>

    <div class="stats-body">
      <div class="stats-share-bar">
        <div class="share-actions">
          <el-dropdown trigger="click">
            <el-button text class="share-btn">
              <Share class="el-icon" />分享数据
            </el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="exportImage">
                  <Picture class="el-icon" /> 导出图片
                </el-dropdown-item>
                <el-dropdown-item v-if="!isGroup" @click="copyShareLink">
                  <Link class="el-icon" /> 链接分享
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
          <el-tooltip content="刷新数据" placement="top">
            <el-button text class="share-btn" @click="refreshData">
              <Refresh class="el-icon" />刷新数据
            </el-button>
          </el-tooltip>
        </div>
      </div>

      <div class="stats-tabs-row">
        <el-tabs v-model="showPane" class="stats-tabs">
          <el-tab-pane name="访问数据" label="访问数据" />
          <el-tab-pane name="历史记录" label="历史记录" />
        </el-tabs>
        <el-date-picker
          v-model="dateValue"
          type="daterange"
          range-separator="至"
          start-placeholder="开始时间"
          end-placeholder="结束时间"
          value-format="YYYY-MM-DD"
          :shortcuts="shortcuts"
          size="small"
        />
      </div>

      <div class="stats-content-area">
        <div v-show="showPane === '访问数据'" class="stats-scroll-area">
          <StatsOverview :pv="totalPv" :uv="totalUv" :uip="totalUip" />

          <div class="stats-card">
            <div class="stats-card-header">
              <span class="stats-card-title">访问趋势</span>
            </div>
            <div class="stats-card-body" style="height: 360px">
              <TrendChartCard ref="trendChartRef" :daily="props.info?.daily" />
            </div>
          </div>

          <div class="stats-card map-card">
            <div class="stats-card-header">
              <span class="stats-card-title">地区分布 TOP 10 省份</span>
            </div>
            <div class="stats-card-body">
              <RegionMapCard ref="regionMapRef" :locale-cn-stats="props.info?.localeCnStats" />
            </div>
          </div>

          <div class="stats-card">
            <div class="stats-card-header">
              <span class="stats-card-title">24小时分布</span>
            </div>
            <div class="stats-card-body">
              <BarChart
                style="height: 240px"
                :chartData="{
                  xAxis: [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23],
                  value: props.info?.hourStats || new Array(24).fill(0)
                }"
              ></BarChart>
            </div>
          </div>

          <div class="stats-row-pair">
            <div class="stats-card">
              <div class="stats-card-header">
                <span class="stats-card-title">高频访问IP</span>
              </div>
              <div class="stats-card-body">
                <KeyValue :dataLists="props.info?.topIpStats" style="min-height: 200px"></KeyValue>
              </div>
            </div>
            <div class="stats-card">
              <div class="stats-card-header">
                <span class="stats-card-title">一周分布</span>
              </div>
              <div class="stats-card-body">
                <BarChart
                  style="height: 200px"
                  :chartData="{
                    xAxis: ['周一', '周二', '周三', '周四', '周五', '周六', '周日'],
                    value: props.info?.weekdayStats || new Array(7).fill(0)
                  }"
                ></BarChart>
              </div>
            </div>
          </div>

          <div class="stats-row-pair">
            <div class="stats-card">
              <div class="stats-card-header">
                <span class="stats-card-title">操作系统</span>
              </div>
              <div class="stats-card-body">
                <ProgressLine style="min-height: 200px" :dataLists="props.info?.osStats"></ProgressLine>
              </div>
            </div>
            <div class="stats-card">
              <div class="stats-card-header">
                <span class="stats-card-title">访问浏览器</span>
              </div>
              <div class="stats-card-body">
                <ProgressLine style="min-height: 200px" :dataLists="props.info?.browserStats"></ProgressLine>
              </div>
            </div>
          </div>

          <div class="stats-row-triple">
            <div v-if="!isGroup" class="stats-card">
              <div class="stats-card-header">
                <span class="stats-card-title">访客类型</span>
              </div>
              <div class="stats-card-body stats-pie-body">
                <PieStatCard
                  ref="pieUserTypeRef"
                  :labels="['新访客', '旧访客']"
                  :data="userTypeList"
                  :visible="drawerVisible"
                />
              </div>
            </div>
            <div class="stats-card">
              <div class="stats-card-header">
                <span class="stats-card-title">访问网络</span>
              </div>
              <div class="stats-card-body stats-pie-body">
                <PieStatCard
                  ref="pieNetworkRef"
                  :labels="networkLabels"
                  :data="netWorkList"
                  :visible="drawerVisible"
                />
              </div>
            </div>
            <div class="stats-card">
              <div class="stats-card-header">
                <span class="stats-card-title">访问设备</span>
              </div>
              <div class="stats-card-body stats-pie-body">
                <PieStatCard
                  ref="pieDeviceRef"
                  :labels="deviceLabels"
                  :data="deviceList"
                  :visible="drawerVisible"
                />
              </div>
            </div>
          </div>
        </div>

        <div v-show="showPane === '历史记录'" class="stats-scroll-area">
          <div class="stats-card">
            <div class="stats-card-header">
              <span class="stats-card-title">访问记录</span>
            </div>
            <div class="stats-card-body" style="padding: 0">
              <AccessRecordTable
                ref="accessTableRef"
                :table-info="tableInfo"
                :is-group="isGroup"
                :current="pageParams.current"
                :size="pageParams.size"
                :total="totalNums"
                @size-change="onSizeChange"
                @current-change="onCurrentChange"
              />
            </div>
          </div>
        </div>
      </div>
    </div>
  </el-drawer>
</template>

<script setup>
import { nextTick, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import html2canvas from 'html2canvas'
import BarChart from './BarChart.vue'
import KeyValue from './KeyValue.vue'
import ProgressLine from './ProgressLine.vue'
import StatsOverview from './StatsOverview.vue'
import TrendChartCard from './TrendChartCard.vue'
import RegionMapCard from './RegionMapCard.vue'
import PieStatCard from './PieStatCard.vue'
import AccessRecordTable from './AccessRecordTable.vue'
import defaultImg from '@/assets/png/短链默认图标.png'
import { getLastWeekFormatDate, getTodayFormatDate } from '@/utils/plugins.js'

const props = defineProps({
  title: {
    type: String,
    default: '默认标题'
  },
  info: Object,
  tableInfo: Object,
  isGroup: Boolean,
  nums: Number,
  favicon: String,
  originUrl: String,
  fullShortUrl: String
})

const emit = defineEmits(['changeTime', 'changePage', 'loadAccessRecords'])

const shortcuts = [
  {
    text: '今天',
    value: () => {
      const end = new Date()
      const start = new Date()
      start.setTime(start.getTime())
      return [start, end]
    }
  },
  {
    text: '昨天',
    value: () => {
      const start = new Date()
      start.setTime(start.getTime() - 3600 * 1000 * 24)
      return [start, start]
    }
  },
  {
    text: '近七天',
    value: () => {
      const end = new Date()
      const start = new Date()
      start.setTime(start.getTime() - 3600 * 1000 * 24 * 7)
      return [start, end]
    }
  },
  {
    text: '近三十天',
    value: () => {
      const end = new Date()
      const start = new Date()
      start.setTime(start.getTime() - 3600 * 1000 * 24 * 30)
      return [start, end]
    }
  }
]

const getImgUrl = (url) => url ?? defaultImg
const onFaviconError = (event) => {
  const img = event.target
  if (!img || img.dataset.fallback) return
  img.dataset.fallback = '1'
  img.src = defaultImg
}

const showPane = ref('访问数据')
const drawerVisible = ref(false)
const dateValue = ref([getLastWeekFormatDate(), getTodayFormatDate()])

watch(
  () => dateValue.value,
  (newValue) => {
    if (!drawerVisible.value) return
    emit('changeTime', newValue)
    if (showPane.value === '历史记录') {
      emit('loadAccessRecords')
    }
  }
)

const pageParams = reactive({
  current: 1,
  size: 10
})
const totalNums = ref(0)
const accessTableRef = ref()
const trendChartRef = ref()
const regionMapRef = ref()
const pieUserTypeRef = ref()
const pieNetworkRef = ref()
const pieDeviceRef = ref()

const onSizeChange = (value) => {
  pageParams.size = value
  pageParams.current = 1
}
const onCurrentChange = (value) => {
  pageParams.current = value
}

watch(
  () => props.tableInfo,
  () => {
    totalNums.value = props.tableInfo?.data?.data?.total
  }
)
watch(
  () => pageParams,
  (newValue) => {
    if (!newValue && !drawerVisible.value) return
    emit('changePage', newValue)
  },
  { deep: true }
)
watch(
  () => showPane.value,
  (newValue) => {
    if (newValue === '历史记录') {
      emit('loadAccessRecords')
      nextTick(() => accessTableRef.value?.layout?.())
    }
  }
)

const handleClose = () => {
  dateValue.value = null
  drawerVisible.value = false
  showPane.value = '访问数据'
  dateValue.value = [getLastWeekFormatDate(), getTodayFormatDate()]
}
const isVisible = () => {
  drawerVisible.value = true
}
const unVisible = () => {
  drawerVisible.value = false
}
defineExpose({ unVisible, isVisible })

const totalPv = ref(0)
const totalUv = ref(0)
const totalUip = ref(0)
watch(
  () => props.info?.daily,
  () => {
    totalPv.value = 0
    totalUv.value = 0
    totalUip.value = 0
    props.info?.daily?.forEach((item) => {
      totalPv.value += item.pv || 0
      totalUv.value += item.uv || 0
      totalUip.value += item.uip || 0
    })
  },
  { immediate: true }
)

const userTypeList = ref([0, 0])
const deviceList = ref([0, 0])
const deviceLabels = ref(['电脑', '移动设备'])
const netWorkList = ref([0, 0])
const networkLabels = ref(['WIFI', '移动数据'])

const groupCounts = (list, key, groups) => {
  const data = groups.map(() => 0)
  let other = 0
  ;(list || []).forEach((item) => {
    const name = String(item?.[key] ?? '')
    const cnt = Number(item?.cnt) || 0
    const index = groups.findIndex((names) => names.includes(name))
    if (index >= 0) {
      data[index] += cnt
    } else {
      other += cnt
    }
  })
  return { data, other }
}

watch(
  () => props.info?.uvTypeStats,
  () => {
    userTypeList.value = [0, 0]
    props.info?.uvTypeStats?.forEach((item) => {
      if (item.uvType === 'newUser') {
        userTypeList.value[0] = item.cnt
      } else if (item.uvType === 'oldUser') {
        userTypeList.value[1] = item.cnt
      }
    })
  },
  { immediate: true }
)
watch(
  () => props.info?.deviceStats,
  () => {
    const { data, other } = groupCounts(props.info?.deviceStats, 'device', [
      ['PC', '电脑'],
      ['手机', '平板', 'Mobile', 'Tablet']
    ])
    const labels = ['电脑', '移动设备']
    if (other > 0) {
      data.push(other)
      labels.push('未知设备')
    }
    deviceList.value = data
    deviceLabels.value = labels
  },
  { immediate: true }
)
watch(
  () => props.info?.networkStats,
  () => {
    const { data, other } = groupCounts(props.info?.networkStats, 'network', [
      ['WIFI'],
      ['4G', '5G', '3G', '2G', 'Mobile']
    ])
    const labels = ['WIFI', '移动数据']
    if (other > 0) {
      data.push(other)
      labels.push('未知网络')
    }
    netWorkList.value = data
    networkLabels.value = labels
  },
  { immediate: true }
)

const handleOpened = () => {
  nextTick(() => {
    trendChartRef.value?.render?.()
    regionMapRef.value?.render?.()
    pieUserTypeRef.value?.render?.()
    pieNetworkRef.value?.render?.()
    pieDeviceRef.value?.render?.()
    accessTableRef.value?.layout?.()
  })
}

const normalizeUrl = (url) => {
  if (!url) return ''
  return url.startsWith('http://') || url.startsWith('https://') ? url : `https://${url}`
}

const exportImage = async () => {
  const scrollEl = document.querySelector('.stats-scroll-area:not([style*="display: none"])')
  if (!scrollEl) {
    ElMessage.warning('未找到可导出的内容')
    return
  }
  ElMessage.info('正在生成报表图片...')
  const originalOverflow = scrollEl.style.overflow
  const originalHeight = scrollEl.style.height
  scrollEl.style.overflow = 'visible'
  scrollEl.style.height = 'auto'
  await nextTick()
  let wrapper = null
  try {
    wrapper = document.createElement('div')
    wrapper.style.cssText = 'padding:24px;background:#f8f9fc;font-family:system-ui,sans-serif;'
    const headerEl = document.createElement('div')
    headerEl.style.cssText = 'margin-bottom:20px;padding:0 4px;'
    const titleEl = document.createElement('div')
    titleEl.style.cssText = 'font-size:18px;font-weight:700;color:#1d2129;margin-bottom:8px;'
    titleEl.textContent = `统计报表 - ${props.title || ''}`
    headerEl.appendChild(titleEl)
    if (!props.isGroup && props.fullShortUrl) {
      const shortEl = document.createElement('div')
      shortEl.style.cssText = 'font-size:13px;color:#3464e0;font-weight:500;margin-bottom:4px;'
      shortEl.textContent = props.fullShortUrl
      headerEl.appendChild(shortEl)
    }
    if (!props.isGroup && props.originUrl) {
      const originEl = document.createElement('div')
      originEl.style.cssText =
        'font-size:12px;color:#86909c;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;max-width:800px;'
      originEl.textContent = props.originUrl
      headerEl.appendChild(originEl)
    }
    wrapper.appendChild(headerEl)
    const clone = scrollEl.cloneNode(true)
    clone.style.cssText = 'overflow:visible;height:auto;'
    wrapper.appendChild(clone)
    document.body.appendChild(wrapper)
    const canvas = await html2canvas(wrapper, {
      backgroundColor: '#f8f9fc',
      scale: 2,
      useCORS: true,
      logging: false
    })
    if (document.body.contains(wrapper)) document.body.removeChild(wrapper)
    scrollEl.style.overflow = originalOverflow
    scrollEl.style.height = originalHeight
    const link = document.createElement('a')
    link.download = `统计报表_${props.title || '数据'}_${Date.now()}.png`
    link.href = canvas.toDataURL('image/png')
    link.click()
    ElMessage.success('报表图片已导出')
  } catch (e) {
    if (wrapper && document.body.contains(wrapper)) document.body.removeChild(wrapper)
    scrollEl.style.overflow = originalOverflow
    scrollEl.style.height = originalHeight
    ElMessage.error('导出失败，请重试')
    console.error(e)
  }
}

const copyShareLink = () => {
  const shortUrl = props.fullShortUrl || ''
  navigator.clipboard
    .writeText(shortUrl)
    .then(() => {
      ElMessage.success('短链接已复制')
    })
    .catch(() => {
      ElMessage.warning('复制失败，请手动复制')
    })
}

const refreshData = () => {
  const value = dateValue.value
  if (value && value[0] && value[1]) {
    const cleanDates = [value[0].split(' ')[0], value[1].split(' ')[0]]
    emit('changeTime', cleanDates)
    ElMessage.success('数据已刷新')
  } else {
    ElMessage.warning('请先选择日期范围')
  }
}
</script>

<style lang="less" scoped>
.stats-body {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.stats-drawer-header {
  display: flex;
  align-items: center;
  width: 100%;
  gap: 12px;
}

.stats-drawer-title {
  display: flex;
  align-items: center;
  gap: 12px;
  flex: 1;
  min-width: 0;
}

.stats-favicon {
  border-radius: 6px;
  flex-shrink: 0;
}

.stats-title-text {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.stats-title {
  font-size: 18px;
  font-weight: 700;
  color: #1d2129;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.stats-origin-url {
  font-size: 12px;
  color: #86909c;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 260px;
}

.stats-links {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 2px;
  margin-top: 2px;
  font-size: 12px;
  line-height: 1.5;
}

.stats-link-sep {
  display: none;
}

.stats-short-url {
  color: #3464e0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 200px;
  font-weight: 500;
  text-decoration: none;
  cursor: pointer;

  &:hover {
    text-decoration: underline;
    color: #4f7df3;
  }
}

.stats-group-nums {
  color: #86909c;
  font-size: 13px;
  flex-shrink: 0;
}

.stats-close-btn {
  font-size: 20px;
  color: #86909c;
  flex-shrink: 0;
}

.stats-tabs-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid #e5e6eb;

  .stats-tabs {
    flex: 1;
    overflow: hidden;

    :deep(.el-tabs__header) {
      margin: 0;
    }

    :deep(.el-tabs__nav-wrap::after) {
      display: none;
    }
  }

  :deep(.el-date-editor--daterange.el-input__inner) {
    width: 260px;
  }
}

.stats-content-area {
  flex: 1;
  overflow: hidden;
  position: relative;
  padding-bottom: 24px;

  .stats-scroll-area {
    height: 100%;
    overflow-y: auto;
    padding: 16px 4px 32px 0;

    > .stats-card,
    > .stats-row-pair,
    > .stats-row-triple {
      margin-bottom: 20px;
    }

    > .stats-overview {
      margin-bottom: 24px;
    }

    > .stats-row-pair,
    > .stats-row-triple {
      margin-top: 0;
    }
  }
}

.stats-share-bar {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  padding: 6px 0;
}

.share-actions {
  display: flex;
  align-items: center;
  gap: 4px;
}

.share-btn {
  font-size: 13px;
  color: #4e5969;
  padding: 4px 10px;
  border-radius: 6px;

  &:hover {
    color: #3464e0;
    background: #eef1fb;
  }

  .el-icon {
    font-size: 16px;
    margin-right: 2px;
  }
}

.stats-row-pair,
.stats-row-triple {
  display: flex;
  gap: 16px;

  > .stats-card {
    flex: 1;
    min-width: 0;
  }
}

.stats-card {
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
  border: 1px solid #e5e6eb;
  overflow: hidden;
  transition: box-shadow 0.2s;

  &:hover {
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
  }
}

.stats-card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 20px;
  border-bottom: 1px solid #f0f1f3;
}

.stats-card-title {
  font-size: 14px;
  font-weight: 600;
  color: #1d2129;
}

.stats-card-body {
  padding: 16px 20px;
}

.map-card {
  .stats-card-body {
    display: flex;
    gap: 16px;
  }
}

.stats-pie-body {
  display: flex;
  align-items: center;
  gap: 8px;
}

:deep(.el-table) {
  --el-table-border-color: transparent;

  th.el-table__cell {
    border-bottom: 1px solid #e5e6eb;
  }

  td.el-table__cell {
    border-bottom: 1px solid #f0f1f3;
  }

  .el-table__body tr:hover > td.el-table__cell {
    background: #f8f9fc;
  }
}
</style>
