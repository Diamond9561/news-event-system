<template>
  <div class="access-page" v-loading="loading">
    <section class="access-hero">
      <div><span>ACCESS CONTROL</span><h2>数据库驱动的菜单与权限</h2><p>后台菜单来自 sys_menu 与 sys_role_menu，核心接口通过 sys_permission 与 sys_role_permission 校验。</p></div>
      <div class="role-picker"><label>当前配置角色</label><el-select v-model="selectedRoleId" @change="loadRoleData"><el-option v-for="role in roles" :key="role.id" :label="`${role.roleName}（${role.roleCode}）`" :value="role.id" /></el-select></div>
    </section>

    <el-tabs v-model="activeTab" class="access-tabs">
      <el-tab-pane label="角色菜单" name="menus">
        <div class="two-col">
          <div class="panel">
            <div class="panel-head"><div><h3>为「{{ currentRole?.roleName }}」勾选后台菜单</h3><small>切换角色后菜单树随授权变化</small></div><el-button type="primary" size="small" :loading="saving" @click="saveRoleMenus">保存角色菜单</el-button></div>
            <el-tree ref="menuTreeRef" :data="menuTree" node-key="id" show-checkbox default-expand-all :props="{ label:'menuName', children:'children' }" class="menu-tree" />
          </div>
          <div class="panel">
            <div class="panel-head"><div><h3>菜单表维护</h3><small>sys_menu · 支持目录、菜单、按钮</small></div><el-button type="primary" plain size="small" @click="openMenu()">新增菜单</el-button></div>
            <el-table :data="flatMenus" border stripe max-height="470"><el-table-column prop="id" label="ID" width="55" /><el-table-column prop="menuName" label="名称" width="110" /><el-table-column prop="menuCode" label="编码" min-width="125" /><el-table-column prop="menuType" label="类型" width="70" /><el-table-column label="路由" min-width="150"><template #default="{row}"><ExpandableText :text="row.menuPath || '—'" :lines="2" :threshold="18" /></template></el-table-column><el-table-column label="操作" width="110"><template #default="{row}"><el-button link type="primary" size="small" @click="openMenu(row)">编辑</el-button><el-button link type="danger" size="small" @click="removeMenu(row.id)">删除</el-button></template></el-table-column></el-table>
          </div>
        </div>
      </el-tab-pane>

      <el-tab-pane label="角色权限" name="permissions">
        <div class="panel">
          <div class="panel-head"><div><h3>为「{{ currentRole?.roleName }}」分配细粒度权限</h3><small>共 {{ permissions.length }} 项权限，核心接口按权限编码校验，无权限返回 403</small></div><div class="head-actions"><el-button size="small" @click="openPermission()">新增权限</el-button><el-button type="primary" size="small" :loading="saving" @click="saveRolePermissions">保存角色权限</el-button></div></div>
          <el-table ref="permissionTableRef" :data="permissions" border stripe max-height="580" @selection-change="handlePermissionSelection">
            <el-table-column type="selection" width="48" />
            <el-table-column prop="id" label="ID" width="55" />
            <el-table-column prop="module" label="模块" width="90" />
            <el-table-column prop="permissionName" label="权限名称" width="150" />
            <el-table-column prop="permissionCode" label="权限编码" width="180" />
            <el-table-column prop="httpMethod" label="方法" width="100" />
            <el-table-column label="接口模式" min-width="240"><template #default="{row}"><ExpandableText :text="row.apiPattern" :lines="2" /></template></el-table-column>
            <el-table-column label="说明" min-width="240"><template #default="{row}"><ExpandableText :text="row.description" :lines="2" /></template></el-table-column>
            <el-table-column label="操作" width="105" fixed="right"><template #default="{row}"><el-button link type="primary" size="small" @click="openPermission(row)">编辑</el-button><el-button link type="danger" size="small" @click="removePermission(row.id)">删除</el-button></template></el-table-column>
          </el-table>
        </div>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="menuVisible" :title="menuForm.id?'编辑菜单':'新增菜单'" width="570px">
      <el-form label-width="96px"><el-form-item label="上级菜单"><el-select v-model="menuForm.parentId" clearable style="width:100%"><el-option label="顶级目录" :value="null" /><el-option v-for="item in flatMenus" :key="item.id" :label="item.menuName" :value="item.id" /></el-select></el-form-item><el-form-item label="菜单编码"><el-input v-model="menuForm.menuCode" /></el-form-item><el-form-item label="菜单名称"><el-input v-model="menuForm.menuName" /></el-form-item><el-form-item label="类型"><el-select v-model="menuForm.menuType" style="width:100%"><el-option label="目录" value="DIR" /><el-option label="菜单" value="MENU" /><el-option label="按钮" value="BUTTON" /></el-select></el-form-item><el-form-item label="路由路径"><el-input v-model="menuForm.menuPath" placeholder="/admin/..." /></el-form-item><el-form-item label="权限编码"><el-input v-model="menuForm.permissionCode" /></el-form-item><el-form-item label="排序"><el-input-number v-model="menuForm.sortOrder" :min="0" /></el-form-item><el-form-item label="显示/启用"><el-switch v-model="menuForm.visible" :active-value="1" :inactive-value="0" /> <el-switch v-model="menuForm.status" :active-value="1" :inactive-value="0" style="margin-left:12px" /></el-form-item></el-form>
      <template #footer><el-button @click="menuVisible=false">取消</el-button><el-button type="primary" @click="saveMenuForm">保存</el-button></template>
    </el-dialog>

    <el-dialog v-model="permissionVisible" :title="permissionForm.id?'编辑权限':'新增权限'" width="570px">
      <el-form label-width="98px"><el-form-item label="权限名称"><el-input v-model="permissionForm.permissionName" /></el-form-item><el-form-item label="权限编码"><el-input v-model="permissionForm.permissionCode" /></el-form-item><el-form-item label="所属模块"><el-input v-model="permissionForm.module" /></el-form-item><el-form-item label="HTTP方法"><el-input v-model="permissionForm.httpMethod" /></el-form-item><el-form-item label="接口模式"><el-input v-model="permissionForm.apiPattern" /></el-form-item><el-form-item label="说明"><el-input v-model="permissionForm.description" type="textarea" :rows="3" /></el-form-item></el-form>
      <template #footer><el-button @click="permissionVisible=false">取消</el-button><el-button type="primary" @click="savePermissionForm">保存</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import ExpandableText from '@/components/ExpandableText.vue'
