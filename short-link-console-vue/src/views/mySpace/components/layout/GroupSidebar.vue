<template>
  <div class="options-box" :class="{ 'is-open': open }">
    <div class="option-title">
      <div class="title-left">
        <FolderOpened class="el-icon title-icon" />
        <span>短链分组</span>
        <span class="group-count">共{{ groups?.length }}组</span>
      </div>
      <el-tooltip content="新增分组" placement="right">
        <div class="add-group-btn" @click="emit('add-group')">
          <Plus class="el-icon" />
        </div>
      </el-tooltip>
    </div>
    <ul class="sortOptions">
      <li v-for="(item, index) in groups" :key="item.gid">
        <div class="item-box" :class="{ selectedItem: selectedIndex === index }" @click="emit('select', index)">
          <div class="item-left">
            <img src="@/assets/svg/移动竖.svg" width="12" class="drag-icon" alt="" />
            <Link class="el-icon group-icon" />
            <span class="over-text">{{ item.name }}</span>
          </div>
          <div class="item-right">
            <el-tooltip :show-after="500" content="查看图表" placement="left">
              <span>
                <Histogram
                  v-if="item.shortLinkCount !== 0 && item.shortLinkCount !== null"
                  class="el-icon action-icon"
                  @click.stop="emit('view-charts', { describe: item.name, gid: item.gid, group: true })"
                />
              </span>
            </el-tooltip>
            <el-dropdown trigger="click" @command="(cmd) => emit('group-action', { cmd, item })">
              <MoreFilled class="el-icon action-icon more-btn" />
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="edit">
                    <Edit class="el-icon" />编辑
                  </el-dropdown-item>
                  <el-dropdown-item command="delete" divided>
                    <Remove class="el-icon" />删除分组
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
            <span class="item-count">{{ item.shortLinkCount ?? 0 }}</span>
          </div>
        </div>
      </li>
    </ul>
    <div class="recycle-section">
      <div class="recycle-bin-item" :class="{ 'is-active': selectedIndex === -1 }" @click="emit('recycle')">
        <div class="recycle-left">
          <i class="iconfont icon-huishouzhan recycle-icon"></i>
          <span>回收站</span>
        </div>
        <span v-if="recycleBinNums > 0" class="recycle-badge">{{ recycleBinNums }}</span>
      </div>
    </div>
    <div class="user-footer">
      <div class="user-avatar">{{ userInitial }}</div>
      <div class="user-info-text">
        <span class="user-name">{{ userName }}</span>
        <span class="user-actions">
          <el-button text size="small" @click="emit('profile')">个人信息</el-button>
          <el-divider direction="vertical" />
          <el-button text size="small" @click="emit('logout')">退出</el-button>
        </span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { nextTick, onMounted } from 'vue'
import Sortable from 'sortablejs'

