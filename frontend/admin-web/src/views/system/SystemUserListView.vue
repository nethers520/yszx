<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import { usePagination } from '@/composables/usePagination'
import { useAuthStore } from '@/stores/auth'
import { formatDateTime } from '@/utils/format'
import {
  createSystemUser,
  deleteSystemUser,
  fetchSystemUsers,
  resetSystemUserPassword,
  updateSystemUser,
  updateSystemUserStatus,
  type AccountStatus,
  type AdminUserItem,
} from '@/api/systemUser'
import { fetchRoles, type RoleItem } from '@/api/role'

const router = useRouter()
const authStore = useAuthStore()
const currentUserId = computed(() => authStore.user?.id ?? '')

// ---------------- 列表 ----------------
const keyword = ref('')
const list = ref<AdminUserItem[]>([])
const loading = ref(false)
const { pagination, setTotal, resetPage } = usePagination(10)

async function loadUsers(): Promise<void> {
  loading.value = true
  try {
    const result = await fetchSystemUsers({
      keyword: keyword.value.trim() || undefined,
      page: pagination.page,
      size: pagination.size,
    })
    // 删除 / 筛选后当前页为空时自动回退一页
    if (result.list.length === 0 && result.total > 0 && pagination.page > 1) {
      pagination.page -= 1
      loading.value = false
      await loadUsers()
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

function handleSearch(): void {
  resetPage()
  void loadUsers()
}

function handlePageChange(page: number): void {
  pagination.page = page
  void loadUsers()
}

onMounted(() => {
  void loadUsers()
})

// ---------------- 角色选项 ----------------
const roleOptions = ref<RoleItem[]>([])

async function loadRoleOptions(): Promise<void> {
  try {
    const result = await fetchRoles({ page: 1, size: 50 })
    roleOptions.value = result.list
  } catch {
    roleOptions.value = []
  }
}

// ---------------- 新增 / 编辑弹窗 ----------------
const userDialogVisible = ref(false)
const dialogMode = ref<'create' | 'edit'>('create')
const editingUser = ref<AdminUserItem | null>(null)
const userFormRef = ref<FormInstance>()
const userSubmitting = ref(false)
const userForm = reactive({
  account: '',
  name: '',
  password: '',
  roleIds: [] as string[],
  status: 'enabled' as AccountStatus,
})

const isEditingBuiltin = computed(() => dialogMode.value === 'edit' && !!editingUser.value?.isBuiltin)
const isEditingSelf = computed(() => dialogMode.value === 'edit' && editingUser.value?.id === currentUserId.value)

const userRules: FormRules = {
  account: [
    { required: true, message: '请输入账号', trigger: 'blur' },
    { pattern: /^[A-Za-z0-9_]{3,20}$/, message: '账号仅允许字母、数字、下划线，3～20 位', trigger: 'blur' },
  ],
  name: [
    { required: true, message: '请输入姓名', trigger: 'blur' },
    { max: 30, message: '姓名长度不能超过 30 个字符', trigger: 'blur' },
  ],
  password: [
    { required: true, message: '请输入初始密码', trigger: 'blur' },
    {
      pattern: /^(?=.*[A-Za-z])(?=.*\d).{6,20}$/,
      message: '初始密码需为 6～20 位，且至少包含字母和数字',
      trigger: 'blur',
    },
  ],
  roleIds: [{ type: 'array', required: true, min: 1, message: '请至少选择一个角色', trigger: 'change' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }],
}

function resetUserForm(): void {
  userForm.account = ''
  userForm.name = ''
  userForm.password = ''
  userForm.roleIds = []
  userForm.status = 'enabled'
}

function openCreateDialog(): void {
  dialogMode.value = 'create'
  editingUser.value = null
  resetUserForm()
  userDialogVisible.value = true
  void loadRoleOptions()
}

function openEditDialog(user: AdminUserItem): void {
  dialogMode.value = 'edit'
  editingUser.value = user
  resetUserForm()
  userForm.account = user.account
  userForm.name = user.name
  userForm.roleIds = user.roles.map((role) => role.id)
  userForm.status = user.status
  userDialogVisible.value = true
  void loadRoleOptions()
}

async function submitUserForm(): Promise<void> {
  if (userSubmitting.value) {
    return
  }
  const valid = await userFormRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }
  userSubmitting.value = true
  try {
    if (dialogMode.value === 'create') {
      await createSystemUser({
        account: userForm.account.trim(),
        name: userForm.name.trim(),
        password: userForm.password,
        roleIds: userForm.roleIds,
        status: userForm.status,
      })
      ElMessage.success('系统用户已创建')
    } else if (editingUser.value) {
      await updateSystemUser(editingUser.value.id, {
        name: userForm.name.trim(),
        roleIds: userForm.roleIds,
        status: userForm.status,
      })
      ElMessage.success('系统用户已保存')
      // 编辑的是自己时刷新当前登录用户信息与权限点
      if (editingUser.value.id === currentUserId.value) {
        await authStore.refreshCurrentUser().catch(() => undefined)
      }
    }
    userDialogVisible.value = false
    await loadUsers()
  } catch {
    // 错误提示已由请求拦截器统一处理
  } finally {
    userSubmitting.value = false
  }
}

// ---------------- 启用 / 禁用 ----------------
async function handleToggleStatus(user: AdminUserItem): Promise<void> {
  const nextStatus: AccountStatus = user.status === 'enabled' ? 'disabled' : 'enabled'
  if (nextStatus === 'disabled') {
    try {
      await ElMessageBox.confirm(
        `禁用后「${user.name}（${user.account}）」将无法登录，已登录会话会立即失效，确定禁用吗？`,
        '禁用系统用户',
        { confirmButtonText: '禁用', cancelButtonText: '取消', type: 'warning' },
      )
    } catch {
      return
    }
  }
  try {
    await updateSystemUserStatus(user.id, nextStatus)
    ElMessage.success(nextStatus === 'enabled' ? `已启用系统用户「${user.account}」` : `已禁用系统用户「${user.account}」`)
    await loadUsers()
  } catch {
    // 错误提示已由请求拦截器统一处理
  }
}

// ---------------- 重置密码弹窗 ----------------
const passwordDialogVisible = ref(false)
const resetPasswordTarget = ref<AdminUserItem | null>(null)
const passwordFormRef = ref<FormInstance>()
const passwordSubmitting = ref(false)
const passwordForm = reactive({
  newPassword: '',
  confirmPassword: '',
})

const passwordRules: FormRules = {
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    {
      pattern: /^(?=.*[A-Za-z])(?=.*\d).{6,20}$/,
      message: '新密码需为 6～20 位，且至少包含字母和数字',
      trigger: 'blur',
    },
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value !== passwordForm.newPassword) {
          callback(new Error('两次输入的新密码不一致'))
        } else {
          callback()
        }
      },
      trigger: 'blur',
    },
  ],
}