import { getRoles } from '@/api/users'
import {
  assignRoleMenus, assignRolePermissions, deleteMenu, deletePermission, getFullMenus, getFlatMenus,
  getPermissions, getRoleMenus, getRolePermissions, saveMenu, savePermission,
} from '@/api/v14'

const loading = ref(false); const saving = ref(false)
const activeTab = ref('menus')
const roles = ref([]); const selectedRoleId = ref(null)
const menuTree = ref([]); const flatMenus = ref([]); const permissions = ref([])
const menuTreeRef = ref(null); const permissionTableRef = ref(null)
const selectedPermissionIds = ref([])
const menuVisible = ref(false); const permissionVisible = ref(false)
const menuForm = reactive({ id:null, parentId:null, menuCode:'', menuName:'', menuPath:'', menuIcon:'', menuType:'MENU', permissionCode:'', sortOrder:10, visible:1, status:1 })
const permissionForm = reactive({ id:null, permissionName:'', permissionCode:'', module:'', httpMethod:'GET', apiPattern:'', description:'', status:1 })

const currentRole = computed(() => roles.value.find((role) => role.id === selectedRoleId.value) || null)
const collectIds = (nodes) => nodes.flatMap((node) => [node.id, ...collectIds(node.children || [])])

async function loadBase() {
  const [roleRes, treeRes, flatRes, permRes] = await Promise.all([getRoles(), getFullMenus(), getFlatMenus(), getPermissions()])
  roles.value = roleRes.result || []; flatMenus.value = flatRes.result || []; menuTree.value = treeRes.result || []; permissions.value = permRes.result || []
  if (!selectedRoleId.value && roles.value.length) selectedRoleId.value = roles.value[0].id
}

async function loadRoleData() {
  if (!selectedRoleId.value) return
  loading.value = true
  try {
    const [menuRes, permRes] = await Promise.all([getRoleMenus(selectedRoleId.value), getRolePermissions(selectedRoleId.value)])
    await nextTick()
    const checkedMenuIds = menuRes.result || []
    const leafIds = checkedMenuIds.filter((id) => !menuTree.value.some((dir) => (dir.children || []).some((child) => child.id === id && child.children?.length)))
    menuTreeRef.value?.setCheckedKeys(checkedMenuIds.includes(101) || checkedMenuIds.includes(201) || checkedMenuIds.includes(301) || checkedMenuIds.includes(401) ? collectMenuLeafIds(checkedMenuIds) : leafIds)
    const permIds = new Set(permRes.result || [])
    selectedPermissionIds.value = [...permIds]
    permissionTableRef.value?.clearSelection()
    permissions.value.forEach((row) => { if (permIds.has(row.id)) permissionTableRef.value?.toggleRowSelection(row, true) })
  } catch (e) { ElMessage.error(e.response?.data?.message || '角色授权加载失败') }
  finally { loading.value = false }
}

function collectMenuLeafIds(ids) {
  const result = new Set()
  const walk = (nodes, parentAllowed) => nodes.forEach((node) => {
    const allowed = ids.includes(node.id)
    if (node.children?.length) walk(node.children, allowed)
    else if (allowed && parentAllowed !== false) result.add(node.id)
  })
  walk(menuTree.value, true)
  return [...result]
}

async function saveRoleMenus() {
  const checked = menuTreeRef.value?.getCheckedKeys() || []
  const half = menuTreeRef.value?.getHalfCheckedKeys() || []
  saving.value = true
  try { await assignRoleMenus(selectedRoleId.value, [...new Set([...checked, ...half])]); ElMessage.success('角色菜单已保存，切换角色后立即生效') }
  catch (e) { ElMessage.error(e.response?.data?.message || '保存失败') }
  finally { saving.value = false }
}

