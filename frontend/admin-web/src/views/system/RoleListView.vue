<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { usePagination } from '@/composables/usePagination'
import { useAuthStore } from '@/stores/auth'
import {
  createRole,
  deleteRole,
  fetchPermissionDict,
  fetchRoles,
  updateRole,
  updateRolePermissions,
  type PermissionModule,
  type RoleItem,
} from '@/api/role'

const authStore = useAuthStore()

// ---------------- 角色列表 ----------------
const list = ref<RoleItem[]>([])
const loading = ref(false)
const { pagination, setTotal, resetPage } = usePagination(10)

async function loadRoles(): Promise<void> {
  loading.value = true
  try {
    const result = await fetchRoles({ page: pagination.page, size: pagination.size })
    if (result.list.length === 0 && result.total > 0 && pagination.page > 1) {
      pagination.page -= 1
      loading.value = false
      await loadRoles()
      return
    }
    list.value = result.list
    setTotal(result.total)
  } catch {
    list.value = []
    setTotal(0)
  } finally {
    loading.value = false
  }
}

function handlePageChange(page: number): void {
  pagination.page = page
  void loadRoles()
}

onMounted(() => {
  resetPage()
  void loadRoles()
})

function permissionSummary(role: RoleItem): string {
  if (role.isBuiltin) {
    return '全部权限'
  }
  return role.permissionCodes.length > 0 ? `已配置 ${role.permissionCodes.length} 项权限` : '未配置任何权限'
}

// ---------------- 新增 / 编辑角色弹窗 ----------------
const roleDialogVisible = ref(false)
const roleDialogMode = ref<'create' | 'edit'>('create')
const editingRole = ref<RoleItem | null>(null)
const roleFormRef = ref<FormInstance>()
const roleSubmitting = ref(false)
const roleForm = reactive({
  name: '',
  description: '',
})

const roleRules: FormRules = {
  name: [
    { required: true, message: '请输入角色名称', trigger: 'blur' },
    { max: 30, message: '角色名称长度不能超过 30 个字符', trigger: 'blur' },
  ],
  description: [{ max: 200, message: '描述长度不能超过 200 个字符', trigger: 'blur' }],
}

function openCreateDialog(): void {
  roleDialogMode.value = 'create'
  editingRole.value = null
  roleForm.name = ''
  roleForm.description = ''
  roleDialogVisible.value = true
}

function openEditDialog(role: RoleItem): void {
  roleDialogMode.value = 'edit'
  editingRole.value = role
  roleForm.name = role.name
  roleForm.description = role.description ?? ''
  roleDialogVisible.value = true
}

async function submitRoleForm(): Promise<void> {
  if (roleSubmitting.value) {
    return
  }
  const valid = await roleFormRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  roleSubmitting.value = true
  try {
    const payload = {
      name: roleForm.name.trim(),
      description: roleForm.description.trim() || undefined,
    }
    if (roleDialogMode.value === 'create') {
      const created = await createRole(payload)
      roleDialogVisible.value = false
      ElMessage.success('角色已创建')
      await loadRoles()
      // 有配置权限权限时，自动打开新角色的权限配置弹窗
      if (authStore.hasPermission('role:perm')) {
        await openPermissionDialog(created)
      } else {
        ElMessage.info('请继续为角色配置权限')
      }
    } else if (editingRole.value) {
      const roleId = editingRole.value.id
      await updateRole(roleId, payload)
      roleDialogVisible.value = false
      ElMessage.success('角色已保存')
      await loadRoles()
      if ((authStore.user?.roles ?? []).some((role) => role.id === roleId)) {
        await authStore.refreshCurrentUser().catch(() => undefined)
      }
    }
  } catch {
    // 错误提示已由请求拦截器统一处理
  } finally {
    roleSubmitting.value = false
  }
}

// ---------------- 配置 / 查看权限弹窗 ----------------
const permissionDialogVisible = ref(false)
const permissionRole = ref<RoleItem | null>(null)
const permissionModules = ref<PermissionModule[]>([])
const checkedCodes = ref<string[]>([])
const dictLoading = ref(false)
const permissionSubmitting = ref(false)

const isPermissionReadonly = computed(() => !!permissionRole.value?.isBuiltin)
const totalPermissionCount = computed(() =>
  permissionModules.value.reduce((total, module) => total + module.permissions.length, 0),
)