function openResetPassword(user: AdminUserItem): void {
  resetPasswordTarget.value = user
  passwordForm.newPassword = ''
  passwordForm.confirmPassword = ''
  passwordDialogVisible.value = true
}

async function submitResetPassword(): Promise<void> {
  if (passwordSubmitting.value) {
    return
  }
  const valid = await passwordFormRef.value?.validate().catch(() => false)
  if (!valid || !resetPasswordTarget.value) {
    return
  }
  passwordSubmitting.value = true
  try {
    const target = resetPasswordTarget.value
    await resetSystemUserPassword(target.id, passwordForm.newPassword)
    passwordDialogVisible.value = false
    if (target.id === currentUserId.value) {
      ElMessage.success('密码已重置，请使用新密码重新登录')
      authStore.clearAuth()
      await router.push('/login')
    } else {
      ElMessage.success(`已重置「${target.name}（${target.account}）」的密码`)
      await loadUsers()
    }
  } catch {
    // 错误提示已由请求拦截器统一处理
  } finally {
    passwordSubmitting.value = false
  }
}

// ---------------- 删除 ----------------
async function handleDelete(user: AdminUserItem): Promise<void> {
  try {
    await ElMessageBox.confirm(
      `确定删除系统用户「${user.name}（${user.account}）」吗？删除后不可恢复，其操作日志仍会保留。`,
      '删除系统用户',
      { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' },
    )
  } catch {
    return
  }
  try {
    await deleteSystemUser(user.id)
    ElMessage.success('系统用户已删除')
    await loadUsers()
  } catch {
    // 错误提示已由请求拦截器统一处理
  }
}
</script>

<template>
  <div class="admin-page">
    <div class="page-hd">
      <div>
        <h1>系统用户管理</h1>
        <div class="sub">后台人员使用独立账号体系，与学员账号相互隔离；系统用户权限为其所有角色权限的并集</div>
      </div>
      <el-button v-perm="'user:add'" type="primary" :icon="Plus" @click="openCreateDialog">新增系统用户</el-button>
    </div>

    <div class="admin-card">
      <div class="toolbar">
        <el-input
          v-model="keyword"
          placeholder="搜索账号 / 姓名"
          clearable
          style="width: 240px"
          :prefix-icon="Search"
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <el-button :icon="Search" @click="handleSearch">查询</el-button>
      </div>

      <el-table v-loading="loading" :data="list" row-key="id" empty-text="暂无数据">
        <el-table-column label="账号" min-width="170">
          <template #default="{ row }">
            <span class="account-cell">
              <strong class="account-text">{{ row.account }}</strong>
              <el-tag v-if="row.isBuiltin" size="small" effect="plain" class="mini-tag">内置</el-tag>
              <el-tag v-if="row.id === currentUserId" size="small" type="info" effect="light" class="mini-tag">
                当前登录
              </el-tag>
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="name" label="姓名" min-width="120" show-overflow-tooltip />
        <el-table-column label="角色" min-width="180">
          <template #default="{ row }">
            <template v-if="row.roles.length > 0">
              <el-tag
                v-for="role in row.roles"
                :key="role.id"
                size="small"
                effect="light"
                class="role-tag"
              >
                {{ role.name }}
              </el-tag>
            </template>
            <el-tag v-else size="small" type="danger" effect="light">未分配角色</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 'enabled' ? 'success' : 'danger'" effect="light" size="small">
              {{ row.status === 'enabled' ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="170">
          <template #default="{ row }">
            <span class="muted-text">{{ formatDateTime(row.createdAt) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="250" fixed="right">
          <template #default="{ row }">
            <div class="table-actions">
              <el-button v-perm="'user:edit'" link type="primary" size="small" @click="openEditDialog(row)">
                编辑
              </el-button>
              <el-button
                v-if="!row.isBuiltin && row.id !== currentUserId"
                v-perm="'user:toggle'"
                link
                type="primary"
                size="small"
                @click="handleToggleStatus(row)"
              >
                {{ row.status === 'enabled' ? '禁用' : '启用' }}
              </el-button>
              <el-button v-perm="'user:reset'" link type="primary" size="small" @click="openResetPassword(row)">
                重置密码
              </el-button>
              <el-button
                v-if="!row.isBuiltin && row.id !== currentUserId"
                v-perm="'user:delete'"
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

    <!-- 新增 / 编辑系统用户 -->
    <el-dialog
      v-model="userDialogVisible"
      :title="dialogMode === 'create' ? '新增系统用户' : '编辑系统用户'"
      width="600px"
      :close-on-click-modal="false"
      destroy-on-close
    >
      <el-form
        ref="userFormRef"
        :model="userForm"
        :rules="userRules"
        label-position="top"
        hide-required-asterisk
      >
        <el-form-item v-if="dialogMode === 'create'" label="账号" prop="account">
          <el-input
            v-model="userForm.account"
            placeholder="登录账号，创建后不可修改"
            maxlength="20"
            autocomplete="off"
          />
          <div class="form-hint">仅允许字母、数字、下划线，3～20 位；创建后不可修改</div>
        </el-form-item>
        <el-form-item v-else label="账号">
          <el-input :model-value="userForm.account" disabled />
          <div class="form-hint">账号创建后不可修改</div>
        </el-form-item>

        <el-form-item label="姓名" prop="name">
          <el-input v-model="userForm.name" placeholder="请输入姓名" maxlength="30" autocomplete="off" />
        </el-form-item>

        <el-form-item v-if="dialogMode === 'create'" label="初始密码" prop="password">
          <el-input
            v-model="userForm.password"
            type="password"
            placeholder="请输入初始密码"
            maxlength="20"
            show-password
            autocomplete="new-password"
          />
          <div class="form-hint">6～20 位，至少包含字母和数字</div>
        </el-form-item>

        <el-form-item label="角色" prop="roleIds">
          <el-select
            v-model="userForm.roleIds"
            multiple
            placeholder="请选择角色（可多选，最终权限为各角色并集）"
            :disabled="isEditingBuiltin"
            style="width: 100%"
          >
            <el-option
              v-for="role in roleOptions"
              :key="role.id"
              :label="role.isBuiltin ? `${role.name}（内置）` : role.name"
              :value="role.id"
            />
          </el-select>
          <div v-if="isEditingBuiltin" class="form-hint">内置超级管理员账号的角色固定为超级管理员，不可修改</div>
        </el-form-item>

        <el-form-item label="状态" prop="status">
          <el-select v-model="userForm.status" :disabled="isEditingBuiltin" style="width: 100%">
            <el-option
              v-for="item in [
                { value: 'enabled', label: '启用' },
                { value: 'disabled', label: '禁用' },
              ]"
              :key="item.value"
              :label="item.label"
              :value="item.value"
              :disabled="isEditingSelf && item.value === 'disabled'"
            />
          </el-select>
          <div v-if="isEditingBuiltin" class="form-hint">内置超级管理员账号固定为启用状态</div>
          <div v-else-if="isEditingSelf" class="form-hint">不能禁用当前登录账号</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="userDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="userSubmitting" @click="submitUserForm">
          {{ dialogMode === 'create' ? '创建' : '保存' }}
        </el-button>
      </template>
    </el-dialog>

    <!-- 重置密码 -->
    <el-dialog
      v-model="passwordDialogVisible"
      :title="`重置密码 · ${resetPasswordTarget?.name ?? ''}`"
      width="440px"
      :close-on-click-modal="false"
      destroy-on-close
    >
      <el-form
        ref="passwordFormRef"
        :model="passwordForm"
        :rules="passwordRules"
        label-position="top"
        hide-required-asterisk
      >
        <el-form-item label="新密码" prop="newPassword">
          <el-input
            v-model="passwordForm.newPassword"
            type="password"
            placeholder="请输入新密码"
            maxlength="20"
            show-password
            autocomplete="new-password"
          />
          <div class="form-hint">6～20 位，至少包含字母和数字</div>
        </el-form-item>
        <el-form-item label="确认新密码" prop="confirmPassword">
          <el-input
            v-model="passwordForm.confirmPassword"
            type="password"
            placeholder="请再次输入新密码"
            maxlength="20"
            show-password
            autocomplete="new-password"
          />
        </el-form-item>
        <el-alert
          v-if="resetPasswordTarget?.id === currentUserId"
          title="重置的是当前登录账号，保存后需要重新登录"
          type="warning"
          :closable="false"
          show-icon
        />
        <el-alert
          v-else
          title="重置后该用户的已登录会话会立即失效，需使用新密码重新登录"
          type="info"
          :closable="false"
          show-icon
        />
      </el-form>
      <template #footer>
        <el-button @click="passwordDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="passwordSubmitting" @click="submitResetPassword">重置密码</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.account-cell {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}

.account-text {
  font-weight: 600;
  color: var(--ink);
}

.mini-tag {
  flex: none;
}

.role-tag {
  margin-right: 4px;
  margin-bottom: 2px;
  border-color: #ddd6fe;
  background: #f5f3ff;
  color: #6d28d9;
}

.muted-text {
  color: var(--muted);
  font-size: 13px;
}
</style>