defineProps({
  groups: {
    type: Array,
    default: () => []
  },
  selectedIndex: {
    type: Number,
    default: 0
  },
  recycleBinNums: {
    type: Number,
    default: 0
  },
  userName: {
    type: String,
    default: ''
  },
  userInitial: {
    type: String,
    default: 'U'
  },
  open: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits([
  'select',
  'add-group',
  'view-charts',
  'group-action',
  'recycle',
  'profile',
  'logout',
  'sort'
])

onMounted(() => {
  nextTick(() => {
    const list = document.querySelector('.sortOptions')
    if (!list) return
    Sortable.create(list, {
      animation: 150,
      onEnd: ({ oldIndex, newIndex }) => {
        if (newIndex !== oldIndex) {
          emit('sort', { oldIndex, newIndex })
        }
      }
    })
  })
})
</script>

<style lang="scss" scoped>
$primary: #3464e0;
$primary-light: #4f7df3;
$primary-bg: #eef1fb;
$sidebar-bg: #ffffff;
$text-primary: #1d2129;
$text-secondary: #4e5969;
$text-muted: #6b7280;
$border-color: #e5e6eb;

.options-box {
  display: flex;
  flex-direction: column;
  width: 240px;
  height: 100%;
  background: $sidebar-bg;
  border-right: 1px solid $border-color;
  position: relative;
  overflow: hidden;
}

.option-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 60px;
  padding: 0 18px;
  border-bottom: 1px solid $border-color;
  flex-shrink: 0;

  .title-left {
    display: flex;
    align-items: center;
    gap: 10px;
  }

  .title-icon {
    font-size: 20px;
    color: $primary;
  }

  span {
    font-size: 16px;
    font-weight: 600;
    color: $text-primary;
  }

  .group-count {
    font-size: 12px;
    font-weight: 400;
    color: $text-muted;
    margin-left: 6px;
    background: #f2f4f8;
    padding: 2px 8px;
    border-radius: 10px;
  }

  .add-group-btn {
    width: 30px;
    height: 30px;
    display: flex;
    align-items: center;
    justify-content: center;
    border-radius: 8px;
    cursor: pointer;
    color: $text-muted;
    transition: all 0.2s;

    &:hover {
      background: $primary-bg;
      color: $primary;
    }
  }
}

.sortOptions {
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden;
  padding: 10px;
  margin: 0;
  list-style: none;

  li {
    padding: 0;
    margin-bottom: 2px;
  }

  &::-webkit-scrollbar {
    width: 6px;
  }

  &::-webkit-scrollbar-thumb {
    background: #d9dce1;
    border-radius: 3px;
  }

  &::-webkit-scrollbar-track {
    background: transparent;
  }
}

.item-box {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 44px;
  padding: 0 12px;
  border-radius: 10px;
  cursor: pointer;
  transition: all 0.2s;
  position: relative;

  &:hover {
    background: #f5f7fa;

    .action-icon {
      opacity: 1;
    }

    .item-count {
      opacity: 0;
    }
  }

  &.selectedItem {
    background: $primary-bg;
    color: $primary;
    box-shadow: inset 3px 0 0 $primary;

    .item-left span {
      color: $primary;
      font-weight: 600;
    }

    .group-icon {
      color: $primary;
    }

    .item-count {
      color: $primary;
      font-weight: 600;
    }
  }
}

.item-left {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
  flex: 1;

  .drag-icon {
    flex-shrink: 0;
    opacity: 0.3;
  }

  .group-icon {
    font-size: 17px;
    color: $text-muted;
    flex-shrink: 0;
  }

  .over-text {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    font-size: 14px;
    color: $text-primary;
  }
}

.item-right {
  display: flex;
  align-items: center;
  gap: 4px;
  flex-shrink: 0;
}

.action-icon {
  font-size: 16px;
  color: $text-muted;
  opacity: 0;
  transition: all 0.2s;
  cursor: pointer;
  padding: 3px;
  border-radius: 6px;

  &:hover {
    color: $primary;
    background: rgba(52, 100, 224, 0.1);
  }
}

.more-btn {
  opacity: 0;
}

.item-count {
  font-size: 12px;
  color: $text-muted;
  min-width: 22px;
  text-align: right;
  font-weight: 500;
  transition: opacity 0.2s;
}

.recycle-section {
  flex-shrink: 0;
  padding: 8px 10px 6px;
  border-top: 1px solid $border-color;
}

.recycle-bin-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 42px;
  padding: 0 12px;
  border-radius: 10px;
  cursor: pointer;
  transition: all 0.2s;
  color: $text-secondary;
  font-size: 14px;

  &:hover {
    background: #f5f7fa;
    color: $primary;
  }

  &.is-active {
    background: $primary-bg;
    color: $primary;
    font-weight: 600;
    box-shadow: inset 3px 0 0 $primary;

    .recycle-icon {
      color: $primary;
    }
  }

  .recycle-left {
    display: flex;
    align-items: center;
    gap: 10px;

    .recycle-icon {
      font-size: 17px;
      color: $text-muted;
    }
  }

  .recycle-badge {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-width: 22px;
    height: 22px;
    padding: 0 7px;
    background: #f0f2f5;
    border-radius: 11px;
    font-size: 11px;
    font-weight: 600;
    color: $text-muted;
  }

  &.is-active .recycle-badge {
    background: #dce3f8;
    color: $primary;
  }
}

.user-footer {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 14px 16px;
  border-top: 1px solid $border-color;
  background: #fafbfc;

  .user-avatar {
    width: 38px;
    height: 38px;
    border-radius: 50%;
    background: linear-gradient(135deg, $primary 0%, $primary-light 100%);
    color: #fff;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 15px;
    font-weight: 700;
    flex-shrink: 0;
    box-shadow: 0 2px 8px rgba(52, 100, 224, 0.3);
  }

  .user-info-text {
    display: flex;
    flex-direction: column;
    min-width: 0;
    flex: 1;

    .user-name {
      font-size: 14px;
      font-weight: 600;
      color: $text-primary;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .user-actions {
      display: flex;
      align-items: center;
      margin-top: 2px;

      :deep(.el-button) {
        font-size: 12px;
        color: $text-muted;

        &:hover {
          color: $primary;
        }
      }
    }
  }
}

/* 窄屏：侧栏改为可收起的抽屉，由父级 open 控制 */
@media (max-width: 1024px) {
  .options-box {
    position: fixed;
    top: 56px;
    left: 0;
    height: calc(100vh - 56px);
    z-index: 1600;
    transform: translateX(-100%);
    transition: transform 0.28s ease;
    box-shadow: 0 12px 32px rgba(0, 0, 0, 0.18);
  }

  .options-box.is-open {
    transform: translateX(0);
  }
}
</style>