async function openPermissionDialog(role: RoleItem): Promise<void> {
  permissionRole.value = role
  checkedCodes.value = [...role.permissionCodes]
  permissionDialogVisible.value = true
  dictLoading.value = true
  try {
    const dict = await fetchPermissionDict()
    permissionModules.value = dict.modules
  } catch {
    permissionModules.value = []
  } finally {
    dictLoading.value = false
  }
}

function isModuleAllChecked(module: PermissionModule): boolean {
  return (
    module.permissions.length > 0 &&
    module.permissions.every((item) => checkedCodes.value.includes(item.code))
  )
}

function isModuleIndeterminate(module: PermissionModule): boolean {
  const count = module.permissions.filter((item) => checkedCodes.value.includes(item.code)).length
  return count > 0 && count < module.permissions.length
}

function toggleModule(module: PermissionModule, checked: boolean): void {
  const codes = module.permissions.map((item) => item.code)
  if (checked) {
    checkedCodes.value = Array.from(new Set([...checkedCodes.value, ...codes]))
  } else {
    const removeSet = new Set(codes)
    checkedCodes.value = checkedCodes.value.filter((code) => !removeSet.has(code))
  }
}

/** 模块级复选框切换：未全选则全选，已全选则全部取消 */
function onModuleToggle(module: PermissionModule): void {
  toggleModule(module, !isModuleAllChecked(module))
}

async function submitPermissions(): Promise<void> {
  if (!permissionRole.value || permissionSubmitting.value) {
    return
  }
  permissionSubmitting.value = true
  try {
    await updateRolePermissions(permissionRole.value.id, checkedCodes.value)
    ElMessage.success('权限已保存，拥有该角色的用户权限已即时生效')
    permissionDialogVisible.value = false
    await loadRoles()
    await authStore.refreshCurrentUser().catch(() => undefined)
  } catch {
    // 错误提示已由请求拦截器统一处理
  } finally {
    permissionSubmitting.value = false
  }
}

