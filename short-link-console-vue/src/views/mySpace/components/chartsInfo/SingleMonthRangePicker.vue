<template>
  <el-popover
    v-model:visible="visible"
    placement="bottom-end"
    :width="430"
    trigger="click"
    popper-class="smrp-popper"
  >
    <template #reference>
      <div class="smrp-trigger">
        <span :class="{ 'smrp-ph': !displayText }">{{ displayText || '请选择日期范围' }}</span>
        <el-icon class="smrp-trigger-icon"><Calendar /></el-icon>
      </div>
    </template>

    <div class="smrp-panel">
      <div class="smrp-shortcuts">
        <div
          v-for="s in shortcutList"
          :key="s.text"
          class="smrp-shortcut"
          @click="applyShortcut(s)"
        >
          {{ s.text }}
        </div>
      </div>

      <div class="smrp-calendar">
        <div class="smrp-header">
          <span class="smrp-nav" @click="changeMonth(-1)">‹</span>
          <span class="smrp-title">{{ viewYear }} 年 {{ viewMonth + 1 }} 月</span>
          <span class="smrp-nav" @click="changeMonth(1)">›</span>
        </div>
        <div class="smrp-week">
          <span v-for="w in weekLabels" :key="w">{{ w }}</span>
        </div>
        <div class="smrp-grid">
          <span
            v-for="(cell, idx) in cells"
            :key="idx"
            class="smrp-cell"
            :class="cellClass(cell)"
            @click="onPick(cell)"
          >
            <span v-if="cell.day">{{ cell.day }}</span>
          </span>
        </div>
      </div>
    </div>
  </el-popover>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { Calendar } from '@element-plus/icons-vue'

const props = defineProps({
  modelValue: {
    type: Array,
    default: () => []
  }
})
const emit = defineEmits(['update:modelValue', 'change'])

const startOfDay = (d) => {
  const x = new Date(d)
  x.setHours(0, 0, 0, 0)
  return x
}
const addDays = (d, n) => {
  const x = new Date(d)
  x.setDate(x.getDate() + n)
  return x
}
const pad = (n) => String(n).padStart(2, '0')
const fmt = (d) => (d ? `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}` : '')
// 只取日期部分，兼容 "2026-11-30 00:00:00" / "2026-11-30" 两种输入，避免出现 NaN
const toDateOnly = (s) => {
  if (!s) return ''
  const m = String(s).trim().match(/^(\d{4})-(\d{1,2})-(\d{1,2})/)
  return m ? `${m[1]}-${pad(Number(m[2]))}-${pad(Number(m[3]))}` : ''
}
const parse = (s) => {
  const d = toDateOnly(s)
  if (!d) return null
  const [y, m, day] = d.split('-').map(Number)
  const dt = new Date(y, m - 1, day)
  return isNaN(dt.getTime()) ? null : dt
}

const today = startOfDay(new Date())
// 明细类统计后端仅支持最近30天：可选范围限制在最近30天（含今天）
const minDate = addDays(today, -29)
const maxDate = today

const visible = ref(false)
const selStart = ref(null)
const selEnd = ref(null)
const viewYear = ref(today.getFullYear())
const viewMonth = ref(today.getMonth())

const weekLabels = ['一', '二', '三', '四', '五', '六', '日']

const syncFromModel = () => {
  const arr = props.modelValue || []
  selStart.value = parse(arr[0])
  selEnd.value = parse(arr[1])
  const anchor = selStart.value || today
  viewYear.value = anchor.getFullYear()
  viewMonth.value = anchor.getMonth()
}
watch(() => props.modelValue, syncFromModel, { immediate: true })

const displayText = computed(() => {
  const arr = props.modelValue || []
  const a = toDateOnly(arr[0])
  if (!a) return ''
  const b = toDateOnly(arr[1])
  return b ? `${a} ~ ${b}` : a
})

const cells = computed(() => {
  const first = new Date(viewYear.value, viewMonth.value, 1)
  const firstWeekday = (first.getDay() + 6) % 7 // 周一为第一列
  const daysInMonth = new Date(viewYear.value, viewMonth.value + 1, 0).getDate()
  const arr = []
  for (let i = 0; i < firstWeekday; i++) arr.push({ day: null })
  for (let d = 1; d <= daysInMonth; d++) {
    arr.push({ day: d, date: new Date(viewYear.value, viewMonth.value, d) })
  }
  while (arr.length % 7 !== 0) arr.push({ day: null })
  return arr
})

const isDisabled = (date) => date.getTime() < minDate.getTime() || date.getTime() > maxDate.getTime()
const sameDay = (a, b) => !!a && !!b && a.getTime() === b.getTime()

