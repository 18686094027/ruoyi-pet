<template>
  <div class="member-detail">
    <el-page-header @back="$router.back()" :content="`会员详情 - ${member?.nickname || member?.realName || '加载中...'}`" />

    <el-row :gutter="16" style="margin-top: 16px">
      <el-col :span="8">
        <el-card class="info-card" v-loading="loading">
          <div class="member-profile" v-if="member">
            <el-avatar :size="80" :style="{ background: avatarColor(member.nickname || member.realName) }">
              {{ (member.nickname || member.realName || '?').charAt(0) }}
            </el-avatar>
            <h3>{{ member.nickname || member.realName || '未命名' }}</h3>
            <div class="tags">
              <el-tag v-if="member.status === 0" type="info">已禁用</el-tag>
              <el-tag v-else type="success">正常</el-tag>
            </div>
            <div class="profile-info">
              <div class="info-item"><span class="label">会员编号</span><span>{{ member.memberNo || '-' }}</span></div>
              <div class="info-item"><span class="label">手机号</span><span>{{ member.phone || '-' }}</span></div>
              <div class="info-item"><span class="label">性别</span><span>{{ genderText(member.gender) }}</span></div>
              <div class="info-item"><span class="label">生日</span><span>{{ member.birthday ? formatTime(member.birthday) : '-' }}</span></div>
              <div class="info-item"><span class="label">注册时间</span><span>{{ formatTime(member.createdAt) }}</span></div>
            </div>
          </div>

          <el-divider />

          <div class="stats-grid" v-if="member">
            <div class="stat-item">
              <div class="stat-value">¥{{ formatMoney(member.balance) }}</div>
              <div class="stat-label">账户余额</div>
            </div>
            <div class="stat-item">
              <div class="stat-value">{{ member.points ?? 0 }}</div>
              <div class="stat-label">累计积分</div>
            </div>
            <div class="stat-item">
              <div class="stat-value">{{ member.orderCount ?? 0 }}</div>
              <div class="stat-label">消费订单</div>
            </div>
            <div class="stat-item">
              <div class="stat-value">¥{{ formatMoney(member.totalSpent) }}</div>
              <div class="stat-label">累计消费</div>
            </div>
          </div>

          <div class="action-buttons">
            <el-button type="primary" @click="showRecharge = true">充值</el-button>
            <el-button @click="showDeduct = true">消费</el-button>
          </div>
        </el-card>
      </el-col>

      <el-col :span="16">
        <el-card>
          <el-tabs v-model="activeTab">
            <el-tab-pane label="消费记录" name="orders">
              <el-table :data="orders" stripe v-loading="ordersLoading">
                <el-table-column prop="orderNo" label="订单号" width="180" />
                <el-table-column label="金额" width="120">
                  <template #default="{ row }">
                    <span style="color: #f56c6c">¥{{ formatMoney(row.payAmount ?? row.totalAmount) }}</span>
                  </template>
                </el-table-column>
                <el-table-column prop="payStatus" label="支付状态" width="100">
                  <template #default="{ row }">
                    <el-tag :type="payStatusTag(row.payStatus)" size="small">
                      {{ payStatusLabel(row.payStatus) }}
                    </el-tag>
                  </template>
                </el-table-column>
                <el-table-column prop="orderStatus" label="订单状态" width="100">
                  <template #default="{ row }">
                    <el-tag size="small">{{ row.orderStatus === 0 ? '待付款' : row.orderStatus === 1 ? '已付款' : row.orderStatus === 2 ? '已完成' : '已取消' }}</el-tag>
                  </template>
                </el-table-column>
                <el-table-column prop="createdAt" label="下单时间">
                  <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
                </el-table-column>
              </el-table>
              <el-pagination
                class="pagination"
                v-model:current-page="orderPage"
                v-model:page-size="orderPageSize"
                :total="orderTotal"
                :page-sizes="[5, 10, 20]"
                layout="total, sizes, prev, pager, next"
                @size-change="loadOrders"
                @current-change="loadOrders"
              />
            </el-tab-pane>
            <el-tab-pane label="充值订单" name="recharge">
              <el-table :data="rechargeOrders" stripe v-loading="rechargeLoading">
                <el-table-column prop="orderNo" label="充值单号" width="180" />
                <el-table-column label="充值金额" width="120">
                  <template #default="{ row }">
                    <span style="color: #e6a23c">¥{{ formatMoney(row.rechargeAmount) }}</span>
                  </template>
                </el-table-column>
                <el-table-column label="赠送金额" width="100">
                  <template #default="{ row }">+¥{{ formatMoney(row.giftAmount) }}</template>
                </el-table-column>
                <el-table-column label="到账余额" width="120">
                  <template #default="{ row }">
                    <span style="color: #67c23a; font-weight: 600">¥{{ formatMoney(row.balanceAmount) }}</span>
                  </template>
                </el-table-column>
                <el-table-column label="支付方式" width="120">
                  <template #default="{ row }">
                    <el-tag size="small">{{ payTypeText(row.payType) }}</el-tag>
                  </template>
                </el-table-column>
                <el-table-column label="支付状态" width="100">
                  <template #default="{ row }">
                    <el-tag :type="payStatusTag(row.payStatus)" size="small">
                      {{ payStatusLabel(row.payStatus) }}
                    </el-tag>
                  </template>
                </el-table-column>
                <el-table-column prop="remark" label="备注" min-width="150" show-overflow-tooltip />
                <el-table-column prop="createdAt" label="时间" width="180">
                  <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
                </el-table-column>
              </el-table>
              <el-pagination
                class="pagination"
                v-model:current-page="rechargePage"
                v-model:page-size="rechargePageSize"
                :total="rechargeTotal"
                :page-sizes="[5, 10, 20]"
                layout="total, sizes, prev, pager, next"
                @size-change="loadRechargeOrders"
                @current-change="loadRechargeOrders"
              />
            </el-tab-pane>
            <el-tab-pane label="余额流水" name="balance">
              <el-table :data="balanceLogs" stripe v-loading="balanceLoading">
                <el-table-column label="类型" width="100">
                  <template #default="{ row }">
                    <el-tag :type="row.type === 1 ? 'success' : 'danger'" size="small">
                      {{ row.type === 1 ? '充值' : '消费' }}
                    </el-tag>
                  </template>
                </el-table-column>
                <el-table-column label="金额" width="120">
                  <template #default="{ row }">
                    <span :style="{ color: row.type === 1 ? '#52c41a' : '#f56c6c' }">
                      {{ row.type === 1 ? '+' : '-' }}¥{{ formatMoney(row.amount) }}
                    </span>
                  </template>
                </el-table-column>
                <el-table-column label="变动后余额" width="120">
                  <template #default="{ row }">¥{{ formatMoney(row.balance) }}</template>
                </el-table-column>
                <el-table-column prop="remark" label="备注" min-width="150" show-overflow-tooltip />
                <el-table-column prop="createdAt" label="时间" width="180">
                  <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
                </el-table-column>
              </el-table>
              <el-pagination
                class="pagination"
                v-model:current-page="balancePage"
                v-model:page-size="balancePageSize"
                :total="balanceTotal"
                :page-sizes="[5, 10, 20]"
                layout="total, sizes, prev, pager, next"
                @size-change="loadBalanceLogs"
                @current-change="loadBalanceLogs"
              />
            </el-tab-pane>
          </el-tabs>
        </el-card>
      </el-col>
    </el-row>

    <el-dialog v-model="showRecharge" title="会员卡充值" width="400px">
      <el-form label-width="80px">
        <el-form-item label="充值金额">
          <el-input-number v-model="rechargeAmount" :min="1" :max="100000" style="width: 100%" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="rechargeRemark" placeholder="可选" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showRecharge = false">取消</el-button>
        <el-button type="primary" :loading="recharging" @click="confirmRecharge">确认充值</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="showDeduct" title="储值消费" width="400px">
      <el-form label-width="80px">
        <el-form-item label="消费金额">
          <el-input-number v-model="deductAmount" :min="0.01" :max="100000" :precision="2" style="width: 100%" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="deductRemark" placeholder="可选" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showDeduct = false">取消</el-button>
        <el-button type="primary" :loading="deducting" @click="confirmDeduct">确认消费</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { useRoute } from 'vue-router'