// ---------------- 删除角色 ----------------
async function handleDelete(role: RoleItem): Promise<void> {
  try {
    await ElMessageBox.confirm(
      `确定删除角色「${role.name}」吗？删除后不可恢复，其权限配置一并删除。`,
      '删除角色',
      { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' },
    )
  } catch {
    return
  }
  try {
    await deleteRole(role.id)
    ElMessage.success('角色已删除')
    await loadRoles()
  } catch {
    // 错误提示已由请求拦截器统一处理（如仍有系统用户绑定该角色）
  }
}
</script>

<template>
  <div class="admin-page">
    <div class="page-hd">
      <div>
        <h1>角色管理</h1>
        <div class="sub">基于角色的访问控制（RBAC）：按「模块菜单 + 操作功能点」为角色勾选权限，系统用户可绑定多个角色</div>
      </div>
      <el-button v-perm="'role:add'" type="primary" :icon="Plus" @click="openCreateDialog">新增角色</el-button>
    </div>

    <div class="admin-card">
      <el-table v-loading="loading" :data="list" row-key="id" empty-text="暂无数据">
        <el-table-column label="角色" min-width="260">
          <template #default="{ row }">
            <div class="role-name-line">
              <strong class="role-name">{{ row.name }}</strong>
              <el-tag v-if="row.isBuiltin" size="small" effect="plain" class="mini-tag">内置</el-tag>
            </div>
            <div v-if="row.description" class="cell-sub">{{ row.description }}</div>
          </template>
        </el-table-column>
        <el-table-column label="权限概况" min-width="180">
          <template #default="{ row }">
            <span :class="{ 'muted-text': row.permissionCodes.length === 0 && !row.isBuiltin }">
              {{ permissionSummary(row) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="关联用户数" width="120" align="center">
          <template #default="{ row }">
            <span class="user-count">{{ row.userCount }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <div class="table-actions">
              <el-button v-perm="'role:perm'" link type="primary" size="small" @click="openPermissionDialog(row)">
                {{ row.isBuiltin ? '查看权限' : '配置权限' }}
              </el-button>
              <el-button
                v-if="!row.isBuiltin"
                v-perm="'role:edit'"
                link
                type="primary"
                size="small"
                @click="openEditDialog(row)"
              >
                编辑
              </el-button>
              <el-button
                v-if="!row.isBuiltin"
                v-perm="'role:delete'"
                link
                type="danger"
                size="small"
                @click="handleDelete(row)"
              >
                删除
              </el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div class="table-footer">
        <span class="table-total">共 {{ pagination.total }} 条</span>
        <el-pagination
          background
          layout="prev, pager, next"
          :current-page="pagination.page"
          :page-size="pagination.size"
          :total="pagination.total"
          @current-change="handlePageChange"
        />
      </div>
    </div>

    <!-- 新增 / 编辑角色 -->
    <el-dialog
      v-model="roleDialogVisible"
      :title="roleDialogMode === 'create' ? '新增角色' : '编辑角色'"
      width="480px"
      :close-on-click-modal="false"
      destroy-on-close
    >
      <el-form ref="roleFormRef" :model="roleForm" :rules="roleRules" label-position="top" hide-required-asterisk>
        <el-form-item label="角色名称" prop="name">
          <el-input v-model="roleForm.name" placeholder="请输入角色名称" maxlength="30" autocomplete="off" />
        </el-form-item>
        <el-form-item label="描述" prop="description">
          <el-input
            v-model="roleForm.description"
            type="textarea"
            :rows="3"
            placeholder="选填，简要说明该角色的职责范围"
            maxlength="200"
            show-word-limit
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="roleDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="roleSubmitting" @click="submitRoleForm">
          {{ roleDialogMode === 'create' ? '创建角色' : '保存' }}
        </el-button>
      </template>
    </el-dialog>

    <!-- 配置 / 查看角色权限 -->
    <el-dialog
      v-model="permissionDialogVisible"
      :title="`${isPermissionReadonly ? '查看权限' : '配置权限'} · ${permissionRole?.name ?? ''}`"
      width="760px"
      :close-on-click-modal="false"
      destroy-on-close
    >
      <div v-loading="dictLoading" class="perm-body">
        <el-alert
          v-if="isPermissionReadonly"
          title="内置超级管理员角色拥有全部后台权限，不可修改或删除"
          type="info"
          :closable="false"
          show-icon
          class="perm-banner"
        />
        <div v-else class="perm-banner perm-summary">
          已选择 <b>{{ checkedCodes.length }}</b> 项权限（共 {{ totalPermissionCount }} 项）
        </div>

        <div v-for="module in permissionModules" :key="module.moduleKey" class="perm-group">
          <div class="perm-group-head">
            <el-checkbox
              :model-value="isModuleAllChecked(module)"
              :indeterminate="isModuleIndeterminate(module)"
              :disabled="isPermissionReadonly"
              @change="onModuleToggle(module)"
            >
              {{ module.moduleName }}
            </el-checkbox>
            <span class="perm-group-count">{{ module.permissions.length }} 项</span>
          </div>
          <div class="perm-group-items">
            <el-checkbox
              v-for="permission in module.permissions"
              :key="permission.code"
              v-model="checkedCodes"
              :value="permission.code"
              :disabled="isPermissionReadonly"
            >
              {{ permission.actionName }}
            </el-checkbox>
          </div>
        </div>
      </div>
      <template #footer>
        <el-button @click="permissionDialogVisible = false">{{ isPermissionReadonly ? '关闭' : '取消' }}</el-button>
        <el-button
          v-if="!isPermissionReadonly"
          type="primary"
          :loading="permissionSubmitting"
          @click="submitPermissions"
        >
          保存权限
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.role-name-line {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}

.role-name {
  font-weight: 600;
  color: var(--ink);
}

.mini-tag {
  flex: none;
}

.muted-text {
  color: var(--muted);
}

.user-count {
  font-weight: 600;
  color: var(--ink-2);
}

/* ---------- 权限配置弹窗 ---------- */
.perm-body {
  max-height: 60vh;
  overflow-y: auto;
  padding-right: 4px;
}

.perm-banner {
  margin-bottom: 14px;
}

.perm-summary {
  padding: 8px 12px;
  border-radius: 9px;
  background: var(--primary-50);
  color: var(--ink-2);
  font-size: 13px;
}

.perm-summary b {
  color: var(--primary);
}

.perm-group {
  border: 1px solid var(--line);
  border-radius: 10px;
  padding: 10px 14px 12px;
  background: #fafbff;
}

.perm-group + .perm-group {
  margin-top: 10px;
}

.perm-group-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding-bottom: 6px;
  margin-bottom: 6px;
  border-bottom: 1px dashed var(--line);
}

.perm-group-head :deep(.el-checkbox__label) {
  font-weight: 600;
  color: var(--ink);
}

.perm-group-count {
  color: var(--muted);
  font-size: 12px;
  white-space: nowrap;
}

.perm-group-items {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(110px, 1fr));
  gap: 4px 8px;
}

.perm-group-items :deep(.el-checkbox) {
  margin-right: 0;
  height: 28px;
}
</style>