const cellClass = (cell) => {
  if (!cell.day) return 'is-empty'
  const d = cell.date
  const cls = []
  if (isDisabled(d)) cls.push('is-disabled')
  if (sameDay(d, today)) cls.push('is-today')
  if (sameDay(d, selStart.value)) cls.push('is-start')
  if (sameDay(d, selEnd.value)) cls.push('is-end')
  if (selStart.value && selEnd.value && d > selStart.value && d < selEnd.value) cls.push('is-inrange')
  return cls
}

const commit = () => {
  if (!selStart.value || !selEnd.value) return
  const val = [fmt(selStart.value), fmt(selEnd.value)]
  emit('update:modelValue', val)
  emit('change', val)
  visible.value = false
}

const onPick = (cell) => {
  if (!cell.day || isDisabled(cell.date)) return
  const d = cell.date
  if (!selStart.value || (selStart.value && selEnd.value)) {
    selStart.value = d
    selEnd.value = null
    return
  }
  if (d.getTime() < selStart.value.getTime()) {
    selEnd.value = selStart.value
    selStart.value = d
  } else {
    selEnd.value = d
  }
  commit()
}

const changeMonth = (delta) => {
  let m = viewMonth.value + delta
  let y = viewYear.value
  if (m < 0) {
    m = 11
    y--
  } else if (m > 11) {
    m = 0
    y++
  }
  // 限制在可选范围（最近30天）所在月份内，避免翻到全灰、无法选择的空月份
  const target = new Date(y, m, 1)
  const minMonth = new Date(minDate.getFullYear(), minDate.getMonth(), 1)
  const maxMonth = new Date(maxDate.getFullYear(), maxDate.getMonth(), 1)
  if (target.getTime() < minMonth.getTime()) {
    y = minMonth.getFullYear()
    m = minMonth.getMonth()
  } else if (target.getTime() > maxMonth.getTime()) {
    y = maxMonth.getFullYear()
    m = maxMonth.getMonth()
  }
  viewMonth.value = m
  viewYear.value = y
}

const shortcutList = [
  { text: '今天', get: () => [today, today] },
  {
    text: '昨天',
    get: () => {
      const y = addDays(today, -1)
      return [y, y]
    }
  },
  { text: '近七天', get: () => [addDays(today, -6), today] },
  { text: '近三十天', get: () => [addDays(today, -29), today] }
]

const applyShortcut = (s) => {
  const [a, b] = s.get()
  selStart.value = a
  selEnd.value = b
  viewYear.value = a.getFullYear()
  viewMonth.value = a.getMonth()
  commit()
}
</script>

<style scoped>
.smrp-trigger {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 32px;
  padding: 0 10px;
  border: 1px solid #dcdfe6;
  border-radius: 6px;
  background: #fff;
  cursor: pointer;
  font-size: 13px;
  color: #4e5969;
  min-width: 210px;
  transition: border-color 0.2s;
}
.smrp-trigger:hover {
  border-color: #3464e0;
}
.smrp-trigger-icon {
  color: #6b7280;
  font-size: 14px;
}
.smrp-ph {
  color: #a8abb2;
}
.smrp-panel {
  display: flex;
}
.smrp-shortcuts {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding-right: 12px;
  margin-right: 12px;
  border-right: 1px solid #ebeef5;
}
.smrp-shortcut {
  padding: 6px 10px;
  font-size: 13px;
  color: #4e5969;
  border-radius: 4px;
  cursor: pointer;
  white-space: nowrap;
}
.smrp-shortcut:hover {
  background: #f2f6ff;
  color: #3464e0;
}
.smrp-calendar {
  flex: 1;
}
.smrp-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}
.smrp-title {
  font-size: 14px;
  font-weight: 600;
  color: #1d2129;
}
.smrp-nav {
  cursor: pointer;
  width: 24px;
  height: 24px;
  line-height: 22px;
  text-align: center;
  border-radius: 4px;
  color: #4e5969;
  font-size: 16px;
  user-select: none;
}
.smrp-nav:hover {
  background: #f2f6ff;
  color: #3464e0;
}
.smrp-week {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  margin-bottom: 4px;
}
.smrp-week span {
  text-align: center;
  font-size: 12px;
  color: #6b7280;
  padding: 4px 0;
}
.smrp-grid {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 2px;
}
.smrp-cell {
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  color: #4e5969;
  border-radius: 4px;
  cursor: pointer;
}
.smrp-cell.is-empty {
  visibility: hidden;
  cursor: default;
}
.smrp-cell.is-disabled {
  color: #c9cdd4;
  cursor: not-allowed;
}
.smrp-cell.is-today {
  color: #3464e0;
  font-weight: 600;
}
.smrp-cell:not(.is-disabled):not(.is-empty):hover {
  background: #f2f6ff;
}
.smrp-cell.is-inrange {
  background: #e8effd;
  color: #3464e0;
  border-radius: 0;
}
.smrp-cell.is-start,
.smrp-cell.is-end {
  background: #3464e0;
  color: #fff;
  font-weight: 600;
}
</style>
