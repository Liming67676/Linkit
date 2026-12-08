<template>
  <el-table
    v-loading="loading"
    :data="data"
    height="calc(100vh - 280px)"
    style="width: 100%; max-width: 2000px"
    :header-cell-style="{ background: '#fafbfc', color: '#606266', fontWeight: 600 }"
    :default-sort="{ prop: 'createTime', order: 'descending' }"
    :row-key="rowKey"
    stripe
    @sort-change="handleSortChange"
  >
    <template #empty>
      <div class="empty-state">
        <Link class="el-icon empty-icon" />
        <span>{{ isRecycleBin ? '回收站暂无短链接' : '暂无链接' }}</span>
      </div>
    </template>
    <el-table-column type="selection" width="44" />
    <el-table-column
      prop="createTime"
      label="短链接信息"
      min-width="280"
      :sortable="isRecycleBin ? false : 'custom'"
      :sort-orders="['descending', 'ascending']"
    >
      <template #default="scope">
        <div class="link-info-cell" :class="{ expired: scope?.row?.validDateType === 1 && !isExpire(scope?.row?.validDate) }">
          <img
            :src="getImgUrl(scope.row.favicon)"
            :key="scope?.row?.id"
            width="20"
            height="20"
            class="favicon"
            alt=""
            referrerpolicy="no-referrer"
            loading="lazy"
            @error="onFaviconError"
          />
          <div class="link-meta">
            <el-tooltip :show-after="500" :content="scope.row.describe">
              <span class="link-title">{{ scope.row.describe }}</span>
            </el-tooltip>
            <div class="link-time">
              <span>{{ scope.row.createTime }}</span>
              <el-tooltip
                v-if="scope?.row?.validDateType === 1 && scope?.row?.validDate"
                :show-after="500"
                :content="'到期时间：' + scope?.row?.validDate"
              >
                <img v-if="isExpire(scope?.row?.validDate)" width="16" src="@/assets/png/沙漏倒计时.png" class="expire-icon" alt="" />
                <span v-else class="expired-tag">已失效</span>
              </el-tooltip>
            </div>
          </div>
        </div>
      </template>
    </el-table-column>
    <el-table-column label="短链接网址" min-width="300">
      <template #default="scope">
        <div class="url-cell">
          <div class="url-top">
            <el-tooltip content="复制链接" placement="top">
              <span>
                <CopyDocument class="el-icon copy-btn" @click="copyUrl(normalizeUrl(scope.row.fullShortUrl))" />
              </span>
            </el-tooltip>
            <el-link
              type="primary"
              :underline="false"
              target="_blank"
              :disabled="scope?.row?.validDateType === 1 && !isExpire(scope?.row?.validDate)"
              :href="normalizeUrl(scope.row.fullShortUrl)"
              class="short-url"
            >
              {{ scope.row.domain + '/' + scope.row.shortUri }}
            </el-link>
          </div>
          <el-tooltip :show-after="500" :content="scope.row.originUrl">
            <span class="origin-url">{{ scope.row.originUrl }}</span>
          </el-tooltip>
        </div>
      </template>
    </el-table-column>
    <el-table-column label="操作" width="170" fixed="right">
      <template #default="scope">
        <div class="action-cell">
          <el-tooltip content="查看二维码" placement="top">
            <span><i class="iconfont icon-erweima action-btn qr-icon" @click="emit('qr', scope.row)"></i></span>
          </el-tooltip>
          <template v-if="selectedIndex !== -1">
            <el-tooltip content="查看统计" placement="top">
              <span><i class="iconfont icon-tongji action-btn chart-icon" @click="emit('charts', scope.row)"></i></span>
            </el-tooltip>
            <el-tooltip content="编辑" placement="top">
              <span><i class="iconfont icon-icon action-btn edit-icon" @click="emit('edit', scope.row)"></i></span>
            </el-tooltip>
            <el-tooltip content="移入回收站" placement="top">
              <span><i class="iconfont icon-shanchu action-btn delete-icon" @click="emit('delete', { row: scope.row, mode: 'recycle' })"></i></span>
            </el-tooltip>
          </template>
          <template v-else>
            <el-tooltip content="恢复" placement="top">
              <span>
                <i class="iconfont icon-huifu action-btn recover-icon" @click="emit('recover', scope.row)"></i>
              </span>
            </el-tooltip>
            <el-tooltip content="彻底删除" placement="top">
              <span><i class="iconfont icon-shanchu action-btn delete-icon" @click="emit('delete', { row: scope.row, mode: 'permanent' })"></i></span>
            </el-tooltip>
          </template>
        </div>
      </template>
    </el-table-column>
    <el-table-column label="访问次数" min-width="120" align="center">
      <template #header>
        <el-dropdown v-if="!isRecycleBin">
          <span class="column-header">
            访问次数
            <CaretBottom class="el-icon" />
          </span>
          <template #dropdown>
            <el-dropdown-item @click="emit('sort-tag', { tag: 'todayPv', idx: 1 })">今日访问次数</el-dropdown-item>
            <el-dropdown-item @click="emit('sort-tag', { tag: 'totalPv', idx: 1 })">累计访问次数</el-dropdown-item>
          </template>
        </el-dropdown>
        <span v-else class="column-header">访问次数</span>
      </template>
      <template #default="scope">
        <div class="stat-cell">
          <div class="stat-row today">
            <span class="stat-label">今日</span>
            <span class="stat-value">{{ scope.row.todayPv }}</span>
          </div>
          <div class="stat-row total">
            <span class="stat-label">累计</span>
            <span class="stat-value">{{ scope.row.totalPv }}</span>
          </div>
        </div>
      </template>
    </el-table-column>
    <el-table-column label="访问人数" min-width="120" align="center">
      <template #header>
        <el-dropdown v-if="!isRecycleBin">
          <span class="column-header">
            访问人数
            <CaretBottom class="el-icon" />
          </span>
          <template #dropdown>
            <el-dropdown-item @click="emit('sort-tag', { tag: 'todayUv', idx: 2 })">今日访问人数</el-dropdown-item>
            <el-dropdown-item @click="emit('sort-tag', { tag: 'totalUv', idx: 2 })">累计访问人数</el-dropdown-item>
          </template>
        </el-dropdown>
        <span v-else class="column-header">访问人数</span>
      </template>
      <template #default="scope">
        <div class="stat-cell">
          <div class="stat-row today">
            <span class="stat-label">今日</span>
            <span class="stat-value">{{ scope.row.todayUv }}</span>
          </div>
          <div class="stat-row total">
            <span class="stat-label">累计</span>
            <span class="stat-value">{{ scope.row.totalUv }}</span>
          </div>
        </div>
      </template>
    </el-table-column>
    <el-table-column label="IP数" min-width="120" align="center">
      <template #header>
        <el-dropdown v-if="!isRecycleBin">
          <span class="column-header">
            IP数
            <CaretBottom class="el-icon" />
          </span>
          <template #dropdown>
            <el-dropdown-item @click="emit('sort-tag', { tag: 'todayUip', idx: 3 })">今日IP数</el-dropdown-item>
            <el-dropdown-item @click="emit('sort-tag', { tag: 'totalUip', idx: 3 })">累计IP数</el-dropdown-item>
          </template>
        </el-dropdown>
        <span v-else class="column-header">IP数</span>
      </template>
      <template #default="scope">
        <div class="stat-cell">
          <div class="stat-row today">
            <span class="stat-label">今日</span>
            <span class="stat-value">{{ scope.row.todayUip }}</span>
          </div>
          <div class="stat-row total">
            <span class="stat-label">累计</span>
            <span class="stat-value">{{ scope.row.totalUip }}</span>
          </div>
        </div>
      </template>
    </el-table-column>
  </el-table>
  <div class="pagination-wrapper">
    <el-pagination
      :current-page="current"
      :page-size="size"
      :page-sizes="[10, 15, 20, 30]"
      layout="total, sizes, prev, pager, next, jumper"
      :total="total"
      @size-change="emit('size-change', $event)"
      @current-change="emit('current-change', $event)"
      background
    ></el-pagination>
  </div>