function handlePermissionSelection(rows) { selectedPermissionIds.value = rows.map((row) => row.id) }
async function saveRolePermissions() {
  saving.value = true
  try { await assignRolePermissions(selectedRoleId.value, selectedPermissionIds.value); ElMessage.success('角色权限已保存') }
  catch (e) { ElMessage.error(e.response?.data?.message || '保存失败') }
  finally { saving.value = false }
}

function openMenu(row) { Object.assign(menuForm, row ? { ...row } : { id:null, parentId:null, menuCode:'', menuName:'', menuPath:'', menuIcon:'', menuType:'MENU', permissionCode:'', sortOrder:10, visible:1, status:1 }); menuVisible.value = true }
async function refreshMenus() { const [treeRes, flatRes] = await Promise.all([getFullMenus(), getFlatMenus()]); menuTree.value = treeRes.result || []; flatMenus.value = flatRes.result || [] }
async function saveMenuForm() { try { await saveMenu(menuForm.id, menuForm); menuVisible.value=false; ElMessage.success('菜单已保存'); await refreshMenus(); await loadRoleData() } catch (e) { ElMessage.error(e.response?.data?.message || '保存失败') } }
async function removeMenu(id) { await ElMessageBox.confirm('确认删除该菜单？角色关联也会同步清理。','提示'); try { await deleteMenu(id); ElMessage.success('已删除'); await refreshMenus(); await loadRoleData() } catch (e) { if (e !== 'cancel') ElMessage.error(e.response?.data?.message || '删除失败') } }

function openPermission(row) { Object.assign(permissionForm, row ? { ...row } : { id:null, permissionName:'', permissionCode:'', module:'', httpMethod:'GET', apiPattern:'', description:'', status:1 }); permissionVisible.value = true }
async function refreshPermissions() { const res = await getPermissions(); permissions.value = res.result || [] }
async function savePermissionForm() { try { await savePermission(permissionForm.id, permissionForm); permissionVisible.value=false; ElMessage.success('权限已保存'); await refreshPermissions(); await loadRoleData() } catch (e) { ElMessage.error(e.response?.data?.message || '保存失败') } }
async function removePermission(id) { await ElMessageBox.confirm('确认删除该权限？角色关联也会同步清理。','提示'); try { await deletePermission(id); ElMessage.success('已删除'); await refreshPermissions(); await loadRoleData() } catch (e) { if (e !== 'cancel') ElMessage.error(e.response?.data?.message || '删除失败') } }

onMounted(async () => { loading.value = true; try { await loadBase(); await loadRoleData() } catch (e) { ElMessage.error(e.response?.data?.message || '加载失败') } finally { loading.value = false } })
</script>

<style scoped>
.access-page { min-height: 500px; }
.access-hero { margin-bottom: 14px; padding: 19px 21px; border-radius: 12px; display: flex; justify-content: space-between; align-items: center; gap: 18px; color: #fff; background: linear-gradient(115deg,#0b2d57,#4338ca 72%,#6d28d9); }
.access-hero > div:first-child span { color: #bfdbfe; font-size: 9px; font-weight: 800; letter-spacing: 2px; }
.access-hero h2 { margin: 4px 0; font-size: 21px; } .access-hero p { margin: 0; color: rgba(255,255,255,.7); font-size: 11px; }
.role-picker { padding: 10px 12px; border-radius: 9px; background: rgba(255,255,255,.12); }
.role-picker label { display: block; margin-bottom: 5px; color: rgba(255,255,255,.7); font-size: 10px; }
.role-picker .el-select { width: 230px; }
.access-tabs { padding: 6px 14px 16px; border-radius: 11px; background: #fff; border: 1px solid #dbe4ef; }
.two-col { display: grid; grid-template-columns: 0.85fr 1.35fr; gap: 14px; }
.panel { padding: 13px; border: 1px solid #dbe4ef; border-radius: 9px; background: #fbfdff; }
.panel-head { margin-bottom: 11px; display: flex; justify-content: space-between; align-items: flex-start; gap: 10px; }
.panel-head h3 { margin: 0 0 3px; color: #172b45; font-size: 14px; } .panel-head small { color: #94a3b8; font-size: 10px; }
.head-actions { display: flex; gap: 6px; }
.menu-tree { max-height: 470px; overflow-y: auto; padding: 6px; border: 1px solid #e2e8f0; border-radius: 7px; background: #fff; }
.menu-tree :deep(.el-tree-node__content) { height: 34px; border-radius: 5px; }
.menu-tree :deep(.el-tree-node__content:hover) { background: #eff6ff; }
@media (max-width: 1050px) { .two-col { grid-template-columns: 1fr; } }
@media (max-width: 720px) { .access-hero { flex-direction: column; align-items: flex-start; } .role-picker .el-select { width: 100%; } }
</style>
