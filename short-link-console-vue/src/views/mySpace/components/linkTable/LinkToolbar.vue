<template>
  <div v-if="!isRecycleBin" class="toolbar">
    <div class="toolbar-left">
      <div class="quick-url-bar">
        <div class="quick-url-input-wrap">
          <el-input
            :model-value="quickUrl"
            placeholder="请输入 http:// 或 https:// 开头的链接，按 Enter 快速创建"
            size="default"
            @update:model-value="emit('update:quickUrl', $event)"
            @keyup.enter="emit('quick-submit')"
          ></el-input>
        </div>
        <el-button type="primary" :loading="quickUrlLoading" @click="emit('quick-submit')">
          <Plus class="el-icon" />创建短链
        </el-button>
      </div>
      <el-button class="btn-secondary" @click="emit('batch-create')">
        <Connection class="el-icon" />批量创建
      </el-button>
    </div>
  </div>
  <div v-else class="recycle-header">
    <i class="iconfont icon-huishouzhan recycle-icon"></i>
    <span class="recycle-title">回收站</span>
    <span class="recycle-count">共{{ recycleBinNums }}条短链接</span>
  </div>
</template>

<script setup>
defineProps({
  isRecycleBin: Boolean,
  recycleBinNums: {
    type: Number,
    default: 0
  },
  quickUrl: {
    type: String,
    default: ''
  },
  quickUrlLoading: Boolean
})

const emit = defineEmits(['update:quickUrl', 'quick-submit', 'batch-create'])
</script>

<style lang="scss" scoped>
$primary: #3464e0;
$card-bg: #ffffff;
$text-primary: #1d2129;
$text-secondary: #4e5969;
$text-muted: #6b7280;
$border-color: #e5e6eb;

.toolbar {
  padding: 20px 24px;
  border-bottom: 1px solid $border-color;
  background: $card-bg;
  max-width: 2000px;
  width: 100%;

  .toolbar-left {
    display: flex;
    gap: 12px;
    align-items: center;
    flex-wrap: wrap;
  }

  .quick-url-bar {
    display: flex;
    gap: 10px;
    flex: 1;
    min-width: 420px;

    .quick-url-input-wrap {
      flex: 1;
      position: relative;

      .el-input {
        width: 100%;

        :deep(.el-input__wrapper) {
          border-radius: 10px;
          box-shadow: 0 0 0 1px $border-color inset;
          transition: box-shadow 0.2s;

          &:hover {
            box-shadow: 0 0 0 1px $primary inset;
          }
        }

        :deep(.el-input__inner) {
          &::placeholder {
            color: $text-muted;
          }
        }
      }
    }

    .el-button {
      flex-shrink: 0;
      border-radius: 10px;
      height: 40px;
      padding: 0 22px;
      font-weight: 500;

      &:active {
        transform: scale(0.97);
      }
    }
  }
}

.btn-secondary {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 36px;
  padding: 0 20px;
  border-radius: 10px;
  font-weight: 500;
  border: 1px solid $border-color;

  &:hover {
    border-color: $primary;
    color: $primary;
  }
}

.recycle-header {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 60px;
  padding: 0 24px;
  border-bottom: 1px solid $border-color;

  .recycle-icon {
    font-size: 22px;
    color: $text-muted;
  }

  .recycle-title {
    font-size: 17px;
    font-weight: 600;
    color: $text-primary;
  }

  .recycle-count {
    font-size: 13px;
    color: $text-muted;
    margin-left: 4px;
  }
}

@media (max-width: 600px) {
  .toolbar {
    padding: 12px;

    .toolbar-left {
      gap: 10px;
    }

    .quick-url-bar {
      flex: 1 1 100%;
      min-width: 0;

      .el-button {
        padding: 0 16px;
      }
    }
  }

  .btn-secondary {
    width: 100%;
    justify-content: center;
  }
}
</style>