</template>

<script setup>
import { ElMessage } from 'element-plus'
import defaultImg from '@/assets/png/短链默认图标.png'

const props = defineProps({
  data: {
    type: Array,
    default: () => []
  },
  loading: Boolean,
  isRecycleBin: Boolean,
  selectedIndex: {
    type: Number,
    default: 0
  },
  current: {
    type: Number,
    default: 1
  },
  size: {
    type: Number,
    default: 10
  },
  total: {
    type: Number,
    default: 0
  }
})

const emit = defineEmits([
  'sort-change',
  'sort-tag',
  'qr',
  'charts',
  'edit',
  'delete',
  'recover',
  'size-change',
  'current-change'
])

const rowKey = (row) => `${row.id ?? ''}-${row.fullShortUrl ?? row.shortUri ?? ''}`

const getImgUrl = (url) => url ?? defaultImg

const onFaviconError = (e) => {
  const img = e.target
  if (!img || img.dataset.fallback) return
  img.dataset.fallback = '1'
  img.src = defaultImg
}

const isExpire = (time) => new Date().getTime() < new Date(time).getTime()

const normalizeUrl = (url) =>
  url?.startsWith('http://') || url?.startsWith('https://') ? url : `https://${url}`

let timer = ''
const copyUrl = (url) => {
  clearTimeout(timer)
  const input = document.createElement('input')
  input.value = url
  document.body.appendChild(input)
  input.select()
  const copied = document.execCommand('Copy')
  input.style.display = 'none'
  if (copied) {
    ElMessage.success('链接复制成功!')
  }
}

const handleSortChange = ({ prop, order }) => {
  if (props.isRecycleBin || prop !== 'createTime') return
  emit('sort-change', { order })
}
</script>

<style lang="scss" scoped>
$primary: #3464e0;
$text-primary: #1d2129;
$text-secondary: #4e5969;
$text-muted: #6b7280;
$border-color: #e5e6eb;
$card-bg: #ffffff;