import { getMemberDetail, doRechargeMember, doDeductMember, getMemberBalanceLogs, getRechargeOrders } from '@/api/biz/member'
import { getOrderPage } from '@/api/biz/order'
import { payStatusLabel, payStatusTag } from '@/enums/BizPayStatusEnum'

const route = useRoute()
const activeTab = ref('orders')
const loading = ref(false)
const ordersLoading = ref(false)
const showRecharge = ref(false)
const showDeduct = ref(false)
const recharging = ref(false)
const deducting = ref(false)
const rechargeAmount = ref(100)
const rechargeRemark = ref('')
const deductAmount = ref(0)
const deductRemark = ref('')

const member = ref<any>(null)

const orders = ref<any[]>([])
const orderTotal = ref(0)
const orderPage = ref(1)
const orderPageSize = ref(5)

const balanceLogs = ref<any[]>([])
const balanceTotal = ref(0)
const balancePage = ref(1)
const balancePageSize = ref(5)
const balanceLoading = ref(false)

const rechargeOrders = ref<any[]>([])
const rechargeTotal = ref(0)
const rechargePage = ref(1)
const rechargePageSize = ref(5)
const rechargeLoading = ref(false)

function payTypeText(t: number) {
  const map: Record<number, string> = { 1: '微信', 2: '支付宝', 3: '现金', 4: '会员卡', 5: '其他' }
  return map[t] ?? '-'
}

function genderText(g: number) {
  if (g === 1) return '男'
  if (g === 2) return '女'
  return '未知'
}