.column-header {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  height: 23px;
  line-height: 23px;
  cursor: pointer;
  font-size: 13px;
  color: $text-secondary;
  user-select: none;

  &:hover {
    color: $primary;
  }

  &:focus,
  &:focus-visible {
    outline: none;
  }
}

.link-info-cell {
  display: flex;
  align-items: center;
  gap: 12px;

  &.expired {
    opacity: 0.6;
  }

  .favicon {
    border-radius: 6px;
    flex-shrink: 0;
    width: 24px;
    height: 24px;
  }

  .link-meta {
    display: flex;
    flex-direction: column;
    min-width: 0;

    .link-title {
      font-size: 14px;
      font-weight: 500;
      color: $text-primary;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .link-time {
      display: flex;
      align-items: center;
      gap: 8px;
      margin-top: 3px;

      span {
        font-size: 12px;
        color: $text-muted;
      }

      .expire-icon {
        flex-shrink: 0;
      }

      .expired-tag {
        font-size: 11px;
        color: #f56c6c;
        background: #fef0f0;
        padding: 1px 8px;
        border-radius: 4px;
        line-height: 18px;
      }
    }
  }
}

.url-cell {
  display: flex;
  flex-direction: column;
  gap: 6px;

  .url-top {
    display: flex;
    align-items: center;
    gap: 8px;

    .copy-btn {
      flex-shrink: 0;
      font-size: 18px;
      color: $text-muted;
      cursor: pointer;
      transition: all 0.2s;
      padding: 5px;
      border-radius: 6px;

      &:hover {
        color: #fff;
        background: $primary;
        box-shadow: 0 3px 10px rgba(52, 100, 224, 0.4);
      }
    }
  }

  .short-url {
    font-size: 13px;
    font-weight: 500;
  }

  .origin-url {
    font-size: 12px;
    color: $text-muted;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    width: 100%;
    max-width: 100%;
    padding-left: 24px;
  }
}

.action-cell {
  display: flex;
  align-items: center;
  gap: 6px;
}

.action-btn {
  font-size: 20px;
  cursor: pointer;
  transition: all 0.2s;
  padding: 6px;
  border-radius: 8px;

  &:hover {
    background: #f0f2f5;
    transform: translateY(-1px);
  }
}

.action-btn.chart-icon {
  color: #6366f1;

  &:hover {
    color: #4f46e5;
    background: #eef2ff;
  }
}

.action-btn.edit-icon {
  color: #0ea5e9;

  &:hover {
    color: #0284c7;
    background: #ecfeff;
  }
}

.action-btn.delete-icon {
  color: #94a3b8;

  &:hover {
    color: #ef4444;
    background: #fef2f2;
  }
}

.action-btn.recover-icon {
  color: #10b981;

  &:hover {
    color: #059669;
    background: #ecfdf5;
  }
}

.action-btn.qr-icon {
  color: #10b981;

  &:hover {
    color: #059669;
    background: #ecfdf5;
  }
}

.stat-cell {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;

  .stat-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    width: 100%;
    max-width: 104px;

    .stat-label {
      font-size: 12px;
      color: $text-muted;
    }

    .stat-value {
      font-size: 14px;
      font-weight: 600;
      color: $text-primary;
      font-variant-numeric: tabular-nums;
      text-align: right;
    }
  }
}

.pagination-wrapper {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 24px;
  border-top: 1px solid $border-color;
  flex-shrink: 0;
  background: $card-bg;
  max-width: 2000px;
  width: 100%;

  :deep(.el-pagination) {
    font-weight: 400;
  }

  :deep(.el-pagination button) {
    border-radius: 6px;
  }

  :deep(.el-pager li) {
    border-radius: 6px;
    margin: 0 2px;
    font-weight: 500;
    min-width: 32px;
    height: 32px;
    line-height: 32px;

    &.is-active {
      background: $primary;
      color: #fff;
    }

    &:hover:not(.is-active) {
      color: $primary;
    }
  }

  :deep(.el-pagination .el-input__wrapper) {
    border-radius: 6px;
  }
}

.empty-state {
  height: 40vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 16px;
  color: $text-muted;

  .empty-icon {
    font-size: 56px;
    opacity: 0.45;
  }

  span {
    font-size: 15px;
    color: $text-muted;
  }
}

.el-table {
  --el-table-border-color: #{$border-color};
  flex: 1 1 0;
  min-height: 0;
  height: auto !important;
  max-width: 2000px;
  width: 100%;
}

:deep(.el-table__inner-wrapper) {
  height: 100% !important;
}

:deep(.el-table__body-wrapper::-webkit-scrollbar) {
  width: 6px;
  height: 6px;
}

:deep(.el-table__body-wrapper::-webkit-scrollbar-thumb) {
  background: #d9dce1;
  border-radius: 3px;
}

:deep(.el-table__body-wrapper::-webkit-scrollbar-track) {
  background: transparent;
}

:deep(.el-table__body-wrapper::-webkit-scrollbar-thumb:hover) {
  background: #c2c6cc;
}

:deep(.el-checkbox__inner) {
  border-radius: 4px;
}
</style>