function avatarColor(name: string) {
  const colors = ['#1890ff', '#52c41a', '#faad14', '#f56c6c', '#722ed1', '#eb2f96']
  return colors[(name || '?').charCodeAt(0) % colors.length]
}

function formatTime(t: string) {
  if (!t) return '-'
  return t.replace('T', ' ').substring(0, 19)
}

async function loadMember() {
  loading.value = true
  try {
    const res: any = await getMemberDetail(Number(route.params.id))
    console.log('会员详情接口返回:', res)
    member.value = res.data
    if (!res.data) {
      ElMessage.warning('未找到该会员')
    }
  } catch (e: any) {
    console.error('加载会员详情失败:', e)
    ElMessage.error(e?.message || '加载会员详情失败')
    member.value = null
  } finally {
    loading.value = false
  }
}

async function loadOrders() {
  ordersLoading.value = true
  try {
    const res: any = await getOrderPage({
      pageNum: orderPage.value,
      pageSize: orderPageSize.value,
      memberId: Number(route.params.id)
    })
    orders.value = res.data?.list || []
    orderTotal.value = res.data?.total || 0
  } catch {
    orders.value = []
  } finally {
    ordersLoading.value = false
  }
}

async function confirmRecharge() {
  recharging.value = true
  try {
    const res: any = await doRechargeMember(Number(route.params.id), {
      rechargeAmount: rechargeAmount.value,
      source: 7,
      remark: rechargeRemark.value || '后台充值'
    })
    ElMessage.success(`充值成功！单号 ${res.data?.orderNo}，到账余额 ¥${rechargeAmount.value}`)
    showRecharge.value = false
    rechargeRemark.value = ''
    await loadMember()
    await loadRechargeOrders()
    await loadBalanceLogs()
  } finally {
    recharging.value = false
  }
}

async function confirmDeduct() {
  if (deductAmount.value <= 0) {
    ElMessage.warning('请输入消费金额')
    return
  }
  deducting.value = true
  try {
    await doDeductMember(Number(route.params.id), {
      deductAmount: deductAmount.value,
      source: 7,
      remark: deductRemark.value || '后台扣款'
    })
    ElMessage.success(`消费成功！¥${deductAmount.value}`)
    showDeduct.value = false
    deductRemark.value = ''
    deductAmount.value = 0
    await loadMember()
    await loadBalanceLogs()
  } finally {
    deducting.value = false
  }
}

async function loadBalanceLogs() {
  balanceLoading.value = true
  try {
    const res: any = await getMemberBalanceLogs(Number(route.params.id), {
      pageNum: balancePage.value,
      pageSize: balancePageSize.value
    })
    balanceLogs.value = res.data?.records || res.data?.list || []
    balanceTotal.value = res.data?.total || 0
  } catch {
    balanceLogs.value = []
  } finally {
    balanceLoading.value = false
  }
}

async function loadRechargeOrders() {
  rechargeLoading.value = true
  try {
    const res: any = await getRechargeOrders({
      memberId: Number(route.params.id),
      pageNum: rechargePage.value,
      pageSize: rechargePageSize.value
    })
    rechargeOrders.value = res.data?.records || res.data?.list || []
    rechargeTotal.value = res.data?.total || 0
  } catch {
    rechargeOrders.value = []
  } finally {
    rechargeLoading.value = false
  }
}

async function handleTabChange(tab: string) {
  if (tab === 'balance' && balanceLogs.value.length === 0) {
    await loadBalanceLogs()
  }
  if (tab === 'recharge' && rechargeOrders.value.length === 0) {
    await loadRechargeOrders()
  }
}

onMounted(() => {
  loadMember()
  loadOrders()
  loadRechargeOrders()
  loadBalanceLogs()
})
</script>

<style lang="scss" scoped>
.member-detail {
  .info-card {
    .member-profile {
      text-align: center;
      padding: 20px;

      h3 {
        margin: 12px 0 8px;
        font-size: 20px;
      }

      .tags {
        display: flex;
        justify-content: center;
        gap: 8px;
        margin-bottom: 20px;
      }

      .profile-info {
        text-align: left;

        .info-item {
          display: flex;
          justify-content: space-between;
          padding: 6px 0;
          font-size: 14px;

          .label {
            color: #999;
          }
        }
      }
    }

    .stats-grid {
      display: grid;
      grid-template-columns: 1fr 1fr;
      gap: 12px;
      padding: 16px;

      .stat-item {
        text-align: center;
        padding: 12px;
        background: #fafafa;
        border-radius: 6px;

        .stat-value {
          font-size: 20px;
          font-weight: bold;
          color: #333;
        }

        .stat-label {
          font-size: 12px;
          color: #999;
          margin-top: 4px;
        }
      }
    }

    .action-buttons {
      display: flex;
      gap: 8px;
      padding: 16px;
      border-top: 1px solid #f0f0f0;

      .el-button {
        flex: 1;
      }
    }
  }

  .pagination {
    margin-top: 16px;
    justify-content: flex-end;
  }
}
</style>
